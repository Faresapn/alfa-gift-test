package com.andro.androiddeveloperatalfagift.ui.home

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.andro.androiddeveloperatalfagift.R
import com.andro.androiddeveloperatalfagift.core.common.toAppError
import com.andro.androiddeveloperatalfagift.domain.model.Movie
import com.andro.androiddeveloperatalfagift.domain.model.MovieCategory
import com.andro.androiddeveloperatalfagift.ui.components.ActionButton
import com.andro.androiddeveloperatalfagift.ui.components.ErrorState
import com.andro.androiddeveloperatalfagift.ui.components.Formatters
import com.andro.androiddeveloperatalfagift.ui.components.Notice
import com.andro.androiddeveloperatalfagift.ui.components.PosterImage
import com.andro.androiddeveloperatalfagift.ui.components.SkeletonLine
import com.andro.androiddeveloperatalfagift.ui.components.SprocketLoader
import com.andro.androiddeveloperatalfagift.ui.components.TouchTarget
import com.andro.androiddeveloperatalfagift.ui.components.describe
import com.andro.androiddeveloperatalfagift.ui.components.sharedPoster
import com.andro.androiddeveloperatalfagift.ui.components.shimmer
import com.andro.androiddeveloperatalfagift.ui.theme.Palette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

fun sharedPosterKey(category: MovieCategory, movieId: Long) = "poster-${category.path}-$movieId"

@StringRes
private fun MovieCategory.label(): Int = when (this) {
    MovieCategory.POPULAR -> R.string.category_popular
    MovieCategory.NOW_PLAYING -> R.string.category_now_playing
    MovieCategory.TOP_RATED -> R.string.category_top_rated
    MovieCategory.UPCOMING -> R.string.category_upcoming
}

@Composable
fun HomeRoute(onMovieClick: (Movie, MovieCategory) -> Unit, viewModel: HomeViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    HomeScreen(
        categories = viewModel.categories,
        isOnline = isOnline,
        moviesFor = viewModel::movies,
        onMovieClick = onMovieClick,
    )
}

@Composable
fun HomeScreen(
    categories: List<MovieCategory>,
    isOnline: Boolean,
    moviesFor: (MovieCategory) -> Flow<PagingData<Movie>>,
    onMovieClick: (Movie, MovieCategory) -> Unit,
) {
    val pagerState = rememberPagerState { categories.size }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Ink),
    ) {
        Header(isOnline, Modifier.statusBarsPadding())
        CategoryTabs(
            categories = categories,
            selected = pagerState.currentPage,
            onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
        )
        HorizontalPager(
            state = pagerState,
            key = { categories[it].path },
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val category = categories[page]
            val flow = remember(category) { moviesFor(category) }
            MovieGrid(
                items = flow.collectAsLazyPagingItems(),
                category = category,
                isOnline = isOnline,
                onMovieClick = { onMovieClick(it, category) },
            )
        }
    }
}

@Composable
private fun Header(isOnline: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Text(
            stringResource(R.string.home_title),
            style = MaterialTheme.typography.displayLarge,
            color = Palette.Paper,
        )
        AnimatedVisibility(
            visible = !isOnline,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Text(
                stringResource(R.string.offline_line),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.PaperMuted,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .testTag("offline_line"),
            )
        }
    }
}

@Composable
private fun CategoryTabs(categories: List<MovieCategory>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            categories.forEachIndexed { index, category ->
                val isSelected = index == selected
                val textColor by animateColorAsState(if (isSelected) Palette.Paper else Palette.PaperFaint, label = "tabText")
                val lineColor by animateColorAsState(if (isSelected) Palette.Tungsten else Palette.Ink, label = "tabLine")
                Column(
                    Modifier
                        .heightIn(min = TouchTarget)
                        .clip(RoundedCornerShape(2.dp))
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .semantics { this.selected = isSelected }
                        .padding(horizontal = 8.dp)
                        .testTag("tab_${category.path}"),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        stringResource(category.label()),
                        style = MaterialTheme.typography.titleSmall,
                        color = textColor,
                        modifier = Modifier.padding(top = 14.dp, bottom = 12.dp),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(lineColor),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Palette.Hairline)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieGrid(
    items: LazyPagingItems<Movie>,
    category: MovieCategory,
    isOnline: Boolean,
    onMovieClick: (Movie) -> Unit,
) {
    val loadState = items.loadState
    val refresh = loadState.mediator?.refresh ?: loadState.refresh
    val isEmpty = items.itemCount == 0

    // Coming back online retries whatever failed while offline.
    LaunchedEffect(isOnline) {
        if (isOnline && (refresh is LoadState.Error || loadState.append is LoadState.Error)) items.retry()
    }

    PullToRefreshBox(
        // Spinner only for a network refresh over existing rows; the empty case shows skeletons instead.
        isRefreshing = loadState.mediator?.refresh is LoadState.Loading && !isEmpty,
        onRefresh = items::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            isEmpty && refresh is LoadState.Error ->
                ErrorState(refresh.error.toAppError(), onRetry = items::retry)

            isEmpty && refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached ->
                EmptyList()

            isEmpty -> SkeletonGrid()

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = 32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                ),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("movie_grid_${category.path}"),
            ) {
                if (refresh is LoadState.Error) {
                    fullWidth("stale") {
                        Notice(
                            message = stringResource(R.string.stale_list),
                            actionLabel = stringResource(R.string.retry),
                            onAction = items::retry,
                        )
                    }
                }
                items(
                    count = items.itemCount,
                    key = items.itemKey { it.id },
                    contentType = items.itemContentType { "movie" },
                ) { index ->
                    val movie = items[index]
                    if (movie != null) {
                        MovieCard(
                            movie = movie,
                            sharedKey = sharedPosterKey(category, movie.id),
                            onClick = { onMovieClick(movie) },
                            modifier = Modifier.animateItem(),
                        )
                    } else {
                        MovieCardSkeleton()
                    }
                }
                fullWidth("footer") {
                    when (val append = loadState.append) {
                        is LoadState.Loading -> LoadingFooter()
                        is LoadState.Error -> AppendErrorFooter(append.error, onRetry = items::retry)
                        is LoadState.NotLoading -> if (append.endOfPaginationReached) EndFooter(items.itemCount)
                    }
                }
            }
        }
    }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

@Composable
fun MovieCard(
    movie: Movie,
    sharedKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Press feedback for touch: the poster dips slightly under the finger.
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "cardScale")

    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .testTag("movie_${movie.id}"),
    ) {
        PosterImage(
            path = movie.posterPath,
            title = movie.title,
            modifier = Modifier
                .sharedPoster(sharedKey)
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(3.dp))
                .border(1.dp, Palette.Hairline, RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            movie.title,
            style = MaterialTheme.typography.titleLarge,
            color = Palette.Paper,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                movie.year ?: stringResource(R.string.release_tba),
                style = MaterialTheme.typography.labelMedium,
                color = Palette.PaperMuted,
            )
            val rating = Formatters.rating(movie.voteAverage)
            if (rating != null) {
                Spacer(Modifier.width(10.dp))
                Text("★ $rating", style = MaterialTheme.typography.labelMedium, color = Palette.Tungsten)
            }
        }
    }
}

@Composable
private fun MovieCardSkeleton() {
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .shimmer(RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.height(12.dp))
        SkeletonLine(0.85f, height = 14)
        Spacer(Modifier.height(8.dp))
        SkeletonLine(0.4f, height = 10)
    }
}

@Composable
private fun SkeletonGrid() {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        userScrollEnabled = false,
        modifier = Modifier
            .fillMaxSize()
            .testTag("skeleton_grid"),
    ) {
        items(6) { MovieCardSkeleton() }
    }
}

@Composable
private fun LoadingFooter() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SprocketLoader()
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.loading_more), style = MaterialTheme.typography.bodySmall, color = Palette.PaperFaint)
    }
}

@Composable
private fun AppendErrorFooter(error: Throwable, onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, Palette.Hairline, RoundedCornerShape(2.dp))
            .padding(16.dp)
            .testTag("append_error"),
    ) {
        Text(stringResource(R.string.append_error), style = MaterialTheme.typography.titleSmall, color = Palette.Paper)
        Spacer(Modifier.height(4.dp))
        Text(error.toAppError().describe().title, style = MaterialTheme.typography.bodySmall, color = Palette.PaperMuted)
        Spacer(Modifier.height(12.dp))
        ActionButton(stringResource(R.string.retry), onClick = onRetry)
    }
}

@Composable
private fun EndFooter(count: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = Palette.Hairline)
        Text(
            pluralStringResource(R.plurals.end_of_list, count, count),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.PaperFaint,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(Modifier.weight(1f), color = Palette.Hairline)
    }
}

@Composable
private fun EmptyList() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.headlineLarge, color = Palette.Paper)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.empty_body), style = MaterialTheme.typography.bodyMedium, color = Palette.PaperMuted)
    }
}
