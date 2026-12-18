@file:OptIn(ExperimentalMaterial3Api::class)

package com.omnisource.novel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.omnisource.novel.model.BookSourceRule
import com.omnisource.novel.model.ContentBlock
import com.omnisource.novel.model.HomeStyle
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.ReaderTheme
import com.omnisource.novel.model.SourceDiagnostic
import kotlinx.coroutines.flow.distinctUntilChanged

private val WarmPaperBg = Color(0xFFFAF8F5)
private val CardSurface = Color(0xFFFFFFFF)
private val InkPrimary = Color(0xFF1E1B18)
private val InkSecondary = Color(0xFF6E655F)
private val AccentAmber = Color(0xFFC86D2D)
private val AccentAmberSoft = Color(0xFFF6E8DC)

@Composable
fun NovelSinglePageScreen(
    modifier: Modifier = Modifier,
    viewModel: NovelViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val enabledSources = remember(state.sources) { state.sources.filter { it.enabled } }
    val activeSource = remember(state.sources, state.selectedSourceId) {
        state.sources.firstOrNull { it.id == state.selectedSourceId } ?: state.sources.firstOrNull()
    }
    val activeCategory = remember(activeSource, state.selectedCategoryKey) {
        activeSource?.categories?.firstOrNull { it.key == state.selectedCategoryKey }
            ?: activeSource?.categories?.firstOrNull()
    }

    LaunchedEffect(state.selectedSourceId, state.selectedCategoryKey, state.isSearchActive) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState, state.isSearchActive) {
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 4
        }.distinctUntilChanged().collect { shouldLoadMore ->
            if (shouldLoadMore) {
                if (state.isSearchActive) viewModel.loadMoreSearch() else viewModel.loadMore()
            }
        }
    }

    BackHandler(enabled = state.readingBook != null || state.showSourceManager || state.showCategoryGrid || state.isSearchActive) {
        when {
            state.readingBook != null -> viewModel.closeReader()
            state.showSourceManager -> viewModel.setSourceManagerVisible(false)
            state.showCategoryGrid -> viewModel.setCategoryGridVisible(false)
            state.isSearchActive -> viewModel.toggleSearch(false)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(WarmPaperBg)) {
        Scaffold(
            containerColor = WarmPaperBg,
            topBar = {
                TopBar(
                    isSearchActive = state.isSearchActive,
                    query = state.searchQuery,
                    sourceName = activeSource?.bookSourceName.orEmpty(),
                    onToggleSearch = { viewModel.toggleSearch(it) },
                    onQueryChange = { viewModel.onSearchQueryChange(it) },
                    onOpenSources = { viewModel.setSourceManagerVisible(true) },
                    onRefresh = { viewModel.refreshCurrent(forceRefresh = true) }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (!state.isSearchActive) {
                    SourceSwitchBar(
                        sources = if (enabledSources.isNotEmpty()) enabledSources else state.sources,
                        selectedSourceId = state.selectedSourceId,
                        onSelect = { viewModel.selectSource(it) }
                    )
                    if (activeSource != null) {
                        CategoryBar(
                            source = activeSource,
                            selectedCategoryKey = activeCategory?.key.orEmpty(),
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onOpenGrid = { viewModel.setCategoryGridVisible(true) }
                        )
                    }
                    StyleSwitchBar(
                        currentStyle = state.homeStyle,
                        onSelectStyle = { viewModel.setHomeStyle(it) }
                    )
                }

                DiagnosticBanner(
                    diagnostic = state.diagnostic,
                    onRetry = { viewModel.refreshCurrent(forceRefresh = true) },
                    onManageSources = { viewModel.setSourceManagerVisible(true) }
                )

                val blocks = if (state.isSearchActive) state.searchBlocks else state.blocks
                val loading = if (state.isSearchActive) state.isSearching else state.isLoading
                val allItems = remember(blocks) { blocks.flatMap { it.items } }

                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AccentAmber)
                    }
                    allItems.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("当前书源未返回可用书目", fontWeight = FontWeight.Bold, color = InkPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(state.diagnostic.message.ifBlank { "可切换至 OpenLibrary 或 Gutendex" }, fontSize = 12.sp, color = InkSecondary)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { viewModel.selectSource("openlibrary") }, colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)) {
                                Text("切至 OpenLibrary 测试")
                            }
                        }
                    }
                    else -> when (state.homeStyle) {
                        HomeStyle.GRID -> LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = allItems,
                                key = { idx, item -> "g_${item.id}_$idx" }
                            ) { _, book ->
                                GridBookCard(book = book, onClick = { viewModel.openBookDetail(book) })
                            }
                        }
                        HomeStyle.COMPACT -> LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(allItems, key = { idx, item -> "c_${item.id}_$idx" }) { index, book ->
                                CompactRow(index + 1, book) { viewModel.openBookDetail(book) }
                            }
                        }
                        HomeStyle.EDITORIAL -> LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            blocks.forEach { block ->
                                if (block.items.isNotEmpty()) {
                                    when (block.layoutHint) {
                                        "banner" -> item(key = block.blockId) { HeroBanner(block) { viewModel.openBookDetail(it) } }
                                        "poster_rail" -> item(key = block.blockId) { PosterRail(block) { viewModel.openBookDetail(it) } }
                                        else -> {
                                            item(key = "${block.blockId}_h") {
                                                Text(block.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = InkPrimary, modifier = Modifier.padding(horizontal = 18.dp))
                                            }
                                            itemsIndexed(block.items, key = { idx, it -> "${block.blockId}_${it.id}_$idx" }) { idx, book ->
                                                RankRow(idx + 1, book) { viewModel.openBookDetail(book) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showCategoryGrid && activeSource != null) {
            ModalBottomSheet(onDismissRequest = { viewModel.setCategoryGridVisible(false) }, containerColor = WarmPaperBg) {
                Column(Modifier.padding(18.dp)) {
                    Text("${activeSource.bookSourceName} · 分类", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(activeSource.categories, key = { it.key }) { cat ->
                            Surface(
                                color = if (cat.key == activeCategory?.key) AccentAmberSoft else CardSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { viewModel.selectCategory(cat.key) }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(cat.name, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                                    Text(cat.hint, fontSize = 11.sp, color = InkSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.showSourceManager) {
            SourceManagerSheet(
                sources = state.sources,
                feedback = state.importFeedback,
                onDismiss = { viewModel.setSourceManagerVisible(false) },
                onToggle = { id, en -> viewModel.toggleSourceEnabled(id, en) },
                onImportJson = { raw -> viewModel.importSources(raw) }
            )
        }

        state.selectedBook?.let { book ->
            BookDetailSheet(book = book, onDismiss = { viewModel.dismissBookDetail() }, onStartReading = { idx -> viewModel.startReading(book, idx) })
        }

        AnimatedVisibility(visible = state.readingBook != null, enter = fadeIn(), exit = fadeOut()) {
            state.readingBook?.let { book ->
                ReaderOverlay(
                    book = book,
                    chapterIndex = state.readerChapterIndex,
                    fontSize = state.readerFontSize,
                    theme = state.readerTheme,
                    onBack = { viewModel.closeReader() },
                    onSelectChapter = { viewModel.setChapterIndex(it) },
                    onChangeChapter = { viewModel.changeChapter(it) },
                    onFontDelta = { viewModel.updateFontSize(it) },
                    onSelectTheme = { viewModel.selectReaderTheme(it) }
                )
            }
        }
    }
}

@Composable
private fun SourceManagerSheet(
    sources: List<BookSourceRule>,
    feedback: String?,
    onDismiss: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onImportJson: (String) -> Unit
) {
    var draftJson by remember {
        mutableStateOf("""[{"id":"my_ol_custom","bookSourceName":"自定义开源书源","sourceType":"open_api","riskLevel":"低","enabled":true,"categories":[{"key":"poetry","name":"诗歌精选","hint":"导入测试"}]}]""")
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = WarmPaperBg) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("书源管理与 JSON 导入", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            if (feedback != null) Text(feedback, fontSize = 12.sp, color = AccentAmber, fontWeight = FontWeight.SemiBold)
            sources.forEach { src ->
                Surface(color = CardSurface, shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(src.bookSourceName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                            Text("风控：${src.riskLevel} ·${src.categories.size} 个目录", fontSize = 11.sp, color = InkSecondary)
                        }
                        Switch(checked = src.enabled, onCheckedChange = { onToggle(src.id, it) })
                    }
                }
            }
