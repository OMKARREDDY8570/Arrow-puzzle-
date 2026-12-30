package com.wayline.arrowescape.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wayline.arrowescape.core.generator.BoardShapeMask
import com.wayline.arrowescape.core.model.Arrow
import com.wayline.arrowescape.core.model.BlockInfo
import com.wayline.arrowescape.core.model.BoardShape
import com.wayline.arrowescape.core.model.Direction
import com.wayline.arrowescape.core.model.HintLevel
import com.wayline.arrowescape.core.model.HintResult
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.ui.theme.LocalWaylinePalette
import com.wayline.arrowescape.ui.theme.WaylinePalette
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class EscapingArrowAnim(
    val arrow: Arrow,
    val startNanos: Long,
    val durationNanos: Long
)

class BlockedArrowAnim(
    val arrow: Arrow,
    val blockInfo: BlockInfo,
    val startNanos: Long,
    val durationNanos: Long
)

/** Fixed-size pooled particle to avoid GC pressure on budget Android devices. */
private class Particle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var life = 0f
    var maxLife = 1f
    var radius = 4f
    var color = Color.White
}

@Composable
fun ArrowBoardCanvas(
    board: PuzzleBoard,
    activeArrows: List<Arrow>,
    escapingAnims: List<EscapingArrowAnim>,
    blockedAnim: BlockedArrowAnim?,
    hint: HintResult?,
    showGuides: Boolean,
    safeTapPreview: Boolean,
    reducedMotion: Boolean,
    zoomResetTrigger: Int,
    onArrowTap: (Int) -> Unit,
    onArrowHover: (Int?) -> Unit,
    onAnimationTickFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWaylinePalette.current
    val density = LocalDensity.current

    var zoom by remember(board.seed) { mutableFloatStateOf(1f) }
    var pan by remember(board.seed) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(zoomResetTrigger) {
        zoom = 1f
        pan = Offset.Zero
    }

    var touchPos by remember { mutableStateOf<Offset?>(null) }
    var hoveredArrowId by remember { mutableStateOf<Int?>(null) }
    var showLoupe by remember { mutableStateOf(false) }
    var lastTapUpTime by remember { mutableLongStateOf(0L) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    var animClockNanos by remember { mutableLongStateOf(0L) }
    var particleTrigger by remember { mutableIntStateOf(0) }

    val shapeMask = remember(board.width, board.height, board.shape) {
        BoardShapeMask.createMask(board.width, board.height, board.shape)
    }

    // Object pool of 48 lightweight particles (zero per-frame heap allocation)
    val particles = remember { Array(48) { Particle() } }
    val seenEscapingIds = remember(board.seed) { mutableStateListOf<Int>() }

    // Reusable metric holder updated inside onDraw for exact hit-testing
    var canvasSize by remember { mutableStateOf(Size.Zero) }

    val currentActive by rememberUpdatedState(activeArrows)
    val currentEscaping by rememberUpdatedState(escapingAnims)
    val currentBlocked by rememberUpdatedState(blockedAnim)
    val currentHint by rememberUpdatedState(hint)
    val currentReduced by rememberUpdatedState(reducedMotion)
    val currentSafePreview by rememberUpdatedState(safeTapPreview)
    val currentOnTap by rememberUpdatedState(onArrowTap)
    val currentOnHover by rememberUpdatedState(onArrowHover)
    val currentOnTickFinished by rememberUpdatedState(onAnimationTickFinished)

    // Spawn crisp exit particles whenever a new arrow escapes
    LaunchedEffect(escapingAnims.size, reducedMotion) {
        if (reducedMotion || canvasSize == Size.Zero) return@LaunchedEffect
        val m = computeBoardMetrics(canvasSize, board, zoom, pan)
        for (anim in escapingAnims) {
            if (anim.arrow.id !in seenEscapingIds) {
                seenEscapingIds.add(anim.arrow.id)
                val hx = m.originX + (anim.arrow.head.x + 0.5f) * m.cellSize
                val hy = m.originY + (anim.arrow.head.y + 0.5f) * m.cellSize
                val col = palette.arrowColors[anim.arrow.colorIndex % palette.arrowColors.size]
                spawnBurst(particles, hx, hy, anim.arrow.exitDirection, col, m.cellSize)
                particleTrigger++
            }
        }
    }

    // On-demand Choreographer loop: runs at display refresh ONLY while animating (0% idle CPU!)
    val hasActiveParticles = particleTrigger >= 0 && particles.any { it.active }
    val needsAnimation = escapingAnims.isNotEmpty() || blockedAnim != null || hint != null || hasActiveParticles

    LaunchedEffect(needsAnimation) {
        if (!needsAnimation) {
            lastFrameNanos = 0L
            return@LaunchedEffect
        }
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (lastFrameNanos == 0L) 0.016f else ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = now
            animClockNanos = now

            var stillParticles = false
            for (p in particles) {
                if (!p.active) continue
                p.life += dt
                if (p.life >= p.maxLife) {
                    p.active = false
                } else {
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.vx *= 0.94f
                    p.vy *= 0.94f
                    stillParticles = true
                }
            }
            currentOnTickFinished(now)

            if (currentEscaping.isEmpty() && currentBlocked == null && currentHint == null && !stillParticles) {
                particleTrigger = 0
                break
            }
        }
    }

    val loupeRadiusPx = with(density) { 64.dp.toPx() }
    val loupeOffsetYPx = with(density) { 96.dp.toPx() }
    val strokeShadowOffsetPx = with(density) { 2.5.dp.toPx() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(board.seed, zoom, pan) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var isMultiTouch = false
                    var movedFar = false
                    var heldFrames = 0

                    val initialMetrics = computeBoardMetrics(
                        Size(size.width.toFloat(), size.height.toFloat()),
                        board,
                        zoom,
                        pan
                    )
                    val initialHit = hitTestArrow(startPos, currentActive, initialMetrics)
                    touchPos = startPos
                    hoveredArrowId = initialHit
                    currentOnHover(initialHit)
                    // Activate precision magnifier loupe on dense boards or when safe-tap preview drags
                    showLoupe = currentSafePreview && initialHit != null && (board.width >= 8 || zoom < 1.35f)

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            isMultiTouch = true
                            showLoupe = false
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid()
                            val newZoom = (zoom * zoomChange).coerceIn(0.75f, 3.2f)
                            val zoomFactor = newZoom / zoom
                            val newPan = (pan + panChange) + (centroid - pan) * (1f - zoomFactor) * 0.25f
                            val maxPanX = size.width * 0.65f * newZoom
                            val maxPanY = size.height * 0.65f * newZoom
                            zoom = newZoom
                            pan = Offset(newPan.x.coerceIn(-maxPanX, maxPanX), newPan.y.coerceIn(-maxPanY, maxPanY))
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else {
                            val ptr = pressed.first()
                            heldFrames++
                            val dist = (ptr.position - startPos).getDistance()
                            if (dist > 14f) {
                                movedFar = true
                            }
                            touchPos = ptr.position

                            // If user drags while safe-tap preview is active on an arrow, slide the loupe!
                            if (currentSafePreview && (initialHit != null || heldFrames > 4)) {
                                val m = computeBoardMetrics(
                                    Size(size.width.toFloat(), size.height.toFloat()),
                                    board,
                                    zoom,
                                    pan
                                )
                                val newHit = hitTestArrow(ptr.position, currentActive, m)
                                if (newHit != hoveredArrowId) {
                                    hoveredArrowId = newHit
                                    currentOnHover(newHit)
                                }
                                showLoupe = (board.width >= 8 || movedFar) && hoveredArrowId != null
                            } else if (movedFar && initialHit == null) {
                                // Dragging empty space pans the board naturally
                                val dragDelta = ptr.position - ptr.previousPosition
                                val maxPanX = size.width * 0.65f * zoom
                                val maxPanY = size.height * 0.65f * zoom
                                pan = Offset(
                                    (pan.x + dragDelta.x).coerceIn(-maxPanX, maxPanX),
                                    (pan.y + dragDelta.y).coerceIn(-maxPanY, maxPanY)
                                )
                                showLoupe = false
                            }
                            ptr.consume()
                        }
                    }

                    val finalTarget = hoveredArrowId
                    touchPos = null
                    hoveredArrowId = null
                    showLoupe = false
                    currentOnHover(null)

                    if (!isMultiTouch) {
                        if (finalTarget != null && (currentSafePreview || !movedFar)) {
                            currentOnTap(finalTarget)
                        } else if (finalTarget == null && !movedFar) {
                            // Double-tap empty space smoothly toggles zoom
                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastTapUpTime < 280L) {
                                zoom = if (zoom > 1.25f) 1f else 1.85f
                                pan = Offset.Zero
                                lastTapUpTime = 0L
                            } else {
                                lastTapUpTime = nowMs
                            }
                        }
                    }
                }
            }
    ) {
        canvasSize = size
        val nowNanos = animClockNanos

        // Subtle screen shake on blocked collision
        var shakeX = 0f
        var shakeY = 0f
        if (!reducedMotion && blockedAnim != null) {
            val t = ((nowNanos - blockedAnim.startNanos).toFloat() / blockedAnim.durationNanos.toFloat()).coerceIn(0f, 1f)
            if (t < 0.45f) {
                val decay = (1f - t / 0.45f)
                shakeX = sin(t * 78f) * 9f * decay
                shakeY = cos(t * 54f) * 4f * decay
            }
        }

        val m = computeBoardMetrics(size, board, zoom, pan + Offset(shakeX, shakeY))

        drawBoardScene(
            board = board,
            mask = shapeMask,
            activeArrows = activeArrows,
            escapingAnims = escapingAnims,
            blockedAnim = blockedAnim,
            hint = hint,
            hoveredArrowId = hoveredArrowId,
            showGuides = showGuides,
            palette = palette,
            metrics = m,
            nowNanos = nowNanos,
            reducedMotion = reducedMotion,
            shadowOffset = strokeShadowOffsetPx
        )

        // Draw pooled particles
        for (p in particles) {
            if (!p.active) continue
            val alpha = (1f - p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha * 0.9f),
                radius = p.radius * (0.5f + 0.5f * alpha),
                center = Offset(p.x, p.y)
            )
        }

        // Precision Circular Magnifier Loupe (inspired by viral dense-board usability!)
        val tp = touchPos
        if (showLoupe && tp != null && hoveredArrowId != null) {
            drawMagnifierLoupe(
                touch = tp,
                loupeRadius = loupeRadiusPx,
                offsetY = loupeOffsetYPx,
                board = board,
                mask = shapeMask,
                activeArrows = activeArrows,
                hoveredArrowId = hoveredArrowId,
                hint = hint,
                palette = palette,
                baseMetrics = m,
                nowNanos = nowNanos,
                shadowOffset = strokeShadowOffsetPx
            )
        }
    }
}

private data class BoardMetrics(
    val cellSize: Float,
    val originX: Float,
    val originY: Float,
    val boardW: Float,
    val boardH: Float
)

private fun computeBoardMetrics(size: Size, board: PuzzleBoard, zoom: Float, pan: Offset): BoardMetrics {
    val padding = minOf(size.width, size.height) * 0.08f
    val availW = (size.width - padding * 2f).coerceAtLeast(100f)
    val availH = (size.height - padding * 2f).coerceAtLeast(100f)
    val baseCell = minOf(availW / board.width.toFloat(), availH / board.height.toFloat())
    val cell = baseCell * zoom
    val bw = board.width * cell
    val bh = board.height * cell
    val ox = (size.width - bw) / 2f + pan.x
    val oy = (size.height - bh) / 2f + pan.y
    return BoardMetrics(cell, ox, oy, bw, bh)
}

private fun DrawScope.drawBoardScene(
    board: PuzzleBoard,
    mask: BooleanArray,
    activeArrows: List<Arrow>,
    escapingAnims: List<EscapingArrowAnim>,
    blockedAnim: BlockedArrowAnim?,
    hint: HintResult?,
    hoveredArrowId: Int?,
    showGuides: Boolean,
    palette: WaylinePalette,
    metrics: BoardMetrics,
    nowNanos: Long,
    reducedMotion: Boolean,
    shadowOffset: Float
) {
    val cell = metrics.cellSize
    val ox = metrics.originX
    val oy = metrics.originY

    // Subtle soft board backing plate for rectangular grids
    if (board.shape == BoardShape.RECTANGLE) {
        val pad = cell * 0.28f
        drawRoundRect(
            color = palette.boardBg,
            topLeft = Offset(ox - pad, oy - pad),
            size = Size(metrics.boardW + pad * 2f, metrics.boardH + pad * 2f),
            cornerRadius = CornerRadius(cell * 0.42f, cell * 0.42f)
        )
    }

    // Crisp dot-matrix grid alignment guide (masked neatly for shaped boards)
    val dotR = (cell * (if (showGuides) 0.08f else 0.06f)).coerceIn(2f, 6f)
    for (y in 0 until board.height) {
        for (x in 0 until board.width) {
            if (!mask[y * board.width + x]) continue
            drawCircle(
                color = if (showGuides) palette.gridDot.copy(alpha = 0.9f) else palette.gridDot,
                radius = dotR,
                center = Offset(ox + (x + 0.5f) * cell, oy + (y + 0.5f) * cell)
            )
        }
    }

    // Optional `#` sightline grid lines + forward ray guides
    if (showGuides) {
        val guideStroke = Stroke(
            width = (cell * 0.032f).coerceIn(1f, 2.5f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.14f, cell * 0.14f))
        )
        for (arrow in activeArrows) {
            val col = palette.arrowColors[arrow.colorIndex % palette.arrowColors.size].copy(alpha = 0.20f)
            val start = Offset(ox + (arrow.head.x + 0.5f) * cell, oy + (arrow.head.y + 0.5f) * cell)
            val endX = when (arrow.exitDirection) {
                Direction.RIGHT -> ox + board.width * cell + cell * 0.25f
                Direction.LEFT -> ox - cell * 0.25f
                else -> start.x
            }
            val endY = when (arrow.exitDirection) {
                Direction.DOWN -> oy + board.height * cell + cell * 0.25f
                Direction.UP -> oy - cell * 0.25f
                else -> start.y
            }
            drawLine(col, start, Offset(endX, endY), strokeWidth = guideStroke.width, pathEffect = guideStroke.pathEffect)
        }
    }

    // Draw hint ray (L2/L3) beneath arrows
    if (hint != null && hint.level != HintLevel.HIGHLIGHT_ARROW) {
        val pulse = 0.55f + 0.35f * sin((nowNanos / 1_000_000_000.0) * 6.0).toFloat()
        val primary = activeArrows.firstOrNull { it.id == hint.primaryArrowId }
        if (primary != null) {
            val sx = ox + (primary.head.x + 0.5f) * cell
            val sy = oy + (primary.head.y + 0.5f) * cell
            val ex = when (primary.exitDirection) {
                Direction.RIGHT -> ox + board.width * cell + cell * 0.45f
                Direction.LEFT -> ox - cell * 0.45f
                else -> sx
            }
            val ey = when (primary.exitDirection) {
                Direction.DOWN -> oy + board.height * cell + cell * 0.45f
                Direction.UP -> oy - cell * 0.45f
                else -> sy
            }
            drawLine(
                color = palette.success.copy(alpha = pulse * 0.65f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = cell * 0.14f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.24f, cell * 0.18f))
            )
        }
    }

    val strokeWidth = (cell * 0.20f).coerceIn(4f, 18f)
    val hintSeq = hint?.sequenceArrowIds.orEmpty()
    val pulseFactor = 0.5f + 0.5f * sin((nowNanos / 1_000_000_000.0) * 7.5).toFloat()

    // Draw active stationary arrows
    for (arrow in activeArrows) {
        val isHovered = arrow.id == hoveredArrowId
        val hintIdx = hintSeq.indexOf(arrow.id)
        val isBlockedTarget = blockedAnim?.blockInfo?.blockerArrowId == arrow.id
        val isBlockedSource = blockedAnim?.arrow?.id == arrow.id

        val recoilShift = if (isBlockedSource && blockedAnim != null && !reducedMotion) {
            val t = ((nowNanos - blockedAnim.startNanos).toFloat() / blockedAnim.durationNanos.toFloat()).coerceIn(0f, 1f)
            val bump = sin(t * kotlin.math.PI.toFloat()) * (1f - t * 0.45f)
            Offset(arrow.exitDirection.dx * bump * cell * 0.24f, arrow.exitDirection.dy * bump * cell * 0.24f)
        } else {
            Offset.Zero
        }

        val baseColor = palette.arrowColors[arrow.colorIndex % palette.arrowColors.size]
        val arrowColor = when {
            isBlockedSource || isBlockedTarget -> palette.danger
            else -> baseColor
        }

        val pts = arrow.cells.map { Offset(ox + (it.x + 0.5f) * cell + recoilShift.x, oy + (it.y + 0.5f) * cell + recoilShift.y) }

        drawStyledArrow(
            points = pts,
            exitDirection = arrow.exitDirection,
            color = arrowColor,
            strokeWidth = if (isHovered) strokeWidth * 1.18f else strokeWidth,
            cellSize = cell,
            palette = palette,
            shadowOffset = shadowOffset,
            highlighted = isHovered || hintIdx >= 0 || isBlockedTarget,
            highlightColor = when {
                isBlockedTarget -> palette.danger
                hintIdx >= 0 -> palette.success.copy(alpha = 0.45f + 0.35f * pulseFactor)
                else -> arrowColor.copy(alpha = 0.32f)
            },
            stepBadgeNumber = if (hint?.level == HintLevel.REVEAL_SEQUENCE && hintIdx >= 0) hintIdx + 1 else null
        )
    }

    // Draw blocker laser ray showing EXACT obstruction point
    if (blockedAnim != null) {
        val t = ((nowNanos - blockedAnim.startNanos).toFloat() / blockedAnim.durationNanos.toFloat()).coerceIn(0f, 1f)
        val alpha = (1f - t * t).coerceIn(0f, 1f)
        val headPx = Offset(ox + (blockedAnim.arrow.head.x + 0.5f) * cell, oy + (blockedAnim.arrow.head.y + 0.5f) * cell)
        val blockerPx = Offset(
            ox + (blockedAnim.blockInfo.blockerCell.x + 0.5f) * cell,
            oy + (blockedAnim.blockInfo.blockerCell.y + 0.5f) * cell
        )
        drawLine(
            color = palette.danger.copy(alpha = alpha * 0.78f),
            start = headPx,
            end = blockerPx,
            strokeWidth = strokeWidth * 0.5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.12f))
        )
        drawCircle(
            color = palette.danger.copy(alpha = alpha * 0.35f),
            radius = cell * (0.34f + t * 0.18f),
            center = blockerPx
        )
        drawCircle(
            color = palette.danger.copy(alpha = alpha),
            radius = cell * 0.16f,
            center = blockerPx
        )
    }

    // Draw snake-gliding escaping arrows (slides smoothly along its own bends off the board!)
    for (anim in escapingAnims) {
        val rawT = if (reducedMotion) 1f else {
            ((nowNanos - anim.startNanos).toFloat() / anim.durationNanos.toFloat()).coerceIn(0f, 1f)
        }
        // Fast accelerating glide
        val ease = rawT * rawT * (1.8f - 0.8f * rawT)
        val col = palette.arrowColors[anim.arrow.colorIndex % palette.arrowColors.size]
        val glidePts = computeSnakeGlidePoints(anim.arrow, board.width, board.height, metrics, ease)
        if (glidePts.size >= 2) {
            drawStyledArrow(
                points = glidePts,
                exitDirection = anim.arrow.exitDirection,
                color = col.copy(alpha = (1f - rawT * 0.35f).coerceIn(0f, 1f)),
                strokeWidth = strokeWidth,
                cellSize = cell,
                palette = palette,
                shadowOffset = shadowOffset,
                highlighted = true,
                highlightColor = col.copy(alpha = (1f - rawT) * 0.35f),
                stepBadgeNumber = null
            )
        }
    }
}

private fun DrawScope.drawMagnifierLoupe(
    touch: Offset,
    loupeRadius: Float,
    offsetY: Float,
    board: PuzzleBoard,
    mask: BooleanArray,
    activeArrows: List<Arrow>,
    hoveredArrowId: Int?,
    hint: HintResult?,
    palette: WaylinePalette,
    baseMetrics: BoardMetrics,
    nowNanos: Long,
    shadowOffset: Float
) {
    val cx = touch.x.coerceIn(loupeRadius + 16f, size.width - loupeRadius - 16f)
    val cy = (touch.y - offsetY).let {
        if (it - loupeRadius < 16f) touch.y + offsetY * 0.9f else it
    }
    val center = Offset(cx, cy)

    // Soft elevated rim shadow
    drawCircle(
        color = Color.Black.copy(alpha = if (palette.isDark) 0.50f else 0.16f),
        radius = loupeRadius + 6f,
        center = center + Offset(0f, 8f)
    )
    drawCircle(color = palette.boardBg, radius = loupeRadius, center = center)

    val clip = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(center.x - loupeRadius, center.y - loupeRadius, center.x + loupeRadius, center.y + loupeRadius))
    }

    val mag = 2.25f
    clipPath(clip) {
        withTransform({
            translate(center.x - touch.x * mag, center.y - touch.y * mag)
            scale(mag, mag, pivot = Offset.Zero)
        }) {
            drawBoardScene(
                board = board,
                mask = mask,
                activeArrows = activeArrows,
                escapingAnims = emptyList(),
                blockedAnim = null,
                hint = hint,
                hoveredArrowId = hoveredArrowId,
                showGuides = false,
                palette = palette,
                metrics = baseMetrics,
                nowNanos = nowNanos,
                reducedMotion = true,
                shadowOffset = shadowOffset
            )
        }
    }

    // Crisp outer lens ring
    drawCircle(
        color = palette.surface,
        radius = loupeRadius,
        center = center,
        style = Stroke(width = 8f)
    )
    drawCircle(
        color = palette.accent.copy(alpha = 0.65f),
        radius = loupeRadius + 4f,
        center = center,
        style = Stroke(width = 2.5f)
    )
    // Tiny crosshair reticle at touch focal point
    drawCircle(
        color = palette.accent.copy(alpha = 0.5f),
        radius = 6f,
        center = center,
        style = Stroke(width = 2f)
    )
}

/**
 * Draws a crisp, rounded-corner vector arrow polyline with optional neon glow and sharp triangular arrowhead.
 */
private fun DrawScope.drawStyledArrow(
    points: List<Offset>,
    exitDirection: Direction,
    color: Color,
    strokeWidth: Float,
    cellSize: Float,
    palette: WaylinePalette,
    shadowOffset: Float,
    highlighted: Boolean,
    highlightColor: Color,
    stepBadgeNumber: Int?
) {
    if (points.size < 2) return
    val cornerRadius = (cellSize * 0.28f).coerceAtMost(strokeWidth * 1.4f)
    val path = buildRoundedPolylinePath(points, cornerRadius)

    // Subtle elevation shadow for tactile figure-ground depth
    withTransform({ translate(0f, shadowOffset) }) {
        drawPath(
            path = path,
            color = palette.arrowShadow,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Glow halo (Neon / Cyber themes or hover/hint state)
    if (palette.glowEnabled || highlighted) {
        val glowCol = if (highlighted) highlightColor else color.copy(alpha = 0.26f)
        drawPath(
            path = path,
            color = glowCol,
            style = Stroke(width = strokeWidth * (if (highlighted) 2.15f else 1.85f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Core crisp arrow body
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Crisp tapered triangular arrowhead aligned to final segment vector
    val tip = points.last()
    val prev = points[points.lastIndex - 1]
    val dx = tip.x - prev.x
    val dy = tip.y - prev.y
    val len = hypot(dx, dy)
    val angle = if (len > 0.5f) atan2(dy, dx) else Math.toRadians(exitDirection.angleDeg.toDouble()).toFloat()

    val headLen = (strokeWidth * 1.55f).coerceAtLeast(cellSize * 0.28f)
    val headHalfW = (strokeWidth * 1.08f).coerceAtLeast(cellSize * 0.19f)
    val cosA = cos(angle)
    val sinA = sin(angle)

    val apex = Offset(tip.x + cosA * headLen * 0.45f, tip.y + sinA * headLen * 0.45f)
    val baseCenter = Offset(apex.x - cosA * headLen, apex.y - sinA * headLen)
    val left = Offset(baseCenter.x - sinA * headHalfW, baseCenter.y + cosA * headHalfW)
    val right = Offset(baseCenter.x + sinA * headHalfW, baseCenter.y - cosA * headHalfW)

    val headPath = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(headPath, color = color)

    // Optional L3 Hint sequence order badge (1, 2, 3) on tail
    if (stepBadgeNumber != null) {
        val tail = points.first()
        drawCircle(color = palette.success, radius = strokeWidth * 1.25f, center = tail)
        drawCircle(color = Color.White, radius = strokeWidth * 1.0f, center = tail, style = Stroke(width = 2.5f))
    }
}

private fun buildRoundedPolylinePath(points: List<Offset>, radius: Float): Path {
    val path = Path()
    path.moveTo(points.first().x, points.first().y)
    for (i in 1 until points.lastIndex) {
        val prev = points[i - 1]
        val curr = points[i]
        val next = points[i + 1]
        val d1 = hypot(curr.x - prev.x, curr.y - prev.y)
        val d2 = hypot(next.x - curr.x, next.y - curr.y)
        val r = minOf(radius, d1 * 0.45f, d2 * 0.45f)
        if (r < 1f) {
            path.lineTo(curr.x, curr.y)
        } else {
            val before = Offset(curr.x - (curr.x - prev.x) / d1 * r, curr.y - (curr.y - prev.y) / d1 * r)
            val after = Offset(curr.x + (next.x - curr.x) / d2 * r, curr.y + (next.y - curr.y) / d2 * r)
            path.lineTo(before.x, before.y)
            path.quadraticTo(curr.x, curr.y, after.x, after.y)
        }
    }
    path.lineTo(points.last().x, points.last().y)
    return path
}

/**
 * Computes the sub-polyline sliding along the arrow's own bends straight off the board edge.
 */
private fun computeSnakeGlidePoints(
    arrow: Arrow,
    boardW: Int,
    boardH: Int,
    metrics: BoardMetrics,
    ease: Float
): List<Offset> {
    val cell = metrics.cellSize
    val ox = metrics.originX
    val oy = metrics.originY

    val extSteps = maxOf(boardW, boardH) + 3
    val fullPts = ArrayList<Offset>(arrow.cells.size + 1)
    for (c in arrow.cells) {
        fullPts.add(Offset(ox + (c.x + 0.5f) * cell, oy + (c.y + 0.5f) * cell))
    }
    val head = arrow.head
    fullPts.add(
        Offset(
            ox + (head.x + 0.5f + arrow.exitDirection.dx * extSteps) * cell,
            oy + (head.y + 0.5f + arrow.exitDirection.dy * extSteps) * cell
        )
    )

    val cumLen = FloatArray(fullPts.size)
    for (i in 1 until fullPts.size) {
        cumLen[i] = cumLen[i - 1] + (fullPts[i] - fullPts[i - 1]).getDistance()
    }
    val bodyLen = cumLen[arrow.cells.lastIndex]
    val exitTravel = (maxOf(boardW, boardH) + 2) * cell
    val startDist = ease * (bodyLen + exitTravel * 0.72f)
    val endDist = startDist + bodyLen

    val result = mutableListOf<Offset>()
    fun sampleAt(dist: Float): Offset {
        val d = dist.coerceIn(0f, cumLen.last())
        for (i in 1 until fullPts.size) {
            if (d <= cumLen[i]) {
                val segLen = (cumLen[i] - cumLen[i - 1]).coerceAtLeast(0.001f)
                val f = (d - cumLen[i - 1]) / segLen
                return Offset(
                    fullPts[i - 1].x + (fullPts[i].x - fullPts[i - 1].x) * f,
                    fullPts[i - 1].y + (fullPts[i].y - fullPts[i - 1].y) * f
                )
            }
        }
        return fullPts.last()
    }

    result.add(sampleAt(startDist))
    for (i in 1 until fullPts.size) {
        if (cumLen[i] > startDist && cumLen[i] < endDist) {
            result.add(fullPts[i])
        }
    }
    result.add(sampleAt(endDist))
    return result
}

private fun hitTestArrow(pos: Offset, activeArrows: List<Arrow>, m: BoardMetrics): Int? {
    val maxDist = (m.cellSize * 0.44f).coerceAtLeast(18f)
    var bestId: Int? = null
    var bestDist = maxDist

    for (arrow in activeArrows) {
        var minForArrow = Float.MAX_VALUE
        for (i in 0 until arrow.cells.lastIndex) {
            val a = Offset(m.originX + (arrow.cells[i].x + 0.5f) * m.cellSize, m.originY + (arrow.cells[i].y + 0.5f) * m.cellSize)
            val b = Offset(m.originX + (arrow.cells[i + 1].x + 0.5f) * m.cellSize, m.originY + (arrow.cells[i + 1].y + 0.5f) * m.cellSize)
            val d = pointToSegmentDist(pos, a, b)
            if (d < minForArrow) minForArrow = d
        }
        if (minForArrow < bestDist) {
            bestDist = minForArrow
            bestId = arrow.id
        }
    }
    return bestId
}

private fun pointToSegmentDist(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lenSq = abx * abx + aby * aby
    if (lenSq < 0.0001f) return sqrt((p.x - a.x) * (p.x - a.x) + (p.y - a.y) * (p.y - a.y))
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + abx * t
    val projY = a.y + aby * t
    return hypot(p.x - projX, p.y - projY)
}

private fun spawnBurst(
    pool: Array<Particle>,
    x: Float,
    y: Float,
    dir: Direction,
    color: Color,
    cellSize: Float
) {
    var spawned = 0
    for (p in pool) {
        if (p.active) continue
        val spread = (Random.nextFloat() - 0.5f) * 2.2f
        val baseAngle = atan2(dir.dy.toFloat(), dir.dx.toFloat()) + spread * 0.48f
        val speed = cellSize * (1.8f + Random.nextFloat() * 3.8f)
        p.active = true
        p.x = x
        p.y = y
        p.vx = cos(baseAngle) * speed
        p.vy = sin(baseAngle) * speed
        p.life = 0f
        p.maxLife = 0.28f + Random.nextFloat() * 0.22f
        p.radius = (cellSize * (0.06f + Random.nextFloat() * 0.07f)).coerceIn(3f, 8f)
        p.color = color
        spawned++
        if (spawned >= 10) break
    }
}
