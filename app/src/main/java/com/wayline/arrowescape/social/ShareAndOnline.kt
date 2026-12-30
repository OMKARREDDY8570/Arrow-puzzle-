package com.wayline.arrowescape.social

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.wayline.arrowescape.core.model.PuzzleBoard
import com.wayline.arrowescape.ui.theme.WaylinePalette
import java.io.File
import java.io.FileOutputStream

/**
 * Generates high-resolution shareable PNG result cards matching the player's active theme.
 */
object ShareCardGenerator {

    fun renderResultCard(
        context: Context,
        board: PuzzleBoard,
        palette: WaylinePalette,
        headline: String,
        subtitle: String,
        timeText: String,
        moves: Int,
        mistakes: Int,
        stars: Int,
        streakDays: Int
    ): File? = runCatching {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.background.toArgb()
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer card
        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surface.toArgb()
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

        val textPrimary = palette.textPrimary.toArgb()
        val textSecondary = palette.textSecondary.toArgb()
        val accent = palette.accent.toArgb()

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 42f
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("WAYLINE", width / 2f, 165f, brandPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headline, width / 2f, 260f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subtitle, width / 2f, 320f, subPaint)

        // Board silhouette showcase
        val previewBox = RectF(150f, 385f, width - 150f, 895f)
        val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.boardBg.toArgb()
        }
        canvas.drawRoundRect(previewBox, 40f, 40f, boardBgPaint)

        val cellW = (previewBox.width() - 80f) / board.width.toFloat()
        val cellH = (previewBox.height() - 80f) / board.height.toFloat()
        val cellSize = minOf(cellW, cellH)
        val gridOx = previewBox.centerX() - (board.width * cellSize) / 2f
        val gridOy = previewBox.centerY() - (board.height * cellSize) / 2f

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.gridDot.toArgb()
        }
        for (y in 0 until board.height) {
            for (x in 0 until board.width) {
                canvas.drawCircle(
                    gridOx + (x + 0.5f) * cellSize,
                    gridOy + (y + 0.5f) * cellSize,
                    (cellSize * 0.06f).coerceAtLeast(2.5f),
                    dotPaint
                )
            }
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (cellSize * 0.24f).coerceAtLeast(6f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (arrow in board.arrows) {
            strokePaint.color = palette.arrowColors[arrow.colorIndex % palette.arrowColors.size].toArgb()
            val path = Path()
            arrow.cells.forEachIndexed { idx, c ->
                val px = gridOx + (c.x + 0.5f) * cellSize
                val py = gridOy + (c.y + 0.5f) * cellSize
                if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, strokePaint)
        }

        // Stars row
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 72f
            textAlign = Paint.Align.CENTER
        }
        val starStr = (1..3).joinToString("  ") { if (it <= stars) "★" else "☆" }
        starPaint.color = accent
        canvas.drawText(starStr, width / 2f, 995f, starPaint)

        // Metrics row
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        val cols = listOf(
            Triple("TIME", timeText, 240f),
            Triple("MOVES", "$moves", 540f),
            Triple("MISTAKES", "$mistakes", 840f)
        )
        for ((lbl, valStr, cx) in cols) {
            canvas.drawText(valStr, cx, 1095f, statValPaint)
            canvas.drawText(lbl, cx, 1140f, statLblPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        val seedHex = java.lang.Long.toUnsignedString(board.seed, 16).takeLast(8).uppercase()
        val footer = if (streakDays > 0) "Seed #$seedHex  ·  ${streakDays}d Streak  ·  Arrow Escape" else "Seed #$seedHex  ·  Arrow Escape"
        canvas.drawText(footer, width / 2f, 1225f, footerPaint)

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "wayline_result_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bitmap.recycle()
        file
    }.getOrNull()
}

object ShareManager {
    fun shareTextAndCard(context: Context, text: String, imageFile: File?) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (imageFile != null && imageFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    imageFile
                )
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share your WAYLINE result"))
    }
}

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val score: Int,
    val subtitle: String,
    val isPlayer: Boolean = false
)

/**
 * Modular online services contract.
 * Works offline today using personal records & local benchmarks; swap in Google Play Games Services
 * once OAuth client IDs and Play Console configuration are linked.
 */
interface OnlineServicesProvider {
    val isConnected: Boolean
    val statusLabel: String
    fun getLocalBenchmarks(playerName: String, playerScore: Int, bestStreak: Int): List<LeaderboardEntry>
}

class OfflineFirstOnlineServices : OnlineServicesProvider {
    override val isConnected: Boolean = false
    override val statusLabel: String = "Offline Rankings · Connect Play Games in Play Console for global boards"

    override fun getLocalBenchmarks(
        playerName: String,
        playerScore: Int,
        bestStreak: Int
    ): List<LeaderboardEntry> {
        val entries = mutableListOf(
            LeaderboardEntry(0, "Target: Master", 5200, "Benchmark"),
            LeaderboardEntry(0, "Target: Tactician", 2800, "Benchmark"),
            LeaderboardEntry(0, "Target: Strategist", 1200, "Benchmark"),
            LeaderboardEntry(0, "Target: Challenger", 450, "Benchmark"),
            LeaderboardEntry(0, playerName, playerScore, "You · Best streak ${bestStreak}d", isPlayer = true)
        )
        return entries
            .sortedByDescending { it.score }
            .mapIndexed { idx, e -> e.copy(rank = idx + 1) }
    }
}
