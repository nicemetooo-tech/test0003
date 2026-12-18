package com.omnisource.novel.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnisource.novel.engine.BookSourceRepository
import com.omnisource.novel.model.BookSourceRule
import com.omnisource.novel.model.ContentBlock
import com.omnisource.novel.model.HomeStyle
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.ReaderTheme
import com.omnisource.novel.model.SourceDiagnostic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NovelUiState(
    val sources: List<BookSourceRule> = emptyList(),
    val selectedSourceId: String = "openlibrary",
    val selectedCategoryKey: String = "science_fiction",
    val homeStyle: HomeStyle = HomeStyle.EDITORIAL,
    val showCategoryGrid: Boolean = false,
    val showSourceManager: Boolean = false,
    val importFeedback: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val blocks: List<ContentBlock> = emptyList(),
    val diagnostic: SourceDiagnostic = SourceDiagnostic(),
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
    val readerTheme: ReaderTheme = ReaderTheme.SEPIA
)

class NovelViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = BookSourceRepository(application)
    private val _uiState = MutableStateFlow(NovelUiState())
    val uiState: StateFlow<NovelUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        val loaded = repo.loadSources()
        val firstEnabled = loaded.firstOrNull { it.enabled } ?: loaded.first()
        val firstCat = firstEnabled.categories.first()
        _uiState.update {
            it.copy(
                sources = loaded,
                selectedSourceId = firstEnabled.id,
                selectedCategoryKey = firstCat.key
            )
        }
        loadSourceCategory(firstEnabled.id, firstCat.key, forceRefresh = false)
    }

    fun setHomeStyle(style: HomeStyle) {
        _uiState.update { it.copy(homeStyle = style) }
    }

    fun setCategoryGridVisible(visible: Boolean) {
        _uiState.update { it.copy(showCategoryGrid = visible) }
    }

    fun setSourceManagerVisible(visible: Boolean) {
        _uiState.update { it.copy(showSourceManager = visible, importFeedback = null) }
    }

    fun toggleSourceEnabled(sourceId: String, enabled: Boolean) {
        val updated = _uiState.value.sources.map {
            if (it.id == sourceId) it.copy(enabled = enabled) else it
        }
        repo.saveSources(updated)
        val activeStillEnabled = updated.any { it.id == _uiState.value.selectedSourceId && it.enabled }
        val nextSource = if (activeStillEnabled) {
            _uiState.value.selectedSourceId
        } else {
            (updated.firstOrNull { it.enabled } ?: updated.first()).id
        }
        val nextCat = updated.first { it.id == nextSource }.categories.first().key
        _uiState.update { it.copy(sources = updated) }
        loadSourceCategory(nextSource, nextCat, forceRefresh = false)
    }

    fun importSources(rawJson: String) {
        val res = repo.importSourcesFromJson(rawJson)
        res.fold(
            onSuccess = { list ->
                val target = list.last()
                _uiState.update {
                    it.copy(
                        sources = list,
                        importFeedback = "已导入/更新书源「${target.bookSourceName}」，当前共 ${list.size} 个书源"
                    )
                }
            },
            onFailure = { err ->
                _uiState.update { it.copy(importFeedback = "导入失败：${err.message ?: "JSON 格式错误"}") }
            }
        )
    }

    fun selectSource(sourceId: String, forceRefresh: Boolean = false) {
        val src = _uiState.value.sources.firstOrNull { it.id == sourceId } ?: return
        val firstCat = src.categories.firstOrNull()?.key ?: "science_fiction"
        loadSourceCategory(src.id, firstCat, forceRefresh)
    }

    fun selectCategory(categoryKey: String, forceRefresh: Boolean = false) {
        loadSourceCategory(_uiState.value.selectedSourceId, categoryKey, forceRefresh)
    }

    fun loadSourceCategory(sourceId: String, categoryKey: String, forceRefresh: Boolean = false) {
        val src = _uiState.value.sources.firstOrNull { it.id == sourceId } ?: return
        val cat = src.categories.firstOrNull { it.key == categoryKey } ?: src.categories.first()
        _uiState.update {
            it.copy(
                selectedSourceId = src.id,
                selectedCategoryKey = cat.key,
                showCategoryGrid = false,
                isLoading = true,
                isLoadingMore = false,
                currentPage = 0,
                hasMore = true
            )
        }
        viewModelScope.launch {
            val pageData = repo.loadPage(src, cat, page = 0, forceRefresh = forceRefresh)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    blocks = pageData.blocks,
                    diagnostic = pageData.diagnostic,
                    hasMore = pageData.blocks.any { b -> b.items.isNotEmpty() }
                )
            }
        }
    }

    fun refreshCurrent(forceRefresh: Boolean = true) {
        val st = _uiState.value
        if (st.isSearchActive) {
            onSearchQueryChange(st.searchQuery)
        } else {
            loadSourceCategory(st.selectedSourceId, st.selectedCategoryKey, forceRefresh = forceRefresh)
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        val src = st.sources.firstOrNull { it.id == st.selectedSourceId } ?: return
        val cat = src.categories.firstOrNull { it.key == st.selectedCategoryKey } ?: src.categories.first()
        val nextPage = st.currentPage + 1
        _uiState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val pageData = repo.loadPage(src, cat, page = nextPage, forceRefresh = false)
            val incoming = pageData.blocks.flatMap { it.items }
            _uiState.update { cur ->
                val seen = cur.blocks.flatMap { it.items }.map { "${it.title}_${it.author}" }.toHashSet()
                val unique = incoming.filter { seen.add("${it.title}_${it.author}") }
                if (unique.isEmpty()) {
                    cur.copy(isLoadingMore = false, hasMore = false, diagnostic = pageData.diagnostic)
                } else {
                    val merged = if (cur.blocks.any { it.blockId == "rank_main" }) {
                        cur.blocks.map { b -> if (b.blockId == "rank_main") b.copy(items = b.items + unique) else b }
                    } else {
                        cur.blocks + ContentBlock("rank_main", "${cat.name}榜单", "rank_list", unique)
                    }
                    cur.copy(
                        isLoadingMore = false,
                        currentPage = nextPage,
                        hasMore = true,
                        blocks = merged,
                        diagnostic = pageData.diagnostic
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
                searchBlocks = if (!active) emptyList() else it.searchBlocks
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        val src = _uiState.value.sources.firstOrNull { it.id == _uiState.value.selectedSourceId } ?: return
        _uiState.update { it.copy(searchQuery = query, searchPage = 0, hasMoreSearch = true) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchBlocks = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            _uiState.update { it.copy(isSearching = true) }
            val pageData = repo.searchBooks(src, query.trim(), page = 0)
            val count = pageData.blocks.sumOf { it.items.size }
            _uiState.update {
                it.copy(
                    isSearching = false,
                    searchPage = 0,
                    hasMoreSearch = count > 0,
                    searchBlocks = pageData.blocks,
                    diagnostic = pageData.diagnostic
                )
            }
        }
    }

    fun loadMoreSearch() {
        val st = _uiState.value
        val q = st.searchQuery.trim()
        if (q.isBlank() || st.isSearching || st.isSearchingMore || !st.hasMoreSearch) return
        val src = st.sources.firstOrNull { it.id == st.selectedSourceId } ?: return
        val nextPage = st.searchPage + 1
        _uiState.update { it.copy(isSearchingMore = true) }
        viewModelScope.launch {
            val pageData = repo.searchBooks(src, q, page = nextPage)
            val incoming = pageData.blocks.flatMap { it.items }
            _uiState.update { cur ->
                val seen = cur.searchBlocks.flatMap { it.items }.map { "${it.title}_${it.author}" }.toHashSet()
                val unique = incoming.filter { seen.add("${it.title}_${it.author}") }
                if (unique.isEmpty()) {
                    cur.copy(isSearchingMore = false, hasMoreSearch = false)
                } else {
                    val merged = cur.searchBlocks.mapIndexed { idx, b ->
                        if (idx == 0) b.copy(items = b.items + unique) else b
                    }
                    cur.copy(isSearchingMore = false, searchPage = nextPage, hasMoreSearch = true, searchBlocks = merged)
                }
            }
        }
    }

    fun openBookDetail(book: NovelItem) = _uiState.update { it.copy(selectedBook = book) }
    fun dismissBookDetail() = _uiState.update { it.copy(selectedBook = null) }
    fun startReading(book: NovelItem, index: Int = 0) =
        _uiState.update { it.copy(selectedBook = null, readingBook = book, readerChapterIndex = index) }
    fun closeReader() = _uiState.update { it.copy(readingBook = null) }
    fun setChapterIndex(index: Int) = _uiState.update { it.copy(readerChapterIndex = index.coerceIn(0, 2)) }
    fun changeChapter(delta: Int) =
        _uiState.update { it.copy(readerChapterIndex = (it.readerChapterIndex + delta).coerceIn(0, 2)) }
    fun updateFontSize(delta: Float) =
        _uiState.update { it.copy(readerFontSize = (it.readerFontSize + delta).coerceIn(15f, 26f)) }
    fun selectReaderTheme(theme: ReaderTheme) = _uiState.update { it.copy(readerTheme = theme) }
}
