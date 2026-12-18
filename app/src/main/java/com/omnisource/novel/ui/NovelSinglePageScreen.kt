package com.omnisource.novel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.omnisource.novel.model.CategoryOption
import com.omnisource.novel.model.ContentBlock
import com.omnisource.novel.model.NovelItem
import com.omnisource.novel.model.PlatformCatalog
import com.omnisource.novel.model.ReaderTheme
import kotlinx.coroutines.flow.distinctUntilChanged

private val WarmPaperBg = Color(0xFFFAF8F5)
private val CardSurface = Color(0xFFFFFFFF)
private val InkPrimary = Color(0xFF1E1B18)
private val InkSecondary = Color(0xFF6E655F)
private val AccentAmber = Color(0xFFC86D2D)
private val AccentAmberSoft = Color(0xFFF6E8DC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelSinglePageScreen(
    modifier: Modifier = Modifier,
    viewModel: NovelViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val currentPlatformCatalog = remember(state.platforms, state.selectedPlatform) {
        state.platforms.firstOrNull { it.key == state.selectedPlatform } ?: state.platforms.first()
    }

    LaunchedEffect(state.selectedPlatform, state.selectedCategory, state.isSearchActive) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(listState, state.isSearchActive) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 4
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore ->
                if (shouldLoadMore) {
                    if (state.isSearchActive) viewModel.loadMoreSearch() else viewModel.loadMore()
                }
            }
    }

    BackHandler(enabled = state.readingBook != null || state.isSearchActive || state.showCategoryGrid) {
        when {
            state.readingBook != null -> viewModel.closeReader()
            state.showCategoryGrid -> viewModel.setCategoryGridVisible(false)
            state.isSearchActive -> viewModel.toggleSearch(false)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WarmPaperBg)
    ) {
        Scaffold(
            containerColor = WarmPaperBg,
            topBar = {
                EditorialTopBar(
                    isSearchActive = state.isSearchActive,
                    searchQuery = state.searchQuery,
                    platformName = currentPlatformCatalog.name,
                    onToggleSearch = { viewModel.toggleSearch(it) },
                    onQueryChange = { viewModel.onSearchQueryChange(it) },
                    onRefresh = { viewModel.refreshCurrent(forceRefresh = true) }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!state.isSearchActive) {
                    PlatformSwitchBar(
                        platforms = state.platforms,
                        selectedPlatform = state.selectedPlatform,
                        onSelectPlatform = { viewModel.selectPlatform(it) }
                    )
                    SubCategoryDirectoryBar(
                        platformName = currentPlatformCatalog.name,
                        tagline = state.platformTagline,
                        categories = currentPlatformCatalog.categories,
                        selectedCategory = state.selectedCategory,
                        onSelectCategory = { viewModel.selectCategory(it) },
                        onOpenGrid = { viewModel.setCategoryGridVisible(true) }
                    )
                }

                val activeBlocks = if (state.isSearchActive) state.searchBlocks else state.blocks
                val showSpinner = if (state.isSearchActive) state.isSearching else state.isLoading
                val isLoadingMore = if (state.isSearchActive) state.isSearchingMore else state.isLoadingMore
                val hasMore = if (state.isSearchActive) state.hasMoreSearch else state.hasMore
                val currentPage = if (state.isSearchActive) state.searchPage else state.currentPage
                val totalLoadedBooks = activeBlocks.sumOf { it.items.size }

                when {
                    showSpinner -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = AccentAmber, strokeWidth = 3.dp)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (state.isSearchActive)
                                        "正在检索「" + currentPlatformCatalog.name + "」书目..."
                                    else
                                        "正在同步 " + currentPlatformCatalog.name + " 独立目录...",
                                    color = InkSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    activeBlocks.isEmpty() || activeBlocks.all { it.items.isEmpty() } -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (state.isSearchActive && state.searchQuery.isNotBlank())
                                    "当前平台未找到相关书籍，换个关键词或切换平台试试"
                                else
                                    "当前分类暂无数据，可点击右上角刷新或切换目录",
                                color = InkSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            activeBlocks.forEach { block ->
                                if (block.items.isNotEmpty()) {
                                    when (block.layoutHint) {
                                        "banner" -> item(key = block.blockId) {
                                            HeroBannerSection(
                                                block = block,
                                                onBookClick = { viewModel.openBookDetail(it) }
                                            )
                                        }

                                        "poster_rail" -> item(key = block.blockId) {
                                            PosterRailSection(
                                                block = block,
                                                onBookClick = { viewModel.openBookDetail(it) }
                                            )
                                        }

                                        else -> {
                                            item(key = "${block.blockId}_header") {
                                                SectionHeader(
                                                    title = block.title,
                                                    subtitle = "已加载 ${block.items.size} 本"
                                                )
                                            }
                                            itemsIndexed(
                                                items = block.items,
                                                key = { idx, item -> "${block.blockId}_${item.id}_$idx" }
                                            ) { index, book ->
                                                RankListRow(
                                                    rank = index + 1,
                                                    book = book,
                                                    onClick = { viewModel.openBookDetail(book) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "pagination_footer") {
                                PaginationFooter(
                                    isLoadingMore = isLoadingMore,
                                    hasMore = hasMore,
                                    nextPageNumber = currentPage + 2,
                                    totalCount = totalLoadedBooks,
                                    onManualLoadMore = {
                                        if (state.isSearchActive) viewModel.loadMoreSearch()
                                        else viewModel.loadMore()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.showCategoryGrid) {
            CategoryGridBottomSheet(
                platformName = currentPlatformCatalog.name,
                categories = currentPlatformCatalog.categories,
                selectedCategory = state.selectedCategory,
                onDismiss = { viewModel.setCategoryGridVisible(false) },
                onSelectCategory = { viewModel.selectCategory(it) }
            )
        }

        state.selectedBook?.let { book ->
            BookDetailBottomSheet(
                book = book,
                onDismiss = { viewModel.dismissBookDetail() },
                onStartReading = { index -> viewModel.startReading(book, index) }
            )
        }

        AnimatedVisibility(
            visible = state.readingBook != null,
            enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut()
        ) {
            state.readingBook?.let { book ->
                ImmersiveReaderOverlay(
                    book = book,
                    chapterIndex = state.readerChapterIndex,
                    fontSize = state.readerFontSize,
                    lineHeightMultiplier = state.readerLineHeightMultiplier,
                    theme = state.readerTheme,
                    onBack = { viewModel.closeReader() },
                    onSelectChapter = { viewModel.setChapterIndex(it) },
                    onChangeChapter = { viewModel.changeChapter(it) },
                    onFontSizeDelta = { viewModel.updateFontSize(it) },
                    onSelectTheme = { viewModel.selectReaderTheme(it) }
                )
            }
        }
    }
}

@Composable
private fun PlatformSwitchBar(
    platforms: List<PlatformCatalog>,
    selectedPlatform: String,
    onSelectPlatform: (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(platforms, key = { it.key }) { platform ->
            val selected = platform.key == selectedPlatform
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) InkPrimary else CardSurface)
                    .border(
                        width = 1.dp,
                        color = if (selected) InkPrimary else Color(0xFFE2DCD3),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectPlatform(platform.key) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = platform.name,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else InkSecondary
                )
            }
        }
    }
}

@Composable
private fun SubCategoryDirectoryBar(
    platformName: String,
    tagline: String,
    categories: List<CategoryOption>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onOpenGrid: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$platformName · 独立目录（${categories.size} 类）",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentAmber
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenGrid() }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "全部展开",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentAmber
                )
            }
        }

        if (tagline.isNotBlank()) {
            Text(
                text = tagline,
                fontSize = 11.sp,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories, key = { it.key }) { cat ->
                val selected = cat.key == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) AccentAmberSoft else CardSurface)
                        .border(
                            width = 1.dp,
                            color = if (selected) AccentAmber else Color(0xFFE8E2D9),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectCategory(cat.key) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat.name,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) AccentAmber else InkPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryGridBottomSheet(
    platformName: String,
    categories: List<CategoryOption>,
    selectedCategory: String,
    onDismiss: () -> Unit,
    onSelectCategory: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WarmPaperBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .heightIn(max = 460.dp)
        ) {
            Text(
                text = "$platformName · 全部类目（${categories.size}）",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(categories, key = { it.key }) { cat ->
                    val selected = cat.key == selectedCategory
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AccentAmberSoft else CardSurface)
                            .border(
                                1.dp,
                                if (selected) AccentAmber else Color(0xFFE7E1D8),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectCategory(cat.key) }
                            .padding(12.dp)
                    ) {
                        Text(
                            text = cat.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) AccentAmber else InkPrimary
                        )
                        if (cat.hint.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cat.hint,
                                fontSize = 11.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaginationFooter(
    isLoadingMore: Boolean,
    hasMore: Boolean,
    nextPageNumber: Int,
    totalCount: Int,
    onManualLoadMore: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoadingMore -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = AccentAmber,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "正在拉取第 $nextPageNumber 页更多书目...",
                        fontSize = 13.sp,
                        color = InkSecondary
                    )
                }
            }

            hasMore -> {
                TextButton(onClick = onManualLoadMore) {
                    Text(
                        text = "继续上拉或点击加载第 $nextPageNumber 页（当前共 $totalCount 本）",
                        fontSize = 12.sp,
                        color = AccentAmber
                    )
                }
            }

            else -> {
                Text(
                    text = "— 已全部加载完毕 · 共 $totalCount 本精选书目 —",
                    fontSize = 12.sp,
                    color = InkSecondary
                )
            }
        }
    }
}

@Composable
private fun EditorialTopBar(
    isSearchActive: Boolean,
    searchQuery: String,
    platformName: String,
    onToggleSearch: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit
) {
    Surface(color = WarmPaperBg) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSearchActive) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("仅在「" + platformName + "」内搜索...", fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentAmber)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = AccentAmber,
                        unfocusedBorderColor = Color(0xFFE5DFD7)
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = { onToggleSearch(false) }) {
                    Text("取消", color = InkPrimary, fontWeight = FontWeight.Medium)
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "墨韵书阁",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "单平台独立切换 · 全量分类矩阵",
                        fontSize = 12.sp,
                        color = InkSecondary
                    )
                }
                IconButton(
                    onClick = { onToggleSearch(true) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CardSurface)
                        .border(1.dp, Color(0xFFECE6DE), CircleShape)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "搜索", tint = InkPrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(CardSurface)
                        .border(1.dp, Color(0xFFECE6DE), CircleShape)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = InkPrimary)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        if (subtitle != null) {
            Text(text = subtitle, fontSize = 12.sp, color = InkSecondary)
        }
    }
}

@Composable
private fun HeroBannerSection(
    block: ContentBlock,
    onBookClick: (NovelItem) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { block.items.size })
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = block.title,
            subtitle = "${pagerState.currentPage + 1} / ${block.items.size}"
        )
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 18.dp),
            pageSpacing = 14.dp
        ) { page ->
            val book = block.items[page]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = Color(0x22000000))
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF2B2520), Color(0xFF473A30))
                        )
                    )
                    .clickable { onBookClick(book) }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = book.cover,
                        contentDescription = book.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(96.dp)
                            .height(136.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF3A322C))
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(color = AccentAmber, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = book.categoryName.ifBlank { book.badge.ifBlank { "精选" } },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = book.title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = book.subtitle,
                            color = Color(0xFFD6CEC6),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = book.summary,
                            color = Color(0xFFB5ABA1),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterRailSection(
    block: ContentBlock,
    onBookClick: (NovelItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = block.title, subtitle = "左滑查看更多")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(block.items, key = { it.id }) { book ->
                Column(
                    modifier = Modifier
                        .width(108.dp)
                        .clickable { onBookClick(book) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .shadow(4.dp, RoundedCornerShape(10.dp), spotColor = Color(0x1F000000))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFEAE4DC))
                    ) {
                        AsyncImage(
                            model = book.cover,
                            contentDescription = book.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (book.badge.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xCC1E1B18))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = book.badge,
                                    color = Color(0xFFF6D399),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = book.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = book.author,
                        fontSize = 12.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RankListRow(
    rank: Int,
    book: NovelItem,
    onClick: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> Color(0xFFD97706)
        2 -> Color(0xFF64748B)
        3 -> Color(0xFFB45309)
        else -> InkSecondary
    }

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
            text = rank.toString().padStart(2, '0'),
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = rankColor,
            modifier = Modifier.width(34.dp)
        )
        AsyncImage(
            model = book.cover,
            contentDescription = book.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(56.dp)
                .height(78.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFEAE4DC))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = book.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val tagText = book.ratingTag.ifBlank { book.categoryName }
                if (tagText.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentAmberSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tagText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = book.subtitle,
                fontSize = 12.sp,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = book.summary,
                fontSize = 12.sp,
                color = Color(0xFF8C827A),
                maxLines = 2,
                lineHeight = 16.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookDetailBottomSheet(
    book: NovelItem,
    onDismiss: () -> Unit,
    onStartReading: (Int) -> Unit
) {
    val previewChapters = remember(book.id) {
        listOf("第一章 序幕与初遇", "第二章 暗流涌动", "第三章 破晓之时")
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WarmPaperBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                AsyncImage(
                    model = book.cover,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(104.dp)
                        .height(146.dp)
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEAE4DC))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "作者：" + book.author,
                        fontSize = 14.sp,
                        color = InkSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {},
                            label = { Text(book.sourcePlatform.ifBlank { "书源" }, fontSize = 12.sp) }
                        )
                        AssistChip(
                            onClick = {},
                            label = { Text(book.categoryName.ifBlank { "精选" }, fontSize = 12.sp) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "内容简介",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = book.summary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = InkSecondary,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "试读章节索引（点击直达）",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = InkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            previewChapters.forEachIndexed { idx, title ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onStartReading(idx) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = title, fontSize = 13.sp, color = InkPrimary)
                    Text(text = "试读", fontSize = 12.sp, color = AccentAmber)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onStartReading(0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("进入沉浸试读", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ImmersiveReaderOverlay(
    book: NovelItem,
    chapterIndex: Int,
    fontSize: Float,
    lineHeightMultiplier: Float,
    theme: ReaderTheme,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit,
    onChangeChapter: (Int) -> Unit,
    onFontSizeDelta: (Float) -> Unit,
    onSelectTheme: (ReaderTheme) -> Unit
) {
    var showHud by remember { mutableStateOf(true) }
    var showToc by remember { mutableStateOf(false) }
    val bgColor = Color(theme.bgHex)
    val textColor = Color(theme.textHex)
    val secondaryColor = Color(theme.secondaryHex)

    val chapters = remember(book.title, book.author, book.summary) {
        listOf(
            "第一章 序幕与初遇" to (
                "《${book.title}》—— 著者：${book.author}\n\n" +
                "${book.summary}\n\n" +
                "夜色渐深，窗外的风掠过檐角，案头的灯火微微晃动。翻开书页的那一刻，喧嚣的城市仿佛退到了很远的地方，只剩下文字在纸面上缓缓铺展。\n\n" +
                "这是一个关于选择、时间与命运交汇的故事。每一段看似寻常的开端背后，往往埋藏着足以改写一切的伏笔。当第一缕微光刺破沉寂，主人公站在命运的十字路口，做出了那个改变一生的决定。"
            ),
            "第二章 暗流涌动" to (
                "第二章 暗流涌动\n\n" +
                "事情的走向远比所有人预料的更加复杂。线索在迷雾中若隐若现，每一次追寻都伴随着新的谜题。\n\n" +
                "“如果真相并不像表面看起来那样呢？”低沉的声音在空旷的长廊里回响。没有人立刻回答，因为每个人都清楚，一旦跨过这道界限，就再也没有回头的余地。\n\n" +
                "（提示：当前榜单接口仅返回书目元数据，后续接入章节书源后可在此处拉取全本正文。）"
            ),
            "第三章 破晓之时" to (
                "第三章 破晓之时\n\n" +
                "长夜终有尽头。当所有分散的碎片终于拼合在一起，隐藏在时间深处的答案浮出水面。\n\n" +
                "风停了，天边泛起淡淡的鱼肚白。新的旅程才刚刚开始。"
            )
        )
    }

    val currentChapter = chapters[chapterIndex.coerceIn(0, chapters.lastIndex)]
    val scrollState = rememberScrollState()

    LaunchedEffect(chapterIndex) {
        scrollState.scrollTo(0)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showToc) showToc = false else showHud = !showHud
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 56.dp)
        ) {
            Text(
                text = currentChapter.first,
                fontSize = (fontSize + 4f).sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = currentChapter.second,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * lineHeightMultiplier).sp,
                color = textColor,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(36.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { onChangeChapter(-1) },
                    enabled = chapterIndex > 0
                ) {
                    Text("上一章", color = if (chapterIndex > 0) textColor else secondaryColor)
                }
                Button(
                    onClick = { onChangeChapter(1) },
                    enabled = chapterIndex < chapters.lastIndex,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
                ) {
                    Text(if (chapterIndex < chapters.lastIndex) "下一章" else "已读完试读章节")
                }
            }
        }

        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(color = bgColor.copy(alpha = 0.96f), shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "退出阅读", tint = textColor)
                    }
                    Text(
                        text = book.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${chapterIndex + 1}/${chapters.size} 章",
                        fontSize = 12.sp,
                        color = secondaryColor,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            }
        }

        if (showToc) {
            Surface(
                color = bgColor.copy(alpha = 0.99f),
                shadowElevation = 12.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("章节目录", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
                        TextButton(onClick = { showToc = false }) {
                            Text("关闭", color = AccentAmber)
                        }
                    }
                    chapters.forEachIndexed { idx, pair ->
                        val active = idx == chapterIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AccentAmberSoft else Color.Transparent)
                                .clickable {
                                    onSelectChapter(idx)
                                    showToc = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = pair.first,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) AccentAmber else textColor
                            )
                            if (active) {
                                Text("阅读中", fontSize = 12.sp, color = AccentAmber)
                            }
                        }
                    }
                }
            }
        } else {
            AnimatedVisibility(
                visible = showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(color = bgColor.copy(alpha = 0.97f), shadowElevation = 8.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { showToc = true }) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = "目录", tint = AccentAmber)
                                }
                                Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = secondaryColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("字号 ${fontSize.toInt()}", fontSize = 13.sp, color = secondaryColor)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onFontSizeDelta(-1f) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text("A-", color = textColor, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onFontSizeDelta(1f) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text("A+", color = textColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReaderTheme.entries.forEach { itemTheme ->
                                val isSelected = itemTheme == theme
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(itemTheme.bgHex))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) AccentAmber else Color(0x44888888),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectTheme(itemTheme) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = itemTheme.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = Color(itemTheme.textHex)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
