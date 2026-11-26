package com.andro.androiddeveloperatalfagift.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.andro.androiddeveloperatalfagift.ui.theme.Palette

/** Minimum touch target on Android. */
val TouchTarget = 48.dp

/** True when the user switched system animations off (Developer options or Accessibility). */
@Composable
fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Placeholder block with a slow light sweep; static when reduced motion is on. */
fun Modifier.shimmer(shape: Shape = RectangleShape): Modifier = composed {
    if (rememberReducedMotion()) return@composed clip(shape).background(Palette.InkRaised)
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmerProgress",
    )
    clip(shape).drawBehind {
        drawRect(Palette.InkRaised)
        val start = -size.width + progress * size.width * 2
        drawRect(
            Brush.linearGradient(
                colors = listOf(Color.Transparent, Palette.InkHigh, Color.Transparent),
                start = Offset(start, 0f),
                end = Offset(start + size.width, size.height),
            ),
        )
    }
}

/** Row of small film-perforation blocks lit in turn. Used for "loading more" spots, not full screens. */
@Composable
fun SprocketLoader(modifier: Modifier = Modifier, holes: Int = 5) {
    val reduced = rememberReducedMotion()
    val step = if (reduced) {
        -1f
    } else {
        rememberInfiniteTransition(label = "sprocket").animateFloat(
            initialValue = 0f,
            targetValue = holes.toFloat(),
            animationSpec = infiniteRepeatable(tween(110 * holes, easing = LinearEasing)),
            label = "sprocketStep",
        ).value
    }
    Row(modifier.testTag("loader"), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(holes) { index ->
            val lit = step.toInt() == index && !reduced
            Box(
                Modifier
                    .size(width = 9.dp, height = 6.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (lit) Palette.Tungsten else Palette.Hairline),
            )
        }
    }
}

/** Section title in the serif, with an optional count beside it. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, count: Int? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Palette.Paper)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = Palette.PaperFaint,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}

/**
 * Primary: filled with the accent, one per screen at most.
 * Secondary: hairline outline.
 */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier
            .heightIn(min = TouchTarget)
            .clip(shape)
            .then(
                if (primary) Modifier.background(Palette.Tungsten)
                else Modifier.border(1.dp, Palette.Hairline, shape),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (primary) Palette.Ink else Palette.Paper)
    }
}

/** Text-only button with a full 48 dp touch target. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Palette.Paper) {
    Box(
        modifier
            .heightIn(min = TouchTarget)
            .clip(RoundedCornerShape(2.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Inline notice for "showing saved data" and similar non-blocking problems. */
@Composable
fun Notice(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(Palette.InkRaised)
            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = Palette.PaperMuted,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.width(8.dp))
            TextAction(actionLabel, onAction, Modifier.padding(horizontal = 6.dp))
        }
    }
}

@Composable
fun SkeletonLine(widthFraction: Float, height: Int = 12, modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth(widthFraction)
                .height(height.dp)
                .shimmer(RoundedCornerShape(2.dp)),
        )
    }
}
