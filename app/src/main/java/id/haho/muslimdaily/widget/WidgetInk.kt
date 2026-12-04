package id.haho.muslimdaily.widget

import androidx.compose.runtime.staticCompositionLocalOf
import id.haho.muslimdaily.data.settings.WidgetTextMode

/**
 * Everything the widget draws in one of its two looks. [Light] is warm off-white text on the Wasl dark surface
 * (the default); [Dark] is ink on the Wasl cream card, for a light wallpaper under a glass
 * turned very transparent. The tint and the text always change together: text only reads on the
 * glass it was made for.
 */
class WidgetInk(
    val on: Int,
    val muted: Int,
    val accent: Int,
    /** The glass's colour, without alpha. */
    val tint: Int,
    val edge: Int,
    val divider: Int,
    val track: Int,
    /** Text on the accent pill. */
    val pillInk: Int,
) {
    /**
     * Label and Clock callers name a role with the [OnSky], [Muted], [Accent] or [PillInk]
     * constants (the Light values); this swaps in this look's colour for it.
     */
    fun resolve(role: Int): Int = when (role) {
        OnSky -> on
        Muted -> muted
        Accent -> accent
        PillInk -> pillInk
        else -> role
    }

    companion object {
        /**
         * Wasl dark: the app's dark surface (0x121514), warm off-white text, the dark palette's gold
         * for the next prayer only. Flat, with a hairline edge. The pill and the bar are the text colour.
         */
        val Light = WidgetInk(
            on = 0xFFECEAE3.toInt(),
            muted = 0xB8ECEAE3.toInt(),
            accent = 0xFFE6C86A.toInt(),
            tint = 0x121514,
            edge = 0x24ECEAE3,
            divider = 0x1AECEAE3,
            track = 0x38ECEAE3,
            pillInk = 0xFF121514.toInt(),
        )

        /** Wasl light: the app's cream card (0xFFFCF7), ink 0x1B2421, and the light palette's gold text (6E5410, 6.9:1 on cream). */
        val Dark = WidgetInk(
            on = 0xFF1B2421.toInt(),
            muted = 0xB81B2421.toInt(),
            accent = 0xFF6E5410.toInt(),
            tint = 0xFFFCF7,
            edge = 0xFFDED4C2.toInt(),
            divider = 0x1A1B2421,
            track = 0x381B2421,
            pillInk = 0xFFFFFCF7.toInt(),
        )

        fun of(mode: WidgetTextMode): WidgetInk = if (mode == WidgetTextMode.DARK) Dark else Light
    }
}

/** The look the widget under composition is drawn in. */
val LocalInk = staticCompositionLocalOf { WidgetInk.Light }

/** The label on the action pill (Light look): the Wasl dark surface, on the pale text-colour pill. */
const val PillInk: Int = 0xFF121514.toInt()
