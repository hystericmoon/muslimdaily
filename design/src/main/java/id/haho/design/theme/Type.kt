package id.haho.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import id.haho.design.R

@OptIn(ExperimentalTextApi::class)
private fun googleSansFlex(weight: FontWeight) = Font(
    R.font.haho_google_sans_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Google Sans Flex (variable, weights 400 to 700 used; other axes at defaults; SIL OFL 1.1). */
val GoogleSansFlex = FontFamily(
    googleSansFlex(FontWeight.Normal),
    googleSansFlex(FontWeight.Medium),
    googleSansFlex(FontWeight.SemiBold),
    googleSansFlex(FontWeight.Bold),
)

private val base = Typography()

private fun TextStyle.inFamily(family: FontFamily) = copy(fontFamily = family)

/** The Material 3 default type scale (sizes, line heights, weights) set in [family]. */
fun hahoTypography(family: FontFamily = GoogleSansFlex): Typography = Typography(
    displayLarge = base.displayLarge.inFamily(family),
    displayMedium = base.displayMedium.inFamily(family),
    displaySmall = base.displaySmall.inFamily(family),
    headlineLarge = base.headlineLarge.inFamily(family),
    headlineMedium = base.headlineMedium.inFamily(family),
    headlineSmall = base.headlineSmall.inFamily(family),
    titleLarge = base.titleLarge.inFamily(family),
    titleMedium = base.titleMedium.inFamily(family),
    titleSmall = base.titleSmall.inFamily(family),
    bodyLarge = base.bodyLarge.inFamily(family),
    bodyMedium = base.bodyMedium.inFamily(family),
    bodySmall = base.bodySmall.inFamily(family),
    labelLarge = base.labelLarge.inFamily(family),
    labelMedium = base.labelMedium.inFamily(family),
    labelSmall = base.labelSmall.inFamily(family),
)

/** The default type scale: M3 defaults in Google Sans Flex. */
val HahoTypography: Typography = hahoTypography()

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
