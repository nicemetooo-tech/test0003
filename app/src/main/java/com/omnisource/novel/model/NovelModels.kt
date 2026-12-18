package com.omnisource.novel.model
import kotlinx.serialization.Serializable
@Serializable data class BookSourceRule(val id: String, val bookSourceName: String, val sourceType: String = "third_party", val baseUrl: String = "", val proxyUrl: String = "", val timeoutMs: Long = 8000L, val enabled: Boolean = true, val headers: Map<String, String> = emptyMap())
@Serializable data class SourceDiagnostic(val status: String = "IDLE", val httpCode: Int = 0, val elapsedMs: Long = 0L, val message: String = "", val fromCache: Boolean = false, val suggestedSourceId: String? = null)
@Serializable data class ChapterContent(val title: String, val body: String)
@Serializable data class NovelItem(val id: String, val bookId: String = "", val title: String, val author: String = "", val cover: String = "", val badge: String = "", val sourceId: String = "", val sourcePlatform: String = "", val summary: String = "", val chapters: List<ChapterContent> = emptyList())
enum class HomeStyle(val label: String) { EDITORIAL("杂志流"), COMPACT("极简列表"), GRID("封面网格") }
enum class ReaderTheme(val label: String, val bgHex: Long, val textHex: Long) { SEPIA("羊皮暖纸", 0xFFF5EFE0, 0xFF3B3226), LIGHT("素雅白昼", 0xFFFAFAFA, 0xFF1F2329), DARK("静谧墨夜", 0xFF16181D, 0xFFC9CDD4) }
