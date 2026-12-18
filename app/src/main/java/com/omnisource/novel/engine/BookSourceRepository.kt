package com.omnisource.novel.engine

import android.content.Context
import com.omnisource.novel.model.BookSourceRule
import com.omnisource.novel.model.CategoryOption
import com.omnisource.novel.model.ContentBlock
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.NovelPageData
import com.omnisource.novel.model.SourceDiagnostic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class BookSourceRepository(context: Context) {

    private val appContext = context.applicationContext

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val sourcesFile = File(appContext.filesDir, "imported_book_sources.json")
    private val cacheDir = File(appContext.cacheDir, "novel_page_cache").apply { mkdirs() }

    fun loadSources(): List<BookSourceRule> {
        if (sourcesFile.exists()) {
            runCatching {
                val parsed = json.decodeFromString<List<BookSourceRule>>(sourcesFile.readText())
                if (parsed.isNotEmpty()) return parsed
            }
        }
        val assetJson = appContext.assets.open("default_sources.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(assetJson)
    }

    fun saveSources(sources: List<BookSourceRule>) {
        sourcesFile.writeText(json.encodeToString(sources))
    }

    fun importSourcesFromJson(rawJson: String): Result<List<BookSourceRule>> {
        return runCatching {
            val trimmed = rawJson.trim()
            val normalizedArray = if (trimmed.startsWith("{")) "[$trimmed]" else trimmed
            val element = json.parseToJsonElement(normalizedArray).jsonArray
            val imported = element.mapIndexed { index, item -> parseImportedSource(item, index) }
            require(imported.isNotEmpty()) { "未解析到有效书源" }

            val current = loadSources().toMutableList()
            imported.forEach { rule ->
                val idx = current.indexOfFirst { it.id == rule.id }
                if (idx >= 0) current[idx] = rule else current.add(rule)
            }
            saveSources(current)
            current
        }
    }

    private fun parseImportedSource(el: JsonElement, index: Int): BookSourceRule {
        val obj = el.jsonObject
        val name = obj.stringField("bookSourceName")
            ?: obj.stringField("name")
            ?: "自定义书源 ${index + 1}"
        val id = obj.stringField("id")
            ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "custom_$index" }
        val sourceType = obj.stringField("sourceType") ?: "open_api"
        val riskLevel = obj.stringField("riskLevel") ?: "中"
        val enabled = obj["enabled"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: true

        val headers = mutableMapOf<String, String>()
        val headerRaw = obj["headers"]
        if (headerRaw is JsonObject) {
            headerRaw.forEach { (k, v) ->
                v.jsonPrimitive.contentOrNull?.let { headers[k] = it }
            }
        } else if (headerRaw != null) {
            val rawStr = headerRaw.jsonPrimitive.contentOrNull.orEmpty()
            runCatching {
                json.parseToJsonElement(rawStr).jsonObject.forEach { (k, v) ->
                    v.jsonPrimitive.contentOrNull?.let { headers[k] = it }
                }
            }
        }

        val categories = mutableListOf<CategoryOption>()
        val catsEl = obj["categories"]
        if (catsEl is JsonArray) {
            catsEl.forEach { c ->
                val cObj = c.jsonObject
                val cKey = cObj.stringField("key") ?: "popular"
                val cName = cObj.stringField("name") ?: cKey
                val cHint = cObj.stringField("hint") ?: ""
                categories.add(CategoryOption(cKey, cName, cHint))
            }
        }

        if (categories.isEmpty()) {
            val exploreUrl = obj.stringField("exploreUrl").orEmpty()
            exploreUrl.split("\n", "&&").forEach { line ->
                val parts = line.split("::")
                if (parts.size >= 2) {
                    categories.add(CategoryOption(parts[1].trim(), parts[0].trim(), "导入规则"))
                }
            }
        }
        if (categories.isEmpty()) {
            categories.add(CategoryOption("science_fiction", "默认目录", "公开接口回退"))
        }

        return BookSourceRule(
            id = id,
            bookSourceName = name,
            sourceType = sourceType,
            riskLevel = riskLevel,
            enabled = enabled,
            headers = headers,
            categories = categories
        )
    }

    suspend fun loadPage(
        source: BookSourceRule,
        category: CategoryOption,
        page: Int,
        forceRefresh: Boolean = false
    ): NovelPageData = withContext(Dispatchers.IO) {
        val cacheKey = "${source.id}_${category.key}_p$page".replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val cacheFile = File(cacheDir, "$cacheKey.json")
        val maxAgeMs = 60 * 60 * 1000L

        if (!forceRefresh && cacheFile.exists() && (System.currentTimeMillis() - cacheFile.lastModified()) < maxAgeMs) {
            runCatching {
                val cached = json.decodeFromString<NovelPageData>(cacheFile.readText())
                return@withContext cached.copy(
                    diagnostic = cached.diagnostic.copy(
                        status = "CACHED",
                        fromCache = true,
                        message = "命中本地缓存（HTTP ${cached.diagnostic.httpCode}，${cached.diagnostic.elapsedMs}ms）"
                    )
                )
            }
        }

        val start = System.currentTimeMillis()
        val fetchResult = when (source.id) {
            "openlibrary" -> fetchOpenLibrary(source, category, page)
            "gutendex" -> fetchGutendex(source, category, page)
            "weread" -> fetchWeRead(source, category, page)
            "douban" -> fetchDouban(source, category, page)
            "qidian" -> fetchQidian(source, category, page)
            else -> fetchOpenLibrary(source, category, page)
        }
        val elapsed = System.currentTimeMillis() - start

        if (fetchResult.items.isNotEmpty()) {
            val diag = SourceDiagnostic(
                status = "OK",
                httpCode = fetchResult.httpCode,
                elapsedMs = elapsed,
                message = "实时拉取 ${fetchResult.items.size} 条（HTTP ${fetchResult.httpCode}，${elapsed}ms）",
                fromCache = false
            )
            val blocks = buildBlocks(source, category, page, fetchResult.items)
            NovelPageData(
                sourceId = source.id,
                sourceName = source.bookSourceName,
                categoryKey = category.key,
                categoryName = category.name,
                blocks = blocks,
                diagnostic = diag
            ).also {
                runCatching { cacheFile.writeText(json.encodeToString(it)) }
            }
        } else {
            val fallback = if (cacheFile.exists()) {
                runCatching { json.decodeFromString<NovelPageData>(cacheFile.readText()) }.getOrNull()
            } else null

            val diag = SourceDiagnostic(
                status = "WARN",
                httpCode = fetchResult.httpCode,
                elapsedMs = elapsed,
                message = fetchResult.error ?: "返回空数据（HTTP ${fetchResult.httpCode}）",
                fromCache = fallback != null
            )
            NovelPageData(
                sourceId = source.id,
                sourceName = source.bookSourceName,
                categoryKey = category.key,
                categoryName = category.name,
                blocks = fallback?.blocks.orEmpty(),
                diagnostic = diag
            )
        }
    }

    suspend fun searchBooks(
        source: BookSourceRule,
        keyword: String,
        page: Int
    ): NovelPageData = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val encoded = java.net.URLEncoder.encode(keyword, "UTF-8")
        val res = when (source.id) {
            "gutendex" -> httpGetJson(
                "https://gutendex.com/books?search=$encoded&page=${page + 1}",
                source.headers
            ).let { rawRes ->
                if (rawRes.body.isBlank()) rawRes.copy(items = emptyList())
                else rawRes.copy(items = parseGutendexBooks(rawRes.body, source.bookSourceName, "检索"))
            }
            "weread" -> httpGetJson(
                "https://weread.qq.com/web/search/global?keyword=$encoded&maxIdx=${page * 20}&fragmentSize=120&count=20",
                source.headers
            ).let { rawRes ->
                if (rawRes.body.isBlank()) rawRes.copy(items = emptyList())
                else rawRes.copy(items = parseWeReadBooks(rawRes.body, source.bookSourceName, "检索", page * 20))
            }
            else -> httpGetJson(
                "https://openlibrary.org/search.json?q=$encoded&limit=15&offset=${page * 15}",
                source.headers
            ).let { rawRes ->
                if (rawRes.body.isBlank()) rawRes.copy(items = emptyList())
                else rawRes.copy(items = parseOpenLibrarySearch(rawRes.body, source.bookSourceName))
            }
        }
        val elapsed = System.currentTimeMillis() - start
        val diag = SourceDiagnostic(
            status = if (res.items.isNotEmpty()) "OK" else "WARN",
            httpCode = res.httpCode,
            elapsedMs = elapsed,
            message = res.error ?: "检索 ${res.items.size} 条（HTTP ${res.httpCode}）"
        )
        NovelPageData(
            sourceId = source.id,
            sourceName = source.bookSourceName,
            categoryKey = "search",
            categoryName = "站内检索",
            blocks = listOf(
                ContentBlock(
                    blockId = "search_main",
                    title = "「${source.bookSourceName}」搜索结果",
                    layoutHint = "rank_list",
                    items = res.items
                )
            ),
            diagnostic = diag
        )
    }

    private data class FetchResult(
        val httpCode: Int = 0,
        val body: String = "",
        val items: List<NovelItem> = emptyList(),
        val error: String? = null
    )

    private fun fetchOpenLibrary(source: BookSourceRule, category: CategoryOption, page: Int): FetchResult {
        val offset = page * 15
        val url = "https://openlibrary.org/subjects/${category.key}.json?limit=15&offset=$offset"
        val raw = httpGetJson(url, source.headers)
        if (raw.error != null) return raw
        val items = runCatching {
            val root = json.parseToJsonElement(raw.body).jsonObject
            val works = root["works"]?.jsonArray ?: JsonArray(emptyList())
            works.mapIndexed { idx, el ->
                val obj = el.jsonObject
                val title = obj.stringField("title") ?: "Unknown"
                val authors = obj["authors"]?.jsonArray
                val author = authors?.firstOrNull()?.jsonObject?.stringField("name") ?: "Classic Author"
                val coverId = obj["cover_id"]?.jsonPrimitive?.intOrNull
                val year = obj["first_publish_year"]?.jsonPrimitive?.contentOrNull ?: "Classic"
                val editions = obj["edition_count"]?.jsonPrimitive?.intOrNull ?: 1
                NovelItem(
                    id = "ol_${category.key}_${offset}_$idx",
                    bookId = obj.stringField("key") ?: "ol_$idx",
                    title = title,
                    author = author,
                    subtitle = "$author · $year",
                    cover = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }.orEmpty(),
                    badge = category.name,
                    ratingTag = "OpenLibrary",
                    sourcePlatform = source.bookSourceName,
                    categoryName = category.name,
                    summary = "公开馆藏主题 ${category.key} · 首次出版 $year · 共 $editions 个版本。",
                    searchKeyword = "$title $author"
                )
            }
        }.getOrElse {
            return FetchResult(raw.httpCode, raw.body, emptyList(), "JSON 解析失败：${it.message}")
        }
        return FetchResult(raw.httpCode, raw.body, items, null)
    }

    private fun fetchGutendex(source: BookSourceRule, category: CategoryOption, page: Int): FetchResult {
        val gPage = page + 1
        val url = when (category.key) {
            "popular" -> "https://gutendex.com/books?page=$gPage"
            else -> "https://gutendex.com/books?topic=${category.key}&page=$gPage"
        }
        val raw = httpGetJson(url, source.headers)
        if (raw.error != null) return raw
        val items = runCatching { parseGutendexBooks(raw.body, source.bookSourceName, category.name) }
            .getOrElse { return FetchResult(raw.httpCode, raw.body, emptyList(), "JSON 解析失败：${it.message}") }
        return FetchResult(raw.httpCode, raw.body, items, null)
    }

    private fun parseGutendexBooks(body: String, sourceName: String, catName: String): List<NovelItem> {
        val root = json.parseToJsonElement(body).jsonObject
        val results = root["results"]?.jsonArray ?: JsonArray(emptyList())
        return results.mapIndexed { idx, el ->
            val obj = el.jsonObject
            val title = obj.stringField("title") ?: "Untitled"
            val authors = obj["authors"]?.jsonArray
            val author = authors?.firstOrNull()?.jsonObject?.stringField("name") ?: "Public Domain"
            val formats = obj["formats"]?.jsonObject
            val cover = formats?.stringField("image/jpeg") ?: ""
            val downloads = obj["download_count"]?.jsonPrimitive?.intOrNull ?: 0
            NovelItem(
                id = "gd_${obj["id"]?.jsonPrimitive?.contentOrNull ?: idx}",
                bookId = obj["id"]?.jsonPrimitive?.contentOrNull ?: "$idx",
                title = title,
                author = author,
                subtitle = "$author · 下载 $downloads",
                cover = cover,
                badge = "公版",
                ratingTag = "Gutendex",
                sourcePlatform = sourceName,
                categoryName = catName,
                summary = "Project Gutenberg 公开版权书目，支持免登录检索与试读。",
                searchKeyword = "$title $author"
            )
        }
    }

    private fun fetchWeRead(source: BookSourceRule, category: CategoryOption, page: Int): FetchResult {
        val maxIndex = page * 20
        val url = "https://weread.qq.com/web/bookListInCategory/${category.key}?maxIndex=$maxIndex&rank=1"
        val raw = httpGetJson(url, source.headers)
        if (raw.error != null) return raw
        val items = runCatching { parseWeReadBooks(raw.body, source.bookSourceName, category.name, maxIndex) }
            .getOrElse { return FetchResult(raw.httpCode, raw.body, emptyList(), "微信读书响应非 JSON（可能需 Cookie 或触发风控）") }
        return FetchResult(raw.httpCode, raw.body, items, if (items.isEmpty()) "微信读书返回空书单" else null)
    }

    private fun parseWeReadBooks(body: String, sourceName: String, catName: String, baseRank: Int): List<NovelItem> {
        val root = json.parseToJsonElement(body).jsonObject
        val books = root["books"]?.jsonArray ?: JsonArray(emptyList())
        return books.mapIndexed { idx, el ->
            val obj = el.jsonObject
            val info = obj["bookInfo"]?.jsonObject ?: obj
            val title = info.stringField("title") ?: "未知书名"
            val author = info.stringField("author") ?: "佚名"
            val cover = (info.stringField("cover") ?: "").replace("/s_", "/t6_")
            val intro = (info.stringField("intro") ?: "暂无简介").trim()
            NovelItem(
                id = "wr_${baseRank}_$idx",
                bookId = info.stringField("bookId") ?: "wr_$idx",
                title = title,
                author = author,
                subtitle = "$author · 微信读书",
                cover = cover,
                badge = "TOP ${baseRank + idx + 1}",
                ratingTag = "微信读书",
                sourcePlatform = sourceName,
                categoryName = catName,
                summary = intro,
                searchKeyword = "$title $author"
            )
        }
    }

    private fun parseOpenLibrarySearch(body: String, sourceName: String): List<NovelItem> {
        val root = json.parseToJsonElement(body).jsonObject
        val docs = root["docs"]?.jsonArray ?: JsonArray(emptyList())
        return docs.mapIndexed { idx, el ->
            val obj = el.jsonObject
            val title = obj.stringField("title") ?: "Unknown"
            val author = obj["author_name"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull ?: "Author"
            val coverId = obj["cover_i"]?.jsonPrimitive?.intOrNull
            NovelItem(
                id = "ol_s_$idx",
                bookId = obj.stringField("key") ?: "ols_$idx",
                title = title,
                author = author,
                subtitle = "$author · OpenLibrary",
                cover = coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }.orEmpty(),
                badge = "检索",
                ratingTag = "OpenLibrary",
                sourcePlatform = sourceName,
                categoryName = "检索结果",
                summary = "出版年份：${obj["first_publish_year"]?.jsonPrimitive?.contentOrNull ?: "未知"}",
                searchKeyword = "$title $author"
            )
        }
    }

    private fun fetchDouban(source: BookSourceRule, category: CategoryOption, page: Int): FetchResult {
        val url = "https://m.douban.com/rexxar/api/v2/subject_collection/${category.key}/items?start=${page * 20}&count=20"
        val raw = httpGetJson(url, source.headers)
        if (raw.error != null) return raw
        val items = runCatching {
            val root = json.parseToJsonElement(raw.body).jsonObject
            val arr = root["subject_collection_items"]?.jsonArray ?: JsonArray(emptyList())
            arr.mapIndexed { idx, el ->
                val obj = el.jsonObject
                val title = obj.stringField("title") ?: "未知书名"
                val author = obj["author"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }?.joinToString(" / ")
                    ?: "豆瓣书目"
                val cover = obj["cover"]?.jsonObject?.stringField("url") ?: ""
                val rating = obj["rating"]?.jsonObject?.stringField("value") ?: "高分"
                NovelItem(
                    id = "db_${page}_$idx",
                    bookId = obj.stringField("id") ?: "db_$idx",
                    title = title,
                    author = author,
                    subtitle = "$author · $rating",
                    cover = cover,
                    badge = "豆瓣 $rating",
                    ratingTag = "豆瓣",
                    sourcePlatform = source.bookSourceName,
                    categoryName = category.name,
                    summary = (obj.stringField("card_subtitle") ?: "豆瓣榜单书目").trim(),
                    searchKeyword = "$title $author"
                )
            }
        }.getOrElse {
            return FetchResult(raw.httpCode, raw.body, emptyList(), "豆瓣接口拒绝访问或返回非 JSON")
        }
        return FetchResult(raw.httpCode, raw.body, items, if (items.isEmpty()) "豆瓣返回空列表" else null)
    }

    private fun fetchQidian(source: BookSourceRule, category: CategoryOption, page: Int): FetchResult {
        val url = if (page <= 0) "https://www.qidian.com/rank/${category.key}/"
        else "https://www.qidian.com/rank/${category.key}/page${page + 1}/"
        val raw = httpGetJson(url, source.headers)
        if (raw.error != null) return raw
        val pattern = "<h4><a[^>]*>([^<]+)</a></h4>[\\s\\S]*?<a class=\"name\"[^>]*>([^<]+)</a>"
        val matches = Regex(pattern).findAll(raw.body).take(20).toList()
        val items = matches.mapIndexed { idx, m ->
            val title = m.groupValues[1].trim()
            val author = m.groupValues[2].trim()
            NovelItem(
                id = "qd_${page}_$idx",
                bookId = "qd_$title",
                title = title,
                author = author,
                subtitle = "$author · 起点排行",
                cover = "",
                badge = "TOP ${page * 20 + idx + 1}",
                ratingTag = "起点",
                sourcePlatform = source.bookSourceName,
                categoryName = category.name,
                summary = "起点网页榜单抓取条目（若页面返回校验页将为空）。",
                searchKeyword = "$title $author"
            )
        }
        return FetchResult(
            httpCode = raw.httpCode,
            body = raw.body,
            items = items,
            error = if (items.isEmpty()) "起点 HTML 未匹配到书单（可能触发反爬校验）" else null
        )
    }

    private fun httpGetJson(url: String, headers: Map<String, String>): FetchResult {
        return try {
            val builder = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    headers["User-Agent"]
                        ?: "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
                )
            headers.forEach { (k, v) ->
                if (!k.equals("User-Agent", ignoreCase = true)) builder.header(k, v)
            }
            client.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    FetchResult(resp.code, body, emptyList(), "HTTP ${resp.code} 拦截或不可达")
                } else if (body.isBlank()) {
                    FetchResult(resp.code, body, emptyList(), "响应体为空")
                } else {
                    FetchResult(resp.code, body, emptyList(), null)
                }
            }
        } catch (e: Exception) {
            FetchResult(0, "", emptyList(), "网络异常：${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun buildBlocks(
        source: BookSourceRule,
        category: CategoryOption,
        page: Int,
        items: List<NovelItem>
    ): List<ContentBlock> {
        return if (page == 0 && items.size >= 4) {
            listOf(
                ContentBlock("hero_${source.id}", "${source.bookSourceName} · ${category.name}", "banner", items.take(3)),
                ContentBlock("rail_${source.id}", "海报导览", "poster_rail", items.take(8)),
                ContentBlock("rank_main", "${category.name}榜单", "rank_list", items)
            )
        } else {
            listOf(ContentBlock("rank_main", "${category.name}榜单", "rank_list", items))
        }
    }

    private fun JsonObject.stringField(key: String): String? {
        val el = this[key] ?: return null
        return runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
    }
}