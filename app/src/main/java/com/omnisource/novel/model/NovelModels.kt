package com.omnisource.novel.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryOption(
    val key: String,
    val name: String,
    val hint: String = ""
)

@Serializable
data class PlatformCatalog(
    val key: String,
    val name: String,
    val tagline: String = "",
    val categories: List<CategoryOption> = emptyList()
)

@Serializable
data class NovelPageData(
    val category: String = "reader_text",
    val platformKey: String = "weread",
    val platformName: String = "微信读书",
    val categoryKey: String = "rising",
    val categoryName: String = "飙升榜",
    val isAppend: Boolean = false,
    val platforms: List<PlatformCatalog> = emptyList(),
    val blocks: List<ContentBlock> = emptyList()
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
