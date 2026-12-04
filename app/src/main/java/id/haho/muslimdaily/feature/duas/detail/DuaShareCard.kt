package id.haho.muslimdaily.feature.duas.detail

import id.haho.muslimdaily.core.ui.AppLocale
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import id.haho.muslimdaily.R
import id.haho.design.theme.HahoPalette
import id.haho.muslimdaily.core.designsystem.theme.ArabicFont
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.waslColorsFor
import id.haho.muslimdaily.core.designsystem.component.ORNAMENTS
import id.haho.muslimdaily.core.designsystem.component.bookNoteRanges
import id.haho.muslimdaily.core.model.Dua
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * A dua as a shareable image: the Arabic, the Indonesian translation and the source with its
 * grading, on the Wasl card (flat, with a hairline and a gold rule) in the light version of the user's palette. The source travels
 * with the dua, so a forwarded image still says where it comes from.
 */
object DuaShareCard {
    private const val WIDTH = 1080
    private const val PAD = 64f
    private const val CARD_PAD = 72f
    private const val CORNER = 60f
    private const val MAX_HEIGHT = 4800
    private const val MIN_TEXT_SCALE = 0.5f

    /**
     * A long dua is drawn smaller rather than cut off, so the source and footer always make it
     * onto the image.
     */
    fun render(
        context: Context,
        dua: Dua,
        title: String,
        source: String,
        palette: HahoPalette,
        textScale: Float = 1f,
        font: ArabicFont = ArabicFont.NASKH,
    ): Bitmap {
        val scheme = colorSchemeFor(palette, dark = false)
        val wasl = waslColorsFor(palette, dark = false)
        val res = context.resources
        // The reader's chosen typeface, so the image looks like the app.
        val arabicRes = when (font) {
            ArabicFont.NASKH -> R.font.noto_naskh_arabic
            ArabicFont.SCHEHERAZADE -> R.font.scheherazade_new
            ArabicFont.AMIRI -> if (dua.isQuran) R.font.amiri_quran else R.font.amiri_regular
        }
        val arabicFace = ResourcesCompat.getFont(context, arabicRes) ?: Typeface.SERIF
        val latinFace = ResourcesCompat.getFont(context, id.haho.design.R.font.haho_plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val inner = (WIDTH - 2 * PAD - 2 * CARD_PAD).toInt()

        fun layout(
            text: CharSequence,
            face: Typeface,
            size: Float,
            color: Int,
            rtl: Boolean = false,
            spacing: Float = 1.3f,
            bold: Boolean = false,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        ): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = if (bold) Typeface.create(face, Typeface.BOLD) else face
                textSize = size
                this.color = color
            }
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, inner)
                .setAlignment(align)
                .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
                .setLineSpacing(0f, spacing)
                .setIncludePad(true)
                .build()
        }

        val onSurface = scheme.onSurface.toArgb()
        val muted = scheme.onSurfaceVariant.toArgb()
        val label = layout(title.uppercase(AppLocale), latinFace, 30f * textScale, wasl.goldText.toArgb(), bold = true)
        // The same ornament and note spans the app draws (ArabicText, withBookNotes), so the image
        // matches the screen: ornate verse marks, and the book's bracketed notes smaller and muted.
        val ornamentFace = ResourcesCompat.getFont(context, R.font.amiri_quran) ?: arabicFace
        val arabic = layout(withShareNotes(withShareOrnaments(dua.arabic, ornamentFace), muted), arabicFace, 64f * textScale, onSurface, rtl = true, spacing = 1.3f)
        val translation = dua.translationId.takeIf { it.isNotBlank() }
            ?.let { layout(withShareNotes(SpannableString(it), muted), latinFace, 36f * textScale, onSurface, spacing = 1.35f) }
        val sourceLayout = layout(source, latinFace, 28f * textScale, muted)
        val footer = layout(res.getString(R.string.share_footer), latinFace, 26f, muted, bold = true, align = Layout.Alignment.ALIGN_CENTER)

        val gap = 44f
        val cardHeight = CARD_PAD * 2 + label.height + gap + arabic.height + gap + 6f + gap +
            (translation?.let { it.height + gap } ?: 0f) + sourceLayout.height
        val height = (PAD * 2 + cardHeight + 28f + footer.height).toInt()
        if (height > MAX_HEIGHT && textScale > MIN_TEXT_SCALE) {
            return render(context, dua, title, source, palette, (textScale * 0.85f).coerceAtLeast(MIN_TEXT_SCALE), font)
        }

        val bmp = createBitmap(WIDTH, height)
        val c = Canvas(bmp)
        // Wasl: the flat page colour, and one card with a hairline, 20dp corners at 3x.
        c.drawColor(scheme.surface.toArgb())
        val card = RectF(PAD, PAD, WIDTH - PAD, PAD + cardHeight)
        c.drawRoundRect(card, CORNER, CORNER, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = scheme.surfaceContainerLow.toArgb() })
        val hair = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = scheme.outlineVariant.toArgb()
        }
        c.drawRoundRect(RectF(card).apply { inset(1.5f, 1.5f) }, CORNER - 1.5f, CORNER - 1.5f, hair)

        var y = card.top + CARD_PAD
        fun draw(l: StaticLayout) {
            c.withTranslation(card.left + CARD_PAD, y) { l.draw(this) }
            y += l.height
        }
        draw(label)
        y += gap
        draw(arabic)
        y += gap
        c.drawRoundRect(RectF(card.left + CARD_PAD, y, card.left + CARD_PAD + 96f, y + 6f), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = wasl.gold.toArgb() })
        y += 6f + gap
        translation?.let { draw(it); y += gap }
        draw(sourceLayout)

        y = card.bottom + 28f
        draw(footer)
        return bmp
    }

    /** Verse-end sign and ornate brackets drawn in [face] (Amiri Quran), as in the app. */
    internal fun withShareOrnaments(text: String, face: Typeface): SpannableString {
        val out = SpannableString(text)
        text.forEachIndexed { i, c ->
            if (c in ORNAMENTS) out.setSpan(FaceSpan(face), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return out
    }

    /** The book's single-bracket notes at 0.85 size in [color], as withBookNotes does on screen. */
    internal fun withShareNotes(text: SpannableString, color: Int): SpannableString {
        bookNoteRanges(text.toString()).forEach { r ->
            text.setSpan(RelativeSizeSpan(NOTE_SCALE), r.first, r.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(ForegroundColorSpan(color), r.first, r.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }

    private const val NOTE_SCALE = 0.85f

    /** minSdk 26: TypefaceSpan(Typeface) needs 28. */
    internal class FaceSpan(private val face: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(p: TextPaint) { p.typeface = face }
        override fun updateMeasureState(p: TextPaint) { p.typeface = face }
    }

    /** Renders and hands the image to the share sheet, with the source as text alongside. */
    suspend fun share(context: Context, dua: Dua, title: String, source: String, palette: HahoPalette, font: ArabicFont) {
        val file = withContext(Dispatchers.Default) {
            val bmp = render(context, dua, title, source, palette, font = font)
            withContext(Dispatchers.IO) {
                File(context.cacheDir, "export").apply { mkdirs() }.resolve("doa-${dua.id}.png").apply {
                    outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }.also { bmp.recycle() }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title\n$source")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_dua)))
    }
}
