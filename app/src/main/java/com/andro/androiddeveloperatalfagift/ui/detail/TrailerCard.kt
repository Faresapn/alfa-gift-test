package com.andro.androiddeveloperatalfagift.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.andro.androiddeveloperatalfagift.R
import com.andro.androiddeveloperatalfagift.domain.model.Trailer
import com.andro.androiddeveloperatalfagift.ui.components.TextAction
import com.andro.androiddeveloperatalfagift.ui.components.TmdbImages
import com.andro.androiddeveloperatalfagift.ui.theme.Palette
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

private val CardShape = RoundedCornerShape(3.dp)

/**
 * Shows a cheap thumbnail first; the WebView-based player is only created once the user taps play.
 * "Open in YouTube" is always offered as a fallback for videos that refuse embedding.
 */
@Composable
fun TrailerCard(trailer: Trailer?, isOnline: Boolean) {
    if (trailer == null) {
        Box(
            Modifier
                .fillMaxWidth()
                .border(1.dp, Palette.Hairline, CardShape)
                .padding(20.dp)
                .testTag("no_trailer"),
        ) {
            Text(stringResource(R.string.no_trailer), style = MaterialTheme.typography.bodyMedium, color = Palette.PaperFaint)
        }
        return
    }

    var playing by rememberSaveable(trailer.key) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(CardShape)
                .border(1.dp, Palette.Hairline, CardShape)
                .background(Palette.InkRaised)
                .testTag("trailer"),
        ) {
            if (playing && isOnline) {
                YouTubePlayer(videoKey = trailer.key, modifier = Modifier.fillMaxSize())
            } else {
                AsyncImage(
                    model = TmdbImages.youtubeThumb(trailer.key),
                    contentDescription = trailer.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Palette.Ink.copy(alpha = 0.85f))))
                        .clickable(enabled = isOnline, role = Role.Button) { playing = true },
                )
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) Palette.Tungsten else Palette.InkHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.play_trailer),
                        tint = if (isOnline) Palette.Ink else Palette.PaperFaint,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        trailer.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Palette.Paper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isOnline) {
                        Text(stringResource(R.string.trailer_offline), style = MaterialTheme.typography.bodySmall, color = Palette.PaperMuted)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        // Fallback for videos whose owners block embedded playback.
        TextAction(
            stringResource(R.string.watch_on_youtube),
            onClick = { uriHandler.openUri("https://www.youtube.com/watch?v=${trailer.key}") },
            color = Palette.PaperMuted,
        )
    }
}

@Composable
private fun YouTubePlayer(videoKey: String, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    AndroidView(
        modifier = modifier,
        factory = { context ->
            YouTubePlayerView(context).apply {
                lifecycle.addObserver(this)
                addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        youTubePlayer.loadVideo(videoKey, 0f)
                    }
                })
            }
        },
        onRelease = { view ->
            lifecycle.removeObserver(view)
            view.release()
        },
    )
}
