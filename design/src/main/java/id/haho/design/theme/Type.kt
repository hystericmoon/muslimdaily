package id.haho.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

/** The type scale: Material 3 defaults, in the system font. */
val HahoTypography: Typography = Typography()

/** Scales every style in the type scale; used for an in-app reading-size setting. */
fun Typography.scaled(factor: Float): Typography {
    if (factor == 1f) return this
    fun TextStyle.s() = copy(fontSize = fontSize * factor, lineHeight = lineHeight * factor)
    return Typography(
        displayLarge.s(), displayMedium.s(), displaySmall.s(),
        headlineLarge.s(), headlineMedium.s(), headlineSmall.s(),
        titleLarge.s(), titleMedium.s(), titleSmall.s(),
        bodyLarge.s(), bodyMedium.s(), bodySmall.s(),
        labelLarge.s(), labelMedium.s(), labelSmall.s(),
    )
}
