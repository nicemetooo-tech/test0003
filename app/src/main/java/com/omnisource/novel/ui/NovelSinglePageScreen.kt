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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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

    BackHandler(
        enabled = state.readingBook != null ||
            state.showSourceManager ||
            state.showCategoryGrid ||
            state.isSearchActive
    ) {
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
                    loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AccentAmber)
                        }
                    }
                    allItems.isEmpty() -> {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("当前书源未返回可用书目", fontWeight = FontWeight.Bold, color = InkPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    state.diagnostic.message.ifBlank { "可切换至 OpenLibrary 或 Gutendex" },
                                    fontSize = 12.sp,
                                    color = InkSecondary
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.selectSource("openlibrary") },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
                                ) {
                                    Text("切至 OpenLibrary 测试")
                                }
                            }
                        }
                    }
                    else -> {
                        when (state.homeStyle) {
                            HomeStyle.GRID -> {
                                LazyVerticalGrid(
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
                            }
                            HomeStyle.COMPACT -> {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(bottom = 32.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(
                                        items = allItems,
                                        key = { idx, item -> "c_${item.id}_$idx" }
                                    ) { index, book ->
                                        CompactRow(index + 1, book) { viewModel.openBookDetail(book) }
                                    }
                                }
                            }
                            HomeStyle.EDITORIAL -> {
                                LazyColumn(
                                    state = listState,
                                    contentPadding = PaddingValues(bottom = 36.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    blocks.forEach { block ->
                                        if (block.items.isNotEmpty()) {
                                            when (block.layoutHint) {
                                                "banner" -> item(key = block.blockId) {
                                                    HeroBanner(block) { viewModel.openBookDetail(it) }
                                                }
                                                "poster_rail" -> item(key = block.blockId) {
                                                    PosterRail(block) { viewModel.openBookDetail(it) }
                                                }
                                                else -> {
                                                    item(key = "${block.blockId}_h") {
                                                        Text(
                                                            block.title,
                                                            fontSize = 17.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = InkPrimary,
                                                            modifier = Modifier.padding(horizontal = 18.dp)
                                                        )
                                                    }
                                                    itemsIndexed(
                                                        items = block.items,
                                                        key = { idx, it -> "${block.blockId}_${it.id}_$idx" }
                                                    ) { idx, book ->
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
            }
        }

        if (state.showCategoryGrid && activeSource != null) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.setCategoryGridVisible(false) },
                containerColor = WarmPaperBg
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("${activeSource.bookSourceName} · 分类", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
            BookDetailSheet(
                book = book,
                onDismiss = { viewModel.dismissBookDetail() },
                onStartReading = { idx -> viewModel.startReading(book, idx) }
            )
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
        mutableStateOf(
            """[{"id":"my_ol_custom","bookSourceName":"自定义开源书源","sourceType":"open_api","riskLevel":"低","enabled":true,"categories":[{"key":"poetry","name":"诗歌精选","hint":"导入测试"}]}]"""
        )
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = WarmPaperBg) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("书源管理与 JSON 导入", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            if (feedback != null) {
                Text(feedback, fontSize = 12.sp, color = AccentAmber, fontWeight = FontWeight.SemiBold)
            }
            sources.forEach { src ->
                Surface(color = CardSurface, shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(src.bookSourceName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                            Text("风控：${src.riskLevel} · ${src.categories.size} 个目录", fontSize = 11.sp, color = InkSecondary)
                        }
                        Switch(checked = src.enabled, onCheckedChange = { onToggle(src.id, it) })
                    }
                }
            }
            OutlinedTextField(
                value = draftJson,
                onValueChange = { draftJson = it },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onImportJson(draftJson) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
            ) {
                Text("导入并保存书源")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DiagnosticBanner(
    diagnostic: SourceDiagnostic,
    onRetry: () -> Unit,
    onManageSources: () -> Unit
) {
    if (diagnostic.message.isBlank()) return
    val isOk = diagnostic.status == "OK" || diagnostic.status == "CACHED"
    Surface(
        color = if (isOk) Color(0xFFEFF6EF) else Color(0xFFFDECEC),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                diagnostic.message,
                fontSize = 11.sp,
                color = if (isOk) Color(0xFF235D3A) else Color(0xFF991B1B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "书源",
                fontSize = 11.sp,
                color = AccentAmber,
                modifier = Modifier.clickable { onManageSources() }.padding(horizontal = 6.dp)
            )
            Text(
                "重试",
                fontSize = 11.sp,
                color = InkPrimary,
                modifier = Modifier.clickable { onRetry() }
            )
        }
    }
}

@Composable
private fun TopBar(
    isSearchActive: Boolean,
    query: String,
    sourceName: String,
    onToggleSearch: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenSources: () -> Unit,
    onRefresh: () -> Unit
) {
    Surface(color = WarmPaperBg) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSearchActive) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("在「$sourceName」搜索...", fontSize = 13.sp) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, null) }
                    }
                )
                TextButton(onClick = { onToggleSearch(false) }) { Text("取消") }
            } else {
                Column(Modifier.weight(1f)) {
                    Text("墨韵书阁", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Text("多书源导入 · 诊断兜底 · 风格切换", fontSize = 12.sp, color = InkSecondary)
                }
                IconButton(onClick = { onToggleSearch(true) }) { Icon(Icons.Rounded.Search, "搜索") }
                IconButton(onClick = onOpenSources) { Icon(Icons.Rounded.Source, "书源") }
                IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "刷新") }
            }
        }
    }
}

@Composable
private fun SourceSwitchBar(
    sources: List<BookSourceRule>,
    selectedSourceId: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(sources, key = { it.id }) { src ->
            val sel = src.id == selectedSourceId
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (sel) InkPrimary else CardSurface)
                    .border(1.dp, if (sel) InkPrimary else Color(0xFFE2DCD3), RoundedCornerShape(14.dp))
                    .clickable { onSelect(src.id) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    src.bookSourceName,
                    fontSize = 12.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    color = if (sel) Color.White else InkSecondary
                )
            }
        }
    }
}

@Composable
private fun CategoryBar(
    source: BookSourceRule,
    selectedCategoryKey: String,
    onSelectCategory: (String) -> Unit,
    onOpenGrid: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(source.categories, key = { it.key }) { cat ->
                val sel = cat.key == selectedCategoryKey
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (sel) AccentAmberSoft else CardSurface)
                        .border(1.dp, if (sel) AccentAmber else Color(0xFFE8E2D9), RoundedCornerShape(16.dp))
                        .clickable { onSelectCategory(cat.key) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(cat.name, fontSize = 12.sp, color = if (sel) AccentAmber else InkPrimary)
                }
            }
        }
        IconButton(onClick = onOpenGrid, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.GridView, "全部类目", tint = AccentAmber)
        }
    }
}

@Composable
private fun StyleSwitchBar(currentStyle: HomeStyle, onSelectStyle: (HomeStyle) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HomeStyle.entries.forEach { st ->
            FilterChip(
                selected = st == currentStyle,
                onClick = { onSelectStyle(st) },
                label = { Text(st.label, fontSize = 11.sp) }
            )
        }
    }
}

@Composable
private fun GridBookCard(book: NovelItem, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardSurface)
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        AsyncImage(
            model = book.cover,
            contentDescription = book.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEAE4DC))
        )
        Spacer(Modifier.height(6.dp))
        Text(book.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(book.author, fontSize = 11.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CompactRow(rank: Int, book: NovelItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CardSurface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("#$rank", fontSize = 12.sp, color = AccentAmber, modifier = Modifier.width(34.dp))
        Column(Modifier.weight(1f)) {
            Text(book.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(book.subtitle, fontSize = 11.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HeroBanner(block: ContentBlock, onBookClick: (NovelItem) -> Unit) {
    val pager = rememberPagerState(pageCount = { block.items.size })
    HorizontalPager(
        state = pager,
        contentPadding = PaddingValues(horizontal = 18.dp),
        pageSpacing = 12.dp
    ) { page ->
        val book = block.items[page]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF2B2520), Color(0xFF473A30))))
                .clickable { onBookClick(book) }
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = book.cover,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(88.dp)
                        .height(126.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF3A322C))
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(book.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(book.subtitle, color = Color(0xFFD6CEC6), fontSize = 12.sp, maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Text(book.summary, color = Color(0xFFB5ABA1), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PosterRail(block: ContentBlock, onBookClick: (NovelItem) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(block.items, key = { it.id }) { book ->
            Column(Modifier.width(102.dp).clickable { onBookClick(book) }) {
                AsyncImage(
                    model = book.cover,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEAE4DC))
                )
                Spacer(Modifier.height(6.dp))
                Text(book.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.author, fontSize = 11.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RankRow(rank: Int, book: NovelItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardSurface)
            .border(1.dp, Color(0xFFF0EAE1), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rank.toString().padStart(2, '0'),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AccentAmber,
            modifier = Modifier.width(32.dp)
        )
        AsyncImage(
            model = book.cover,
            contentDescription = book.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(54.dp)
                .height(76.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEAE4DC))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(book.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(book.subtitle, fontSize = 12.sp, color = InkSecondary, maxLines = 1)
            Text(book.summary, fontSize = 12.sp, color = Color(0xFF8C827A), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BookDetailSheet(
    book: NovelItem,
    onDismiss: () -> Unit,
    onStartReading: (Int) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = WarmPaperBg) {
        Column(Modifier.padding(20.dp)) {
            Text(book.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("${book.author} · ${book.sourcePlatform}", fontSize = 13.sp, color = InkSecondary)
            Spacer(Modifier.height(10.dp))
            Text(book.summary, fontSize = 14.sp, color = InkSecondary)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onStartReading(0) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
            ) {
                Icon(Icons.Rounded.AutoStories, null)
                Spacer(Modifier.width(8.dp))
                Text("进入试读")
            }
        }
    }
}

@Composable
private fun ReaderOverlay(
    book: NovelItem,
    chapterIndex: Int,
    fontSize: Float,
    theme: ReaderTheme,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onChangeChapter: (Int) -> Unit,
    onFontDelta: (Float) -> Unit,
    onSelectTheme: (ReaderTheme) -> Unit
) {
    var showToc by remember { mutableStateOf(false) }
    val bg = Color(theme.bgHex)
    val fg = Color(theme.textHex)
    val chapters = remember(book.title) {
        listOf(
            "第一章 序幕" to "《${book.title}》试读章节。\n\n${book.summary}",
            "第二章 推进" to "当前书源已接通书目与诊断体系，后续接入章节正文接口即可替换此处内容。",
            "第三章 尾声" to "试读结束，可返回切换其他书源或排版风格。"
        )
    }
    val cur = chapters[chapterIndex.coerceIn(0, chapters.lastIndex)]
    Box(
        Modifier
            .fillMaxSize()
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showToc = false }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", tint = fg) }
                Text(book.title, color = fg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { showToc = true }) { Icon(Icons.Rounded.MenuBook, "目录", tint = AccentAmber) }
            }
            Spacer(Modifier.height(16.dp))
            Text(cur.first, fontSize = (fontSize + 4f).sp, fontWeight = FontWeight.Bold, color = fg)
            Spacer(Modifier.height(12.dp))
            Text(cur.second, fontSize = fontSize.sp, lineHeight = (fontSize * 1.75f).sp, color = fg)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onFontDelta(-1f) }) {
                    Icon(Icons.Rounded.FormatSize, null, tint = fg)
                    Text("-", color = fg)
                }
                OutlinedButton(onClick = { onFontDelta(1f) }) {
                    Icon(Icons.Rounded.FormatSize, null, tint = fg)
                    Text("+", color = fg)
                }
                OutlinedButton(onClick = { onChangeChapter(-1) }, enabled = chapterIndex > 0) {
                    Text("上一章", color = fg)
                }
                Button(
                    onClick = { onChangeChapter(1) },
                    enabled = chapterIndex < chapters.lastIndex,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
                ) {
                    Text("下一章")
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderTheme.entries.forEach { t ->
                    FilterChip(selected = t == theme, onClick = { onSelectTheme(t) }, label = { Text(t.label) })
                }
            }
        }
        if (showToc) {
            Surface(
                color = bg,
                shadowElevation = 10.dp,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    chapters.forEachIndexed { idx, pair ->
                        Text(
                            pair.first,
                            color = if (idx == chapterIndex) AccentAmber else fg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectChapter(idx); showToc = false }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
