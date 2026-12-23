package id.haho.muslimdaily.widget

import android.content.Context
import android.graphics.Rect
import android.text.Layout
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.unit.DpSize

/**
 * Lays a widget out as a launcher would and reports what is wrong with its texts: one that ends in
 * "…", runs past its view or the widget, is cut in height, or touches another.
 */
object WidgetFitChecker {
    /** [mustShow] picks the texts that may never be shortened; [also] checks more on the laid-out widget. */
    fun problems(
        case: String,
        context: Context,
        views: RemoteViews,
        size: DpSize,
        also: (texts: List<Pair<TextView, Rect>>, images: List<Pair<ImageView, Rect>>) -> List<String> = { _, _ -> emptyList() },
        mustShow: (String) -> Boolean,
    ): List<String> {
        val density = context.resources.displayMetrics.density
        val w = (size.width.value * density).toInt()
        val h = (size.height.value * density).toInt()
        val host = FrameLayout(context)
        host.addView(views.apply(context, host), FrameLayout.LayoutParams(w, h))
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)

        val texts = mutableListOf<Pair<TextView, Rect>>()
        val images = mutableListOf<Pair<ImageView, Rect>>()
        collect(host, texts, images)
        val problems = mutableListOf<String>()
        for ((view, rect) in texts) {
            val s = view.text.toString()
            if (!mustShow(s)) continue
            val ellipsized = view.layout?.let { l -> (0 until l.lineCount).any { l.getEllipsisCount(it) > 0 } } == true
            // A label allowed to wrap (the Hijri date in one-column widgets) needs its widest line.
            val needed = view.layout?.takeIf { it.lineCount > 1 }?.let { l -> (0 until l.lineCount).maxOf { l.getLineWidth(it) } }
                ?: Layout.getDesiredWidth(view.text, view.paint)
            val room = view.width - view.totalPaddingLeft - view.totalPaddingRight
            when {
                ellipsized -> problems += "$case: \"$s\" ends in …"
                needed > room + 1 -> problems += "$case: \"$s\" needs ${(needed / density).toInt()}dp, has ${(room / density).toInt()}dp"
                rect.left < 0 || rect.top < 0 || rect.right > w || rect.bottom > h -> problems += "$case: \"$s\" runs past the widget"
                // Every text's glyphs must fit its view's own height, or the launcher clips them through the
                // letters (audit M6; extended from the footer to all texts when the 56/76 dp cells at large fonts were fixed).
                heightNeeded(view) > view.height + 1 -> problems += "$case: \"$s\" needs ${(heightNeeded(view) / density).toInt()}dp of height, has ${(view.height / density).toInt()}dp"
            }
        }
        // Texts on the same line must not touch: "5:23 AM11:41" reads as one number.
        val shown = texts.filter { (v, _) -> v.text.isNotBlank() }
        for (i in shown.indices) for (j in i + 1 until shown.size) {
            val (a, ra) = shown[i]
            val (b, rb) = shown[j]
            val ia = inked(a, ra)
            val ib = inked(b, rb)
            if (Rect.intersects(ia, ib)) problems += "$case: \"${a.text}\" touches \"${b.text}\""
        }
        return problems + also(shown.map { (v, r) -> v to inked(v, r) }, images)
    }

    private fun heightNeeded(v: TextView): Int = (v.layout?.height ?: 0) + v.totalPaddingTop + v.totalPaddingBottom

    /** Visible TextViews and ImageViews with their bounds in the widget, clipped by every parent as the launcher would. */
    private fun collect(view: View, texts: MutableList<Pair<TextView, Rect>>, images: MutableList<Pair<ImageView, Rect>>, x: Int = 0, y: Int = 0) {
        if (view.visibility != View.VISIBLE) return
        val bounds = Rect(x, y, x + view.width, y + view.height)
        if (view is TextView) texts += view to bounds
        if (view is ImageView) images += view to bounds
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val c = view.getChildAt(i)
                collect(c, texts, images, x + c.left - view.scrollX, y + c.top - view.scrollY)
            }
        }
    }

    /** Where the glyphs of [v] actually are, from its gravity and measured text, with 1dp to spare. */
    private fun inked(v: TextView, r: Rect): Rect {
        // An ellipsized line is as wide as what is drawn, not the whole text.
        val width = (v.layout?.takeIf { it.lineCount > 0 }?.getLineWidth(0) ?: Layout.getDesiredWidth(v.text, v.paint)).toInt()
        val room = r.width() - v.totalPaddingLeft - v.totalPaddingRight
        val start = r.left + v.totalPaddingLeft + when (v.gravity and android.view.Gravity.HORIZONTAL_GRAVITY_MASK) {
            android.view.Gravity.CENTER_HORIZONTAL -> (room - width) / 2
            android.view.Gravity.RIGHT, android.view.Gravity.END -> room - width
            else -> 0
        }
        val spare = (v.resources.displayMetrics.density / 2).toInt()
        return Rect(start - spare, r.top + v.totalPaddingTop, start + width + spare, r.bottom - v.totalPaddingBottom)
    }
}
