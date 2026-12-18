package com.omnisource.novel.engine

import android.content.Context
import com.omnisource.novel.model.BookSourceRule
import com.omnisource.novel.model.ChapterContent
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.SourceDiagnostic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.util.concurrent.TimeUnit

data class SourceFetchResult(
    val sourceId: String,
    val sourceName: String,
    val items: List<NovelItem>,
    val diagnostic: SourceDiagnostic
)

class BookSourceRepository(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
    }

    private val sourcesFile = File(appContext.filesDir, "third_party_sources.json")
    private val cacheDir = File(appContext.cacheDir, "third_party_cache").apply { mkdirs() }

    fun loadSources(): List<BookSourceRule> {
        if (sourcesFile.exists()) {
            runCatching {
                val list = json.decodeFromString<List<BookSourceRule>>(sourcesFile.readText())
                if (list.isNotEmpty()) return list
            }
        }
        val raw = appContext.assets.open("default_sources.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }

    fun saveSources(sources: List<BookSourceRule>) {
        sourcesFile.writeText(json.encodeToString(sources))
    }

    fun importSourcesFromJson(rawJson: String): Result<List<BookSourceRule>> = runCatching {
        val trimmed = rawJson.trim()
        val arrayText = if (trimmed.startsWith("{")) "[$trimmed]" else trimmed
        val arr = json.parseToJsonElement(arrayText).jsonArray
        val parsed = arr.mapIndexed { idx, el -> parseRule(el, idx) }.filter { it.baseUrl.isNotBlank() }
        require(parsed.isNotEmpty()) { "未解析到包含 baseUrl 的有效书源" }

        val merged = loadSources().toMutableList()
        parsed.forEach { rule ->
            val i = merged.indexOfFirst { it.id == rule.id }
            if (i >= 0) merged[i] = rule else merged.add(rule)
        }
        saveSources(merged)
        merged
    }

    private fun parseRule(el: JsonElement, index: Int): BookSourceRule {
        val obj = el.jsonObject
        val name = obj.str("bookSourceName") ?: obj.str("name") ?: "第三方书源 ${index + 1}"
        val id = obj.str("id") ?: "src_${name.hashCode()}"
        val baseUrl = (obj.str("baseUrl") ?: obj.str("bookSourceUrl") ?: "").trimEnd('/')
        val proxyUrl = (obj.str("proxyUrl") ?: "").trim()
        val timeoutMs = obj.str("timeoutMs")?.toLongOrNull()?.coerceIn(2000L, 30000L) ?: 8000L
        val enabled = obj["enabled"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: true
        val headers = mutableMapOf<String, String>()
        (obj["headers"] as? JsonObject)?.forEach { (k, v) ->
            v.jsonPrimitive.contentOrNull?.let { headers[k] = it }
        }
        return BookSourceRule(
            id = id,
            bookSourceName = name,
            sourceType = obj.str("sourceType") ?: "third_party",
            baseUrl = baseUrl,
            proxyUrl = proxyUrl,
            timeoutMs = timeoutMs,
            enabled = enabled,
            headers = headers
        )
    }

    suspend fun loadWithFailover(
        sources: List<BookSourceRule>,
        preferredSourceId: String,
        autoFailover: Boolean = true,
        forceRefresh: Boolean = false
    ): SourceFetchResult = withContext(Dispatchers.IO) {
        val enabled = sources.filter { it.enabled && it.baseUrl.isNotBlank() }
        if (enabled.isEmpty()) {
            return@withContext SourceFetchResult(
                sourceId = preferredSourceId,
                sourceName = "未配置书源",
                items = emptyList(),
                diagnostic = SourceDiagnostic(
                    status = "FAIL",
                    message = "没有已启用的第三方书源，请先导入 JSON 或填写 baseUrl"
                )
            )
        }

        val ordered = buildList {
            enabled.firstOrNull { it.id == preferredSourceId }?.let { add(it) }
            addAll(enabled.filter { it.id != preferredSourceId })
        }

        var lastFailure: SourceFetchResult? = null
        for ((index, rule) in ordered.withIndex()) {
            val result = fetchSingleSource(rule, forceRefresh = forceRefresh)
            if (result.items.isNotEmpty()) {
                val nextBackup = ordered.getOrNull(index + 1)?.id
                return@withContext result.copy(
                    diagnostic = result.diagnostic.copy(suggestedSourceId = nextBackup)
                )
            }
            lastFailure = result.copy(
                diagnostic = result.diagnostic.copy(
                    suggestedSourceId = ordered.firstOrNull { it.id != rule.id }?.id
                )
            )
            if (!autoFailover && rule.id == preferredSourceId) break
        }

        lastFailure ?: SourceFetchResult(
            sourceId = preferredSourceId,
            sourceName = preferredSourceId,
            items = emptyList(),
            diagnostic = SourceDiagnostic(status = "FAIL", message = "所有书源均无可用数据")
        )
    }

    private fun fetchSingleSource(rule: BookSourceRule, forceRefresh: Boolean): SourceFetchResult {
        val cacheFile = File(cacheDir, "${rule.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.json")
        val maxAgeMs = 30 * 60 * 1000L

        if (!forceRefresh && cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < maxAgeMs) {
            runCatching {
                val cached = json.decodeFromString<List<NovelItem>>(cacheFile.readText())
                if (cached.isNotEmpty()) {
                    return SourceFetchResult(
                        sourceId = rule.id,
                        sourceName = rule.bookSourceName,
                        items = cached,
                        diagnostic = SourceDiagnostic(
                            status = "CACHED",
                            httpCode = 200,
                            message = "缓存可用 · ${cached.size} 本"
                        )
                    )
                }
            }
        }

        val start = System.currentTimeMillis()
        val client = buildClient(rule)
        val targetUrl = if (rule.baseUrl.endsWith(".json")) rule.baseUrl else "${rule.baseUrl}/books"

        return try {
            val reqBuilder = Request.Builder().url(targetUrl)
            rule.headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful || body.isBlank()) {
                    val cached = readFallback(cacheFile)
                    SourceFetchResult(
                        sourceId = rule.id,
                        sourceName = rule.bookSourceName,
                        items = cached,
                        diagnostic = SourceDiagnostic(
                            status = if (cached.isNotEmpty()) "CACHED" else "FAIL",
                            httpCode = resp.code,
                            elapsedMs = elapsed,
                            fromCache = cached.isNotEmpty(),
                            message = "HTTP ${resp.code} · ${elapsed}ms${if (cached.isNotEmpty()) "（已回退缓存）" else ""}"
                        )
                    )
                } else {
                    val items = parseBooks(body, rule)
                    if (items.isEmpty()) {
                        val cached = readFallback(cacheFile)
                        SourceFetchResult(
                            sourceId = rule.id,
                            sourceName = rule.bookSourceName,
                            items = cached,
                            diagnostic = SourceDiagnostic(
                                status = if (cached.isNotEmpty()) "CACHED" else "FAIL",
                                httpCode = resp.code,
                                elapsedMs = elapsed,
                                fromCache = cached.isNotEmpty(),
                                message = "空书单 · ${elapsed}ms${if (cached.isNotEmpty()) "（已回退缓存）" else ""}"
                            )
                        )
                    } else {
                        runCatching { cacheFile.writeText(json.encodeToString(items)) }
                        val status = if (elapsed > rule.timeoutMs * 0.75) "SLOW" else "OK"
                        SourceFetchResult(
                            sourceId = rule.id,
                            sourceName = rule.bookSourceName,
                            items = items,
                            diagnostic = SourceDiagnostic(
                                status = status,
                                httpCode = resp.code,
                                elapsedMs = elapsed,
                                message = "${if (status == "SLOW") "延迟偏高" else "正常"} · ${elapsed}ms · ${items.size} 本"
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - start
            val cached = readFallback(cacheFile)
            SourceFetchResult(
                sourceId = rule.id,
                sourceName = rule.bookSourceName,
                items = cached,
                diagnostic = SourceDiagnostic(
                    status = if (cached.isNotEmpty()) "CACHED" else "FAIL",
                    elapsedMs = elapsed,
                    fromCache = cached.isNotEmpty(),
                    message = "${e.javaClass.simpleName} · ${elapsed}ms${if (cached.isNotEmpty()) "（已回退缓存）" else ""}"
                )
            )
        }
    }

    private fun readFallback(file: File): List<NovelItem> {
        if (!file.exists()) return emptyList()
        return runCatching { json.decodeFromString<List<NovelItem>>(file.readText()) }.getOrDefault(emptyList())
    }

    private fun buildClient(rule: BookSourceRule): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(rule.timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(rule.timeoutMs, TimeUnit.MILLISECONDS)

        if (rule.proxyUrl.isNotBlank()) {
            runCatching {
                val uri = URI(rule.proxyUrl)
                val host = uri.host
                val port = if (uri.port > 0) uri.port else 8080
                if (!host.isNullOrBlank()) {
                    val type = if (uri.scheme?.startsWith("socks") == true) Proxy.Type.SOCKS else Proxy.Type.HTTP
                    builder.proxy(Proxy(type, InetSocketAddress(host, port)))
                }
            }
        }
        return builder.build()
    }

    private fun parseBooks(raw: String, rule: BookSourceRule): List<NovelItem> {
        val el = json.parseToJsonElement(raw)
        val array: JsonArray = when (el) {
            is JsonArray -> el
            is JsonObject -> el["items"]?.jsonArray
                ?: el["books"]?.jsonArray
                ?: el["data"]?.jsonArray
                ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return array.mapIndexedNotNull { idx, itemEl ->
            val obj = itemEl as? JsonObject ?: return@mapIndexedNotNull null
            val title = obj.str("title") ?: obj.str("name") ?: return@mapIndexedNotNull null
            val chapters = (obj["chapters"] as? JsonArray)?.mapNotNull { chEl ->
                val ch = chEl as? JsonObject ?: return@mapIndexedNotNull null
                ChapterContent(
                    title = ch.str("title") ?: "第 ${idx + 1} 章",
                    body = ch.str("body") ?: ch.str("content") ?: ""
                )
            }.orEmpty()

            NovelItem(
                id = obj.str("id") ?: "${rule.id}_$idx",
                bookId = obj.str("bookId") ?: "$idx",
                title = title,
                author = obj.str("author") ?: "未知作者",
                cover = obj.str("cover") ?: "",
                badge = obj.str("badge") ?: rule.bookSourceName,
                sourceId = rule.id,
                sourcePlatform = rule.bookSourceName,
                summary = obj.str("summary") ?: obj.str("intro") ?: "",
                chapters = chapters.ifEmpty {
                    listOf(ChapterContent("正文", obj.str("content") ?: obj.str("summary") ?: "暂无章节正文"))
                }
            )
        }
    }

    private fun JsonObject.str(key: String): String? =
        runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull()
}
