package com.wayline.arrowescape.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import kotlin.random.Random

/** Original geometric WAYLINE emblem mark. */
@Composable
fun WaylineLogoMark(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val palette = LocalWaylinePalette.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = palette.textPrimary,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
        )
        // Secondary teal bend
        val p1 = Path().apply {
            moveTo(w * 0.26f, h * 0.68f)
            lineTo(w * 0.26f, h * 0.42f)
            quadraticTo(w * 0.26f, h * 0.34f, w * 0.35f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.34f)
        }
        drawPath(p1, palette.accentSecondary, style = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Primary escaping coral arrow
        val p2 = Path().apply {
            moveTo(w * 0.34f, h * 0.64f)
            lineTo(w * 0.54f, h * 0.64f)
            quadraticTo(w * 0.64f, h * 0.64f, w * 0.64f, h * 0.54f)
            lineTo(w * 0.64f, h * 0.32f)
        }
        drawPath(p2, palette.accent, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        val head = Path().apply {
            moveTo(w * 0.50f, h * 0.44f)
            lineTo(w * 0.64f, h * 0.27f)
            lineTo(w * 0.78f, h * 0.44f)
        }
        drawPath(head, palette.accent, style = Stroke(w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        drawCircle(palette.background, radius = w * 0.055f, center = Offset(w * 0.34f, h * 0.64f))
    }
}

@Composable
fun HeartsBar(
    lives: Int,
    maxLives: Int,
    infinite: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalWaylinePalette.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (infinite) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentSecondary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.AllInclusive,
                        contentDescription = "Infinite lives",
                        tint = palette.accentSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Relax", style = MaterialTheme.typography.labelSmall, color = palette.accentSecondary, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            for (i in 1..maxLives) {
                val filled = i <= lives
                Icon(
                    imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (filled) Color(0xFFFF3B5C) else palette.textSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CoinPill(coins: Int, onClick: (() -> Unit)? = null) {
    val palette = LocalWaylinePalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.gridDot.copy(alpha = 0.45f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.MonetizationOn,
            contentDescription = "Coins",
            tint = Color(0xFFF59E0B),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            "$coins",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun WaylineCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalWaylinePalette.current
    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = if (palette.isDark) 0.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .border(1.dp, palette.gridDot.copy(alpha = if (palette.isDark) 0.35f else 0.5f), RoundedCornerShape(22.dp))
        ) {
            content()
        }
    }
}

/** Mini crisp vector preview of the completed puzzle silhouette (seen on Level Complete card!). */
@Composable
fun BoardSilhouettePreview(board: PuzzleBoard, modifier: Modifier = Modifier) {
    val palette = LocalWaylinePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = palette.boardBg,
        shadowElevation = if (palette.isDark) 0.dp else 4.dp
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
        ) {
            val cw = size.width / board.width.toFloat()
            val ch = size.height / board.height.toFloat()
            val cell = minOf(cw, ch)
            val ox = (size.width - board.width * cell) / 2f
            val oy = (size.height - board.height * cell) / 2f
            val stroke = (cell * 0.22f).coerceIn(2.5f, 9f)
            for (arrow in board.arrows) {
                if (arrow.cells.size < 2) continue
                val col = palette.arrowColors[arrow.colorIndex % palette.arrowColors.size]
                val p = Path()
                arrow.cells.forEachIndexed { idx, c ->
                    val px = ox + (c.x + 0.5f) * cell
                    val py = oy + (c.y + 0.5f) * cell
                    if (idx == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                drawPath(p, col, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val last = arrow.cells.last()
                drawCircle(col, radius = stroke * 0.65f, center = Offset(ox + (last.x + 0.5f) * cell, oy + (last.y + 0.5f) * cell))
            }
        }
    }
}

/** Lightweight confetti burst for Level Complete screen (disabled when Reduced Motion is on). */
@Composable
fun ConfettiOverlay(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val pieces = remember {
        val colors = listOf(
            Color(0xFFFF6B57), Color(0xFF2DD4BF), Color(0xFFFBBF24),
            Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF4ADE80)
        )
        List(36) { idx ->
            ConfettiPiece(
                xFrac = Random.nextFloat(),
                speed = 0.55f + Random.nextFloat() * 0.7f,
                delay = Random.nextFloat(),
                width = 8f + Random.nextFloat() * 10f,
                height = 14f + Random.nextFloat() * 14f,
                rotSpeed = (Random.nextFloat() - 0.5f) * 320f,
                color = colors[idx % colors.size]
            )
        }
    }
    val inf = rememberInfiniteTransition(label = "confetti")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "confettiT"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        for (p in pieces) {
            val prog = ((t * p.speed + p.delay) % 1f)
            val y = -40f + prog * (size.height + 80f)
            val x = p.xFrac * size.width + kotlin.math.sin(prog * 10f + p.delay * 6f) * 26f
            val alpha = (1f - (prog - 0.75f).coerceAtLeast(0f) * 4f).coerceIn(0f, 0.9f)
            rotate(degrees = prog * p.rotSpeed, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x - p.width / 2f, y - p.height / 2f),
                    size = Size(p.width, p.height),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val speed: Float,
    val delay: Float,
    val width: Float,
    val height: Float,
    val rotSpeed: Float,
    val color: Color
)

@Composable
fun FloatingActionCircle(
    onClick: () -> Unit,
    badgeText: String? = null,
    active: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = LocalWaylinePalette.current
    Box(contentAlignment = Alignment.TopEnd) {
        Surface(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = if (active) palette.accent else palette.surface,
            shadowElevation = if (palette.isDark) 0.dp else 4.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, if (active) palette.accent else palette.gridDot.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .height(22.dp)
                    .background(palette.accent, CircleShape)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
