package com.andro.androiddeveloperatalfagift.ui.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.andro.androiddeveloperatalfagift.BuildConfig
import com.andro.androiddeveloperatalfagift.ui.theme.Palette

object TmdbImages {
    fun poster(path: String?, size: String = "w342"): String? = path?.let { BuildConfig.TMDB_IMAGE_URL + size + it }
    fun backdrop(path: String?): String? = path?.let { BuildConfig.TMDB_IMAGE_URL + "w780" + it }

    /** Old TMDB avatars are stored as "/https://gravatar…"; newer ones are regular paths. */
    fun avatar(path: String?): String? = when {
        path == null -> null
        path.startsWith("/http") -> path.removePrefix("/")
        else -> BuildConfig.TMDB_IMAGE_URL + "w185" + path
    }

    fun youtubeThumb(key: String) = "https://img.youtube.com/vi/$key/hqdefault.jpg"
}

/** Poster with a typeset fallback card when TMDB has no artwork or the image can't load. */
@Composable
fun PosterImage(path: String?, title: String, modifier: Modifier = Modifier) {
    val url = TmdbImages.poster(path)
    if (url == null) {
        PosterFallback(title, modifier)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = { Box(Modifier.fillMaxSize().shimmer()) },
        error = { PosterFallback(title, Modifier.fillMaxSize()) },
    )
}

@Composable
private fun PosterFallback(title: String, modifier: Modifier) {
    Box(modifier.background(Palette.InkHigh).padding(12.dp), contentAlignment = Alignment.Center) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = Palette.PaperMuted,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Shared poster between grid and detail. No-op in previews/tests where no scope exists. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedPoster(key: String): Modifier {
    val transitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedScope = LocalNavAnimatedScope.current ?: return this
    return with(transitionScope) {
        this@sharedPoster.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animatedScope,
        )
    }
}
