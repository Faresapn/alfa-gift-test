package com.andro.androiddeveloperatalfagift.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.andro.androiddeveloperatalfagift.R
import com.andro.androiddeveloperatalfagift.domain.model.MovieDetail
import com.andro.androiddeveloperatalfagift.domain.model.Review
import com.andro.androiddeveloperatalfagift.ui.components.ActionButton
import com.andro.androiddeveloperatalfagift.ui.components.ErrorState
import com.andro.androiddeveloperatalfagift.ui.components.Formatters
import com.andro.androiddeveloperatalfagift.ui.components.Notice
import com.andro.androiddeveloperatalfagift.ui.components.PosterImage
import com.andro.androiddeveloperatalfagift.ui.components.SectionTitle
import com.andro.androiddeveloperatalfagift.ui.components.SkeletonLine
import com.andro.androiddeveloperatalfagift.ui.components.SprocketLoader
import com.andro.androiddeveloperatalfagift.ui.components.TextAction
import com.andro.androiddeveloperatalfagift.ui.components.TmdbImages
import com.andro.androiddeveloperatalfagift.ui.components.TouchTarget
import com.andro.androiddeveloperatalfagift.ui.components.sharedPoster
import com.andro.androiddeveloperatalfagift.ui.components.shimmer
import com.andro.androiddeveloperatalfagift.ui.theme.Palette
import java.util.Locale

private val BackdropHeight = 300.dp
private val PosterTop = 184.dp

/** Text column cap so lines stay readable on tablets; the backdrop still runs full width. */
private val ContentMaxWidth = 720.dp

@Composable
fun DetailRoute(onBack: () -> Unit, viewModel: DetailViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DetailScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onLoadMoreReviews = viewModel::loadMoreReviews,
    )
}

@Composable
fun DetailScreen(
    state: DetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMoreReviews: () -> Unit,
) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val collapseAt = with(density) { (BackdropHeight - 96.dp).toPx() }
    val barSolid by remember { derivedStateOf { scroll.value > collapseAt } }

    Box(
        Modifier
            .fillMaxSize()
            .background(Palette.Ink),
    ) {
        if (state.detail == null && state.error != null) {
            ErrorState(state.error, onRetry = onRetry, modifier = Modifier.padding(top = 56.dp))
        } else {
            Column(Modifier.verticalScroll(scroll)) {
                Box {
                    Backdrop(
                        path = state.detail?.backdropPath,
                        fallbackPosterPath = state.posterPath ?: state.detail?.posterPath,
                        scrollOffset = { scroll.value },
                    )
                    CenteredColumn(Modifier.padding(top = PosterTop)) { Header(state) }
                }
                CenteredColumn {
                    Crossfade(targetState = state.detail, label = "detailBody") { detail ->
                        if (detail == null) DetailSkeleton() else DetailBody(detail, state, onRetry, onLoadMoreReviews)
                    }
                }
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }

        TopBar(
            title = state.title,
            solid = barSolid,
            refreshing = state.isLoading && state.detail != null,
            onBack = onBack,
        )
    }
}

@Composable
private fun CenteredColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = ContentMaxWidth)) { content() }
    }
}

@Composable
private fun TopBar(title: String, solid: Boolean, refreshing: Boolean, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (solid) Palette.Ink.copy(alpha = 0.96f) else Color.Transparent)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(TouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack)
                    .testTag("back"),
                contentAlignment = Alignment.Center,
            ) {
                // A dark disc behind the arrow keeps it visible on bright backdrops.
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Palette.Ink.copy(alpha = if (solid) 0f else 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Palette.Paper,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            AnimatedVisibility(visible = solid, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Palette.Paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (refreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
                color = Palette.Tungsten,
                trackColor = Color.Transparent,
            )
        } else if (solid) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Palette.Hairline),
            )
        }
    }
}

@Composable
private fun Backdrop(path: String?, fallbackPosterPath: String?, scrollOffset: () -> Int) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(BackdropHeight)
            .graphicsLayer {
                // The image drifts at half the scroll speed, so the header separates from it.
                translationY = scrollOffset() * 0.5f
            }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Palette.Ink.copy(alpha = 0.55f),
                        0.35f to Color.Transparent,
                        1f to Palette.Ink,
                    ),
                )
            },
    ) {
        when {
            path != null -> AsyncImage(
                model = TmdbImages.backdrop(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // No backdrop on TMDB: a dimmed, blurred poster keeps the header from looking empty.
            fallbackPosterPath != null -> AsyncImage(
                model = TmdbImages.poster(fallbackPosterPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(28.dp)
                    .graphicsLayer { alpha = 0.45f },
            )
            else -> Box(Modifier.fillMaxSize().background(Palette.InkRaised))
        }
    }
}

@Composable
private fun Header(state: DetailUiState) {
    val detail = state.detail
    Row(
        Modifier.padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PosterImage(
            path = state.posterPath ?: detail?.posterPath,
            title = state.title,
            modifier = Modifier
                .sharedPoster(state.sharedKey)
                .width(112.dp)
                .height(168.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(1.dp, Palette.Paper.copy(alpha = 0.18f), RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            val meta = listOfNotNull(
                detail?.year,
                Formatters.runtime(detail?.runtimeMinutes),
                detail?.originalLanguage?.uppercase(Locale.ENGLISH),
            ).joinToString("  ·  ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.labelMedium, color = Palette.PaperMuted)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                state.title,
                style = MaterialTheme.typography.headlineLarge,
                color = Palette.Paper,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("detail_title"),
            )
        }
    }
}

@Composable
private fun DetailBody(
    detail: MovieDetail,
    state: DetailUiState,
    onRetry: () -> Unit,
    onLoadMoreReviews: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
        if (state.staleError != null) {
            Notice(
                message = stringResource(R.string.stale_detail),
                actionLabel = stringResource(R.string.retry),
                onAction = onRetry,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }

        StatsLedger(detail)

        if (detail.genres.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(detail.genres.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = Palette.PaperMuted)
        }

        detail.tagline?.let {
            Spacer(Modifier.height(24.dp))
            Text(
                it,
                style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic),
                color = Palette.Paper,
                modifier = Modifier.testTag("tagline"),
            )
        }

        Section(stringResource(R.string.section_synopsis)) {
            Text(
                detail.overview ?: stringResource(R.string.no_synopsis),
                style = MaterialTheme.typography.bodyLarge,
                color = if (detail.overview != null) Palette.Paper.copy(alpha = 0.88f) else Palette.PaperFaint,
            )
            Formatters.releaseDate(detail.releaseDate)?.let { date ->
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.released_on, date), style = MaterialTheme.typography.labelMedium, color = Palette.PaperFaint)
            }
        }

        Section(stringResource(R.string.section_trailer)) {
            TrailerCard(trailer = detail.trailer, isOnline = state.isOnline)
        }

        Section(stringResource(R.string.section_reviews), count = state.reviewTotal.takeIf { it > 0 }) {
            ReviewsSection(state, onLoadMoreReviews)
        }
    }
}

@Composable
private fun Section(title: String, count: Int? = null, content: @Composable () -> Unit) {
    Spacer(Modifier.height(36.dp))
    SectionTitle(title, count = count)
    Spacer(Modifier.height(12.dp))
    content()
}

@Composable
private fun StatsLedger(detail: MovieDetail) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(1.dp, Palette.Hairline, RoundedCornerShape(2.dp)),
    ) {
        val rating = Formatters.rating(detail.voteAverage)
        LedgerCell(
            value = rating ?: stringResource(R.string.not_rated),
            suffix = rating?.let { "/10" },
            label = stringResource(R.string.stat_score),
            accent = rating != null,
            modifier = Modifier.weight(1f),
        )
        LedgerDivider()
        LedgerCell(
            value = Formatters.count(detail.voteCount),
            label = stringResource(R.string.stat_votes),
            modifier = Modifier.weight(1f),
        )
        LedgerDivider()
        LedgerCell(
            value = detail.status ?: stringResource(R.string.stat_unknown),
            label = stringResource(R.string.stat_status),
            // A word ("Post Production"), not a figure: smaller cut, allowed to wrap.
            valueStyle = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            modifier = Modifier.weight(1.1f),
        )
    }
}

@Composable
private fun LedgerDivider() {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Palette.Hairline),
    )
}

@Composable
private fun LedgerCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    accent: Boolean = false,
    valueStyle: TextStyle = MaterialTheme.typography.headlineMedium,
    maxLines: Int = 1,
) {
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.Bottom) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                style = valueStyle,
                color = if (accent) Palette.Tungsten else Palette.Paper,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (suffix != null) {
                Text(
                    suffix,
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.PaperFaint,
                    modifier = Modifier.padding(start = 2.dp, bottom = 5.dp),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Palette.PaperFaint)
    }
}

@Composable
private fun ReviewsSection(state: DetailUiState, onLoadMoreReviews: () -> Unit) {
    if (state.reviews.isEmpty()) {
        Text(
            stringResource(R.string.no_reviews),
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.PaperFaint,
            modifier = Modifier.testTag("no_reviews"),
        )
        return
    }

    Column(Modifier.animateContentSize()) {
        state.reviews.forEachIndexed { index, review ->
            ReviewItem(review, showDivider = index > 0)
        }

        when {
            state.reviewsLoading -> Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) { SprocketLoader() }

            state.reviewsError != null -> Notice(
                message = stringResource(R.string.reviews_error),
                actionLabel = stringResource(R.string.retry),
                onAction = onLoadMoreReviews,
                modifier = Modifier.padding(top = 8.dp),
            )

            state.canLoadMoreReviews -> ActionButton(
                text = pluralStringResource(R.plurals.more_reviews, state.remainingReviews, state.remainingReviews),
                onClick = onLoadMoreReviews,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("more_reviews"),
            )
        }
    }
}

@Composable
private fun ReviewItem(review: Review, showDivider: Boolean) {
    var expanded by rememberSaveable(review.id) { mutableStateOf(false) }
    var overflows by rememberSaveable(review.id) { mutableStateOf(false) }

    Column(Modifier.testTag("review_${review.id}")) {
        if (showDivider) Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Hairline))
        Column(Modifier.padding(top = 18.dp, bottom = if (overflows || expanded) 4.dp else 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(review)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(review.author, style = MaterialTheme.typography.titleMedium, color = Palette.Paper, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Formatters.reviewDate(review.createdAt)?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = Palette.PaperFaint)
                    }
                }
                review.rating?.let(Formatters::rating)?.let { rating ->
                    Text("★ $rating", style = MaterialTheme.typography.labelMedium, color = Palette.Tungsten)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                review.content,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Paper.copy(alpha = 0.85f),
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
                modifier = Modifier.animateContentSize(),
            )
            if (overflows || expanded) {
                TextAction(
                    stringResource(if (expanded) R.string.read_less else R.string.read_more),
                    onClick = { expanded = !expanded },
                )
            }
        }
    }
}

@Composable
private fun Avatar(review: Review) {
    val url = TmdbImages.avatar(review.avatarPath)
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Palette.InkHigh),
        contentAlignment = Alignment.Center,
    ) {
        // The author's initial shows until (or instead of) their TMDB avatar.
        Text(
            review.author.firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleMedium,
            color = Palette.PaperMuted,
        )
        if (url != null) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp)
            .testTag("detail_skeleton"),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shimmer(RoundedCornerShape(2.dp)),
        )
        Spacer(Modifier.height(36.dp))
        SkeletonLine(0.3f, height = 16)
        Spacer(Modifier.height(16.dp))
        repeat(4) {
            SkeletonLine(if (it == 3) 0.6f else 1f, height = 12)
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(30.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .shimmer(RoundedCornerShape(3.dp)),
        )
    }
}
