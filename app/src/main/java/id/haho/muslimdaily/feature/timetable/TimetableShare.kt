package id.haho.muslimdaily.feature.timetable

import id.haho.muslimdaily.core.designsystem.component.forSharing
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import android.graphics.RectF
import id.haho.muslimdaily.core.share.ShareFiles
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import id.haho.design.theme.ColorTheme
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.waslColorsFor
import id.haho.muslimdaily.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A timetable as plain text, ready to draw: the screen and the shared file read the same rows. */
data class TimetableSheet(
    val title: String,
    /** Place and calculation method. */
    val subtitle: String,
    val columns: List<String>,
    val rows: List<List<String>>,
    val note: String? = null,
    val footer: String,
)

enum class ShareFormat(val extension: String, val mime: String) {
    PNG("png", "image/png"),
    PDF("pdf", "application/pdf"),
}

/**
 * Draws a [TimetableSheet] as an image or a one-page A4 PDF through the existing FileProvider.
 * Drawn flat in the Wasl light surface of the user's colour theme, with a gold rule: it is meant to be printed or
 * forwarded, so every text is the theme's on-surface colour, never a muted one.
 */
object TimetableShare {
    private const val WIDTH = 1080
    private const val PAD = 48f
    private const val TOP = 190f
    private const val ART = 164
    /** Drawn at twice the size, so it stays sharp in the PDF. */
    private const val ART_DETAIL = 2
    private const val HEADER_H = 64f
    private const val FOOT = 96f
    private const val ROW_H = 60f
    private const val PDF_W = 595
    private const val PDF_H = 842

    /** The height the image needs for [rows] lines. */
    private fun imageHeight(rows: Int): Int = (TOP + HEADER_H + rows * ROW_H + FOOT).toInt()

    fun render(context: Context, sheet: TimetableSheet, colorTheme: ColorTheme, width: Int, height: Int, canvas: Canvas, art: MasjidArtSettings? = null) {
        val scheme = colorSchemeFor(colorTheme, dark = false)
        val wasl = waslColorsFor(colorTheme, dark = false)
        val face = Typeface.SANS_SERIF
        val ink = scheme.onSurface.toArgb()
        fun paint(size: Float, color: Int = ink, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = if (bold) Typeface.create(face, Typeface.BOLD) else face
                textSize = size
                this.color = color
                textAlign = align
            }

        canvas.drawColor(scheme.surface.toArgb())
        val w = width.toFloat()
        // The masjid art stands at the right of the heading, and only when the heading leaves it the room.
        val headEnd = PAD + maxOf(paint(46f, bold = true).measureText(sheet.title), paint(28f).measureText(sheet.subtitle))
        if (headEnd + ART < w - PAD) {
            art?.forSharing(colorTheme, ART * ART_DETAIL, ART * ART_DETAIL)?.let {
                canvas.drawBitmap(it, null, RectF(w - PAD - ART, TOP - ART - 8f, w - PAD, TOP - 8f), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        canvas.drawText(sheet.title, PAD, PAD + 52f, paint(46f, scheme.primary.toArgb(), bold = true))
        canvas.drawText(sheet.subtitle, PAD, PAD + 52f + 48f, paint(28f))
        // The Wasl gold rule under the heading.
        canvas.drawRoundRect(PAD, PAD + 52f + 48f + 24f, PAD + 96f, PAD + 52f + 48f + 30f, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = wasl.gold.toArgb() })

        val rowH = minOf(ROW_H, (height - TOP - HEADER_H - FOOT) / sheet.rows.size.coerceAtLeast(1))
        val textSize = minOf(26f, rowH * 0.5f)
        val inner = w - 2 * PAD
        // The first two columns (date, Hijri) are wider than the six times.
        val weights = List(sheet.columns.size) { when (it) { 0 -> 1.4f; 1 -> 1.8f; else -> 1f } }
        val total = weights.sum()
        val xs = weights.runningFold(0f) { acc, wt -> acc + inner * wt / total }

        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = scheme.primaryContainer.toArgb() }
        canvas.drawRoundRect(PAD, TOP, w - PAD, TOP + HEADER_H, 20f, 20f, band)
        val head = paint(textSize, scheme.onPrimaryContainer.toArgb(), bold = true)
        sheet.columns.forEachIndexed { i, label ->
            drawCell(canvas, label, xs[i], xs[i + 1], TOP + HEADER_H / 2 + textSize * 0.35f, head, left = i < 2)
        }
        val zebra = Paint().apply { color = scheme.surfaceContainer.toArgb() }
        val cell = paint(textSize)
        sheet.rows.forEachIndexed { r, cells ->
            val y = TOP + HEADER_H + r * rowH
            if (r % 2 == 1) canvas.drawRect(PAD, y, w - PAD, y + rowH, zebra)
            cells.forEachIndexed { i, text ->
                drawCell(canvas, text, xs[i], xs[i + 1], y + rowH / 2 + textSize * 0.35f, cell, left = i < 2)
            }
        }
        val bottom = TOP + HEADER_H + sheet.rows.size * rowH
        sheet.note?.let { canvas.drawText(it, PAD, bottom + 40f, paint(24f)) }
        canvas.drawText(sheet.footer, w / 2, bottom + 80f, paint(24f, bold = true, align = Paint.Align.CENTER))
    }

    private fun drawCell(canvas: Canvas, text: String, x0: Float, x1: Float, baseline: Float, paint: Paint, left: Boolean) {
        val pad = 14f
        if (left) {
            paint.textAlign = Paint.Align.LEFT
            canvas.drawText(text, PAD + x0 + pad, baseline, paint)
        } else {
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(text, PAD + (x0 + x1) / 2, baseline, paint)
        }
    }

    /** Draws the sheet to a file in the export cache and offers it to the share sheet. */
    suspend fun share(context: Context, sheet: TimetableSheet, colorTheme: ColorTheme, format: ShareFormat, name: String, art: MasjidArtSettings) {
        val file = withContext(Dispatchers.Default) {
            val dir = ShareFiles.exportDir(context)
            val out = dir.resolve("$name.${format.extension}")
            when (format) {
                ShareFormat.PNG -> {
                    val h = imageHeight(sheet.rows.size)
                    val bmp = createBitmap(WIDTH, h)
                    render(context, sheet, colorTheme, WIDTH, h, Canvas(bmp), art)
                    withContext(Dispatchers.IO) { out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                    bmp.recycle()
                }
                ShareFormat.PDF -> {
                    val doc = PdfDocument()
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(PDF_W, PDF_H, 1).create())
                    val scale = PDF_W / WIDTH.toFloat()
                    page.canvas.scale(scale, scale)
                    render(context, sheet, colorTheme, WIDTH, (PDF_H / scale).toInt(), page.canvas, art)
                    doc.finishPage(page)
                    withContext(Dispatchers.IO) { out.outputStream().use { doc.writeTo(it) } }
                    doc.close()
                }
            }
            out
        }
        ShareFiles.share(context, file, format.mime, "${sheet.title}\n${sheet.subtitle}", context.getString(R.string.timetable_share))
    }
}
