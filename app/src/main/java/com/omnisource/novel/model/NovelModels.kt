package com.omnisource.novel.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryOption(
    val key: String,
    val name: String,
    val hint: String = ""
)

@Serializable
data class BookSourceRule(
    val id: String,
    val bookSourceName: String,
    val sourceType: String = "open_api",
    val riskLevel: String = "中",
    val enabled: Boolean = true,
    val headers: Map<String, String> = emptyMap(),
    val categories: List<CategoryOption> = emptyList()
)

@Serializable
data class SourceDiagnostic(
    val status: String = "IDLE",
    val httpCode: Int = 0,
    val elapsedMs: Long = 0L,
    val message: String = "",
    val fromCache: Boolean = false
)

@Serializable
data class NovelPageData(
    val sourceId: String = "openlibrary",
    val sourceName: String = "OpenLibrary 公开馆藏",
    val categoryKey: String = "science_fiction",
    val categoryName: String = "科幻与未来",
    val blocks: List<ContentBlock> = emptyList(),
    val diagnostic: SourceDiagnostic = SourceDiagnostic()
)

@Serializable
data class ContentBlock(
    val blockId: String,
    val title: String,
    val layoutHint: String,
    val items: List<NovelItem> = emptyList()
)

@Serializable
data class NovelItem(
    val id: String,
    val bookId: String = "",
    val title: String,
    val author: String = "",
    val subtitle: String = "",
    val cover: String = "",
    val badge: String = "",
    val ratingTag: String = "",
    val sourcePlatform: String = "",
    val categoryName: String = "",
    val summary: String = "",
    val searchKeyword: String = ""
)

enum class HomeStyle(val label: String, val desc: String) {
    EDITORIAL("杂志流", "横幅 + 海报轨 + 榜单卡"),
    COMPACT("极简列表", "紧凑双行排行，适合快刷"),
    GRID("封面网格", "双列书阁墙，突出封面")
}

enum class ReaderTheme(
    val label: String,
    val bgHex: Long,
    val textHex: Long,
    val secondaryHex: Long
) {
    SEPIA("羊皮暖纸", 0xFFF5EFE0, 0xFF3B3226, 0xFF7A6D5B),
    LIGHT("素雅白昼", 0xFFFAFAFA, 0xFF1F2329, 0xFF646A73),
    DARK("静谧墨夜", 0xFF16181D, 0xFFC9CDD4, 0xFF6E7681)
}
