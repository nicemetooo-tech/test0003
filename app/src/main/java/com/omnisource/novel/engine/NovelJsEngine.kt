package com.omnisource.novel.engine

import android.content.Context
import app.cash.quickjs.QuickJs
import com.omnisource.novel.model.NovelPageData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class NovelJsEngine(context: Context) {

    private val appContext = context.applicationContext

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, Pair<Long, String>>()
    private val cacheTtlMs = 30 * 60 * 1000L

    private val scriptContent: String by lazy {
        appContext.assets.open("novel_provider.js").bufferedReader().use { it.readText() }
    }

    interface NativeBridge {
        fun httpGet(url: String, referer: String): String
    }

    private fun performHttpGet(url: String, referer: String, forceRefresh: Boolean = false): String {
        val now = System.currentTimeMillis()
        val cached = cache[url]
        if (!forceRefresh && cached != null && (now - cached.first) < cacheTtlMs) {
            return cached.second
        }

        return try {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
                )
                .header("Referer", referer.ifBlank { "https://weread.qq.com/" })
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful && body.isNotBlank()) {
                    cache[url] = now to body
                    body
                } else {
                    cached?.second.orEmpty()
                }
            }
        } catch (_: Exception) {
            cached?.second.orEmpty()
        }
    }

    suspend fun loadPlatformBlocks(
        platformKey: String,
        categoryKey: String,
        page: Int = 0,
        forceRefresh: Boolean = false
    ): NovelPageData = withContext(Dispatchers.IO) {
        if (forceRefresh) cache.clear()
        executeJsCall(
            "loadPlatformBlocks(${escapeJsString(platformKey)}, ${escapeJsString(categoryKey)}, $page)"
        )
    }

    suspend fun searchBooks(keyword: String, page: Int = 0, platformKey: String = "weread"): NovelPageData =
        withContext(Dispatchers.IO) {
            executeJsCall(
                "searchBooks(${escapeJsString(keyword)}, $page, ${escapeJsString(platformKey)})"
            )
        }

    private fun executeJsCall(invocation: String): NovelPageData {
        val quickJs = QuickJs.create()
        return try {
            quickJs.set("NativeBridge", NativeBridge::class.java, object : NativeBridge {
                override fun httpGet(url: String, referer: String): String {
                    return performHttpGet(url, referer)
                }
            })
            val fullScript = buildString {
                append(scriptContent)
                append('\n')
                append(invocation)
                append(';')
            }
            val resultJson = quickJs.evaluate(fullScript) as? String ?: "{}"
            jsonParser.decodeFromString<NovelPageData>(resultJson)
        } catch (e: Exception) {
            e.printStackTrace()
            NovelPageData()
        } finally {
            quickJs.close()
        }
    }

    private fun escapeJsString(input: String): String {
        val sb = StringBuilder("\"")
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> {}
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
