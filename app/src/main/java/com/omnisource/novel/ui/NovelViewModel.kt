package com.omnisource.novel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnisource.novel.engine.NovelJsEngine
import com.omnisource.novel.model.CategoryOption
import com.omnisource.novel.model.ContentBlock
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.PlatformCatalog
import com.omnisource.novel.model.ReaderTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val DefaultPlatforms = listOf(
    PlatformCatalog(
        key = "weread",
        name = "微信读书",
        tagline = "36 个原生榜单与分类目录 · 免登录直连",
        categories = listOf(
            CategoryOption("rising", "飙升榜", "24h 热度"),
            CategoryOption("newrating", "神作榜", "口碑殿堂"),
            CategoryOption("general_novel_rising", "小说榜", "人气小说"),
            CategoryOption("all", "总榜", "全站综合"),
            CategoryOption("newbook", "新书榜", "近期上架"),
            CategoryOption("hotsearch", "热搜榜", "搜索热度"),
            CategoryOption("100000", "精品小说", "大类 100000"),
            CategoryOption("100001", "玄幻奇幻", "网文子类"),
            CategoryOption("100002", "武侠仙侠", "网文子类"),
            CategoryOption("100003", "都市职场", "网文子类"),
            CategoryOption("100004", "历史军事", "网文子类"),
            CategoryOption("100005", "游戏竞技", "网文子类"),
            CategoryOption("100006", "科幻灵异", "网文子类"),
            CategoryOption("100007", "言情小说", "网文子类"),
            CategoryOption("100008", "悬疑惊悚", "网文子类"),
            CategoryOption("200000", "影视原著", "大类 200000"),
            CategoryOption("300000", "历史传记", "大类 300000"),
            CategoryOption("300001", "中国历史", "历史子类"),
            CategoryOption("300002", "世界历史", "历史子类"),
            CategoryOption("400000", "文学艺术", "大类 400000"),
            CategoryOption("400001", "现当代文学", "文学子类"),
            CategoryOption("400002", "外国文学", "文学子类"),
            CategoryOption("400003", "散文随笔", "文学子类"),
            CategoryOption("500000", "人物传记", "大类 500000"),
            CategoryOption("600000", "哲学宗教", "大类 600000"),
            CategoryOption("700000", "心理健康", "大类 700000"),
            CategoryOption("800000", "科幻经典", "大类 800000"),
            CategoryOption("900000", "悬疑推理", "大类 900000"),
            CategoryOption("1000000", "个人成长", "大类 1000000"),
            CategoryOption("1100000", "社会文化", "大类 1100000"),
            CategoryOption("1200000", "经济理财", "大类 1200000"),
            CategoryOption("1300000", "科技科普", "大类 1300000"),
            CategoryOption("1400000", "计算机技术", "大类 1400000"),
            CategoryOption("1500000", "艺术设计", "大类 1500000"),
            CategoryOption("1600000", "生活百科", "大类 1600000"),
            CategoryOption("1800000", "童书绘本", "大类 1800000")
        )
    ),
    PlatformCatalog(
        key = "douban",
        name = "豆瓣读书",
        tagline = "16 个原生集合书单 · 评分与口碑",
        categories = listOf(
            CategoryOption("book_fiction", "虚构类热门", "小说/故事"),
            CategoryOption("book_top250", "图书 Top 250", "经典高分"),
            CategoryOption("book_nonfiction", "非虚构热门", "纪实/社科"),
            CategoryOption("book_latest", "新书速递", "近期出版"),
            CategoryOption("book_score_fiction", "高分虚构榜", "口碑精选"),
            CategoryOption("book_score_nonfiction", "高分非虚构", "深度阅读"),
            CategoryOption("book_mystery", "推理悬疑", "烧脑侦探"),
            CategoryOption("book_scifi", "科幻奇幻", "想象世界"),
            CategoryOption("book_foreign", "外国文学", "译介经典"),
            CategoryOption("book_chinese", "中国文学", "本土佳作"),
            CategoryOption("book_history", "历史文化", "史学脉络"),
            CategoryOption("book_biography", "传记回忆", "人物故事"),
            CategoryOption("book_philosophy", "哲学思想", "思辨体系"),
            CategoryOption("book_psychology", "心理学", "行为洞察"),
            CategoryOption("book_business", "商业经管", "财商管理"),
            CategoryOption("book_art", "艺术设计", "美学鉴赏")
        )
    ),
    PlatformCatalog(
        key = "qidian",
        name = "起点中文",
        tagline = "24 个榜单 × 频道组合 · 连载风向",
        categories = listOf(
            CategoryOption("hotsales", "热销·全站", "畅销总榜"),
            CategoryOption("yuepiao", "月票·全站", "核心榜单"),
            CategoryOption("recom", "推荐·全站", "潜力连载"),
            CategoryOption("readindex", "阅读·全站", "追更热度"),
            CategoryOption("collect", "收藏·全站", "书架增量"),
            CategoryOption("newbook", "新书·全站", "签约新书"),
            CategoryOption("fin", "完本·全站", "完结长篇"),
            CategoryOption("hotsales/chn21", "热销·玄幻", "频道 chn21"),
            CategoryOption("yuepiao/chn21", "月票·玄幻", "频道 chn21"),
            CategoryOption("hotsales/chn1", "热销·奇幻", "频道 chn1"),
            CategoryOption("hotsales/chn2", "热销·武侠", "频道 chn2"),
            CategoryOption("hotsales/chn22", "热销·仙侠", "频道 chn22"),
            CategoryOption("yuepiao/chn22", "月票·仙侠", "频道 chn22"),
            CategoryOption("hotsales/chn4", "热销·都市", "频道 chn4"),
            CategoryOption("yuepiao/chn4", "月票·都市", "频道 chn4"),
            CategoryOption("hotsales/chn5", "热销·历史", "频道 chn5"),
            CategoryOption("hotsales/chn6", "热销·军事", "频道 chn6"),
            CategoryOption("hotsales/chn7", "热销·游戏", "频道 chn7"),
            CategoryOption("hotsales/chn9", "热销·科幻", "频道 chn9"),
            CategoryOption("yuepiao/chn9", "月票·科幻", "频道 chn9"),
            CategoryOption("hotsales/chn10", "热销·悬疑", "频道 chn10"),
            CategoryOption("hotsales/chn12", "热销·轻小说", "频道 chn12"),
            CategoryOption("recom/chn21", "推荐·玄幻", "频道 chn21"),
            CategoryOption("fin/chn21", "完本·玄幻", "频道 chn21")
        )
    ),
    PlatformCatalog(
        key = "openlibrary",
        name = "OpenLibrary",
        tagline = "12 个中文友好大类 · 多主题合并",
        categories = listOf(
            CategoryOption("cn_scifi", "科幻与未来", "科幻/赛博/太空"),
            CategoryOption("cn_fantasy", "奇幻与魔法", "奇幻/神话/剑与魔法"),
            CategoryOption("cn_mystery", "悬疑推理惊悚", "侦探/悬疑/惊悚/恐怖"),
            CategoryOption("cn_literature", "文学与经典名著", "经典/小说/诗歌/戏剧"),
            CategoryOption("cn_history", "历史与文明", "世界史/古代史/战争"),
            CategoryOption("cn_biography", "人物传记回忆", "传记/自传/回忆录"),
            CategoryOption("cn_philosophy", "哲学与思辨", "哲学/逻辑/伦理"),
            CategoryOption("cn_psychology", "心理与社会", "心理学/社会学/人类学"),
            CategoryOption("cn_business", "经济与商业", "经济学/金融/管理"),
            CategoryOption("cn_tech", "科学与计算机", "计算机/编程/物理/数学"),
            CategoryOption("cn_art", "艺术与设计", "美术/建筑/音乐/摄影"),
            CategoryOption("cn_romance", "爱情与青春", "言情/青春/家庭故事")
        )
    )
)

data class NovelUiState(
    val platforms: List<PlatformCatalog> = DefaultPlatforms,
    val selectedPlatform: String = "weread",
    val selectedCategory: String = "rising",
    val platformTagline: String = "36 个原生榜单与分类目录 · 免登录直连",
    val showCategoryGrid: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val blocks: List<ContentBlock> = emptyList(),
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val searchPage: Int = 0,
    val hasMoreSearch: Boolean = true,
    val isSearchingMore: Boolean = false,
    val searchBlocks: List<ContentBlock> = emptyList(),
    val isSearching: Boolean = false,
    val selectedBook: NovelItem? = null,
    val readingBook: NovelItem? = null,
    val readerChapterIndex: Int = 0,
    val readerFontSize: Float = 19f,
    val readerLineHeightMultiplier: Float = 1.75f,
    val readerTheme: ReaderTheme = ReaderTheme.SEPIA
)

class NovelViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = NovelJsEngine(application)

    private val _uiState = MutableStateFlow(NovelUiState())
    val uiState: StateFlow<NovelUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        selectPlatformAndCategory("weread", "rising")
    }

    fun setCategoryGridVisible(visible: Boolean) {
        _uiState.update { it.copy(showCategoryGrid = visible) }
    }

    fun selectPlatform(platformKey: String, forceRefresh: Boolean = false) {
        val list = _uiState.value.platforms
        val target = list.firstOrNull { it.key == platformKey } ?: list.first()
        val firstCat = target.categories.firstOrNull()?.key ?: "rising"
        selectPlatformAndCategory(target.key, firstCat, forceRefresh)
    }

    fun selectCategory(categoryKey: String, forceRefresh: Boolean = false) {
        val currentPlatform = _uiState.value.selectedPlatform
        selectPlatformAndCategory(currentPlatform, categoryKey, forceRefresh)
    }

    fun selectPlatformAndCategory(
        platformKey: String,
        categoryKey: String,
        forceRefresh: Boolean = false
    ) {
        loadMoreJob?.cancel()
        val matched = _uiState.value.platforms.firstOrNull { it.key == platformKey }
        _uiState.update {
            it.copy(
                selectedPlatform = platformKey,
                selectedCategory = categoryKey,
                platformTagline = matched?.tagline ?: it.platformTagline,
                showCategoryGrid = false,
                isLoading = true,
                isLoadingMore = false,
                currentPage = 0,
                hasMore = true
            )
        }
        viewModelScope.launch {
            val pageData = engine.loadPlatformBlocks(platformKey, categoryKey, page = 0, forceRefresh = forceRefresh)
            val mergedPlatforms = if (pageData.platforms.isNotEmpty()) pageData.platforms else _uiState.value.platforms
            val activePlatform = mergedPlatforms.firstOrNull { it.key == platformKey }
            _uiState.update {
                it.copy(
                    platforms = mergedPlatforms,
                    selectedPlatform = pageData.platformKey.ifBlank { platformKey },
                    selectedCategory = pageData.categoryKey.ifBlank { categoryKey },
                    platformTagline = activePlatform?.tagline ?: it.platformTagline,
                    isLoading = false,
                    blocks = pageData.blocks,
                    hasMore = pageData.blocks.any { block -> block.items.isNotEmpty() }
                )
            }
        }
    }

    fun refreshCurrent(forceRefresh: Boolean = true) {
        val current = _uiState.value
        if (current.isSearchActive) {
            onSearchQueryChange(current.searchQuery)
        } else {
            selectPlatformAndCategory(current.selectedPlatform, current.selectedCategory, forceRefresh)
        }
    }

    fun loadMore() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return

        val nextPage = current.currentPage + 1
        _uiState.update { it.copy(isLoadingMore = true) }

        loadMoreJob = viewModelScope.launch {
            val moreData = engine.loadPlatformBlocks(
                platformKey = current.selectedPlatform,
                categoryKey = current.selectedCategory,
                page = nextPage
            )
            val incomingItems = moreData.blocks.flatMap { it.items }

            _uiState.update { state ->
                val existingKeys = state.blocks
                    .flatMap { it.items }
                    .map { "${it.sourcePlatform}_${it.title}_${it.author}" }
                    .toHashSet()

                val uniqueNewItems = incomingItems.filter { item ->
                    existingKeys.add("${item.sourcePlatform}_${item.title}_${item.author}")
                }

                if (uniqueNewItems.isEmpty()) {
                    state.copy(isLoadingMore = false, hasMore = false)
                } else {
                    val hasMainRank = state.blocks.any { it.blockId == "rank_main" }
                    val updatedBlocks = if (hasMainRank) {
                        state.blocks.map { block ->
                            if (block.blockId == "rank_main") {
                                block.copy(items = block.items + uniqueNewItems)
                            } else {
                                block
                            }
                        }
                    } else {
                        state.blocks + ContentBlock(
                            blockId = "rank_main",
                            title = "更多精选书目",
                            layoutHint = "rank_list",
                            items = uniqueNewItems
                        )
                    }
                    state.copy(
                        isLoadingMore = false,
                        currentPage = nextPage,
                        hasMore = true,
                        blocks = updatedBlocks
                    )
                }
            }
        }
    }

    fun toggleSearch(active: Boolean) {
        _uiState.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (!active) "" else it.searchQuery,
                searchPage = 0,
                hasMoreSearch = true,
                isSearchingMore = false,
                searchBlocks = if (!active) emptyList() else it.searchBlocks
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        val scope = _uiState.value.selectedPlatform
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchPage = 0,
                hasMoreSearch = true,
                isSearchingMore = false
            )
        }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchBlocks = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            _uiState.update { it.copy(isSearching = true) }
            val result = engine.searchBooks(query.trim(), page = 0, platformKey = scope)
            val count = result.blocks.sumOf { it.items.size }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchPage = 0,
                    hasMoreSearch = count > 0,
                    searchBlocks = result.blocks
                )
            }
        }
    }

    fun loadMoreSearch() {
        val current = _uiState.value
        val query = current.searchQuery.trim()
        if (query.isBlank() || current.isSearching || current.isSearchingMore || !current.hasMoreSearch) return

        val nextPage = current.searchPage + 1
        _uiState.update { it.copy(isSearchingMore = true) }

        viewModelScope.launch {
            val result = engine.searchBooks(query, page = nextPage, platformKey = current.selectedPlatform)
            val incomingItems = result.blocks.flatMap { it.items }

            _uiState.update { state ->
                val existingKeys = state.searchBlocks
                    .flatMap { it.items }
                    .map { "${it.sourcePlatform}_${it.title}_${it.author}" }
                    .toHashSet()

                val uniqueNewItems = incomingItems.filter { item ->
                    existingKeys.add("${item.sourcePlatform}_${item.title}_${item.author}")
                }

                if (uniqueNewItems.isEmpty()) {
                    state.copy(isSearchingMore = false, hasMoreSearch = false)
                } else {
                    val updatedBlocks = state.searchBlocks.mapIndexed { idx, block ->
                        if (idx == 0) block.copy(items = block.items + uniqueNewItems) else block
                    }
                    state.copy(
                        isSearchingMore = false,
                        searchPage = nextPage,
                        hasMoreSearch = true,
                        searchBlocks = updatedBlocks
                    )
                }
            }
        }
    }

    fun openBookDetail(book: NovelItem) {
        _uiState.update { it.copy(selectedBook = book) }
    }

    fun dismissBookDetail() {
        _uiState.update { it.copy(selectedBook = null) }
    }

    fun startReading(book: NovelItem, chapterIndex: Int = 0) {
        _uiState.update {
            it.copy(selectedBook = null, readingBook = book, readerChapterIndex = chapterIndex)
        }
    }

    fun closeReader() {
        _uiState.update { it.copy(readingBook = null) }
    }

    fun setChapterIndex(index: Int) {
        _uiState.update { it.copy(readerChapterIndex = index.coerceIn(0, 2)) }
    }

    fun changeChapter(delta: Int) {
        _uiState.update {
            it.copy(readerChapterIndex = (it.readerChapterIndex + delta).coerceIn(0, 2))
        }
    }

    fun updateFontSize(delta: Float) {
        _uiState.update {
            it.copy(readerFontSize = (it.readerFontSize + delta).coerceIn(15f, 26f))
        }
    }

    fun selectReaderTheme(theme: ReaderTheme) {
        _uiState.update { it.copy(readerTheme = theme) }
    }
}
