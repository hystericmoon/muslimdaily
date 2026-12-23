package id.haho.muslimdaily.feature.duas.detail

import id.haho.muslimdaily.core.designsystem.component.forSharing
import id.haho.muslimdaily.data.settings.MasjidArtSettings
import id.haho.muslimdaily.core.share.ShareFiles
import id.haho.muslimdaily.core.ui.AppLocale
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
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
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.core.graphics.withTranslation
import id.haho.muslimdaily.R
import id.haho.design.theme.ColorTheme
import id.haho.muslimdaily.core.designsystem.theme.ArabicFont
import id.haho.design.theme.colorSchemeFor
import id.haho.design.theme.waslColorsFor
import id.haho.muslimdaily.core.designsystem.component.ORNAMENTS
import id.haho.muslimdaily.core.designsystem.component.bookNoteRanges
import id.haho.muslimdaily.core.model.Dua
import id.haho.muslimdaily.data.settings.TranslationMode
import id.haho.muslimdaily.feature.duas.components.shownTranslations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A dua as a shareable image: the Arabic, the reader's translation or translations and the source
 * with its grading, on the Wasl card (flat, with a hairline and a gold rule) in the light version of the user's colour theme. The source travels
 * with the dua, so a forwarded image still says where it comes from.
 */
object DuaShareCard {
    /** The download page; shared as text and printed small under the card. Not translated. */
    const val DOWNLOAD_URL = "https://hystericmoon.github.io/muslimdaily/"
    private const val WIDTH = 1080
    // Footer mark: 20 dp at the card's 3x scale, with a 10 dp gap to the name.
    private const val LOGO = 60
    private const val LOGO_GAP = 30f
    /** The art fills the image's width; the card starts below its top and lies over the rest as frosted glass. */
    private const val ART = 1130
    private const val ART_TOP = 48f
    private const val ART_CROWN = 250f
    internal const val CARD_TINT = 0.8f
    private const val FROST = 10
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
        colorTheme: ColorTheme,
        textScale: Float = 1f,
        font: ArabicFont = ArabicFont.NASKH,
        art: MasjidArtSettings? = null,
        translationMode: TranslationMode = TranslationMode.INDONESIAN,
    ): Bitmap {
        val scheme = colorSchemeFor(colorTheme, dark = false)
        val wasl = waslColorsFor(colorTheme, dark = false)
        val res = context.resources
        // The reader's chosen typeface, so the image looks like the app.
        val arabicRes = when (font) {
            ArabicFont.NASKH -> R.font.noto_naskh_arabic
            ArabicFont.SCHEHERAZADE -> R.font.scheherazade_new
            ArabicFont.AMIRI -> if (dua.isQuran) R.font.amiri_quran else R.font.amiri_regular
        }
        val arabicFace = ResourcesCompat.getFont(context, arabicRes) ?: Typeface.SERIF
        val latinFace = Typeface.SANS_SERIF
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
        // Over the art the accent colour would fall under 4.5:1 (MasjidArtContrastTest).
        val labelColor = if (art?.onSharedImages == true) muted else wasl.goldText.toArgb()
        val label = layout(title.uppercase(AppLocale), latinFace, 30f * textScale, labelColor, bold = true)
        // The same ornament and note spans the app draws (ArabicText, withBookNotes), so the image
        // matches the screen: ornate verse marks, and the book's bracketed notes smaller and muted.
        val ornamentFace = ResourcesCompat.getFont(context, R.font.amiri_quran) ?: arabicFace
        val arabic = layout(withShareNotes(withShareOrnaments(dua.arabic, ornamentFace), muted), arabicFace, 64f * textScale, onSurface, rtl = true, spacing = 1.3f)
        // The same languages, order and colours as the dua page (DuaTranslations).
        val shown = shownTranslations(dua.translationId, dua.translationEn, translationMode)
        val translations = listOfNotNull(
            dua.translationId.takeIf { shown.indonesian },
            dua.translationEn.takeIf { shown.english },
        ).mapIndexed { i, text ->
            layout(withShareNotes(SpannableString(text), muted), latinFace, 36f * textScale, if (i == 0) onSurface else muted, spacing = 1.35f)
        }
        val sourceLayout = layout(source, latinFace, 28f * textScale, muted)
        val footer = layout(res.getString(R.string.share_footer), latinFace, 26f, muted, bold = true)
        // Owner, 9 Dec 2026: the footer is the Adwam mark + name, centred as one row, with the link under it.
        val urlLayout = layout(DOWNLOAD_URL.removePrefix("https://").trimEnd('/'), latinFace, 22f, muted, align = Layout.Alignment.ALIGN_CENTER)
        val footerRowHeight = maxOf(footer.height.toFloat(), LOGO.toFloat())

        val gap = 44f
        val cardHeight = CARD_PAD * 2 + label.height + gap + arabic.height + gap + 6f + gap +
            translations.fold(0f) { sum, t -> sum + t.height + gap } + sourceLayout.height
        // The masjid art is the background (owner, 23 Dec 2026): its top shows above the card, the rest through it.
        val artHeight = if (art?.onSharedImages == true) ART_CROWN else 0f
        val height = (PAD * 2 + artHeight + cardHeight + 28f + footerRowHeight + 8f + urlLayout.height).toInt()
        if (height > MAX_HEIGHT && textScale > MIN_TEXT_SCALE) {
            return render(context, dua, title, source, colorTheme, (textScale * 0.85f).coerceAtLeast(MIN_TEXT_SCALE), font, art, translationMode)
        }

        val bmp = createBitmap(WIDTH, height)
        val c = Canvas(bmp)
        // Wasl: the flat page colour, and one card with a hairline, 20dp corners at 3x.
        c.drawColor(scheme.surface.toArgb())
        art?.forSharing(colorTheme, WIDTH, ART)?.let {
            c.drawBitmap(it, 0f, ART_TOP, null)
            it.recycle()
        }
        val card = RectF(PAD, PAD + artHeight, WIDTH - PAD, PAD + artHeight + cardHeight)
        val tint = scheme.surfaceContainerLow
        if (artHeight > 0f) {
            // Frosted glass: the page behind, blurred by shrinking and growing it, under the card's tint.
            val small = bmp.scale(WIDTH / FROST, height / FROST)
            val shader = BitmapShader(small, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply { setScale(WIDTH / small.width.toFloat(), height / small.height.toFloat()) })
            }
            c.drawRoundRect(card, CORNER, CORNER, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader })
        }
        c.drawRoundRect(card, CORNER, CORNER, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (if (artHeight > 0f) tint.copy(alpha = CARD_TINT) else tint).toArgb() })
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
        translations.forEach { draw(it); y += gap }
        draw(sourceLayout)

        y = card.bottom + 28f
        val nameWidth = footer.getLineWidth(0)
        val rowLeft = (WIDTH - (LOGO + LOGO_GAP + nameWidth)) / 2f
        // The same monochrome mark the Today header uses, tinted like the footer text.
        ResourcesCompat.getDrawable(res, R.drawable.ic_notification, null)?.mutate()?.let { logo ->
            logo.setTint(muted)
            val top = y + (footerRowHeight - LOGO) / 2f
            logo.setBounds(rowLeft.toInt(), top.toInt(), rowLeft.toInt() + LOGO, top.toInt() + LOGO)
            logo.draw(c)
        }
        c.withTranslation(rowLeft + LOGO + LOGO_GAP, y + (footerRowHeight - footer.height) / 2f) { footer.draw(this) }
        y += footerRowHeight + 8f
        c.withTranslation(card.left + CARD_PAD, y) { urlLayout.draw(this) }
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
    suspend fun share(context: Context, dua: Dua, title: String, source: String, colorTheme: ColorTheme, font: ArabicFont, art: MasjidArtSettings, translationMode: TranslationMode) {
        val file = withContext(Dispatchers.Default) {
            val bmp = render(context, dua, title, source, colorTheme, font = font, art = art, translationMode = translationMode)
            withContext(Dispatchers.IO) {
                ShareFiles.exportDir(context).resolve("doa-${dua.id}.png").apply {
                    outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }.also { bmp.recycle() }
        }
        // Owner, 9 Dec 2026: the text carries the download link, since a forwarded image alone cannot be tapped.
        ShareFiles.share(
            context, file, "image/png",
            "$title\n$source\n\n" + context.getString(R.string.share_download, DOWNLOAD_URL),
            context.getString(R.string.share_dua),
        )
    }
}
