package id.haho.design.glass

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.backdrops.LayerBackdrop

/**
 * How the floating layer (dock, bars, toasts) is drawn. Picked once per theme from the Android
 * version, Battery Saver and the "Reduce transparency" setting; see [glassTier].
 */
enum class GlassTier {
    /** Android 13+: blur, edge bending (lens) and a tint over what sits behind. */
    LENS,

    /** Android 12: blur and a tint, no edge bending. */
    BLUR,

    /** Android 8 to 11, Battery Saver or "Reduce transparency": an opaque surface. */
    SOLID,
}

/** The tier for a device: [reduceTransparency] or [powerSave] force SOLID; then by [sdkInt]. */
fun glassTier(sdkInt: Int, powerSave: Boolean, reduceTransparency: Boolean): GlassTier = when {
    reduceTransparency || powerSave -> GlassTier.SOLID
    sdkInt >= Build.VERSION_CODES.TIRAMISU -> GlassTier.LENS
    sdkInt >= Build.VERSION_CODES.S -> GlassTier.BLUR
    else -> GlassTier.SOLID
}

/** The active [GlassTier]. Provided by `HahoTheme`; a screenshot harness may override it. */
val LocalGlassTier = staticCompositionLocalOf { GlassTier.SOLID }

/**
 * What floating glass samples: the screen content behind it, drawn into a layer with
 * `Modifier.layerBackdrop`. Null where there is none; glass then falls back to the solid look.
 * The sampled content must not contain the glass itself, so provide this only to siblings drawn
 * above the content.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * What glass CARDS and in-list headers sample: only the page background (glow and grain), never the
 * content. A card is drawn inside the content, so it cannot sample a layer that holds the content
 * (it would sample itself); this layer holds the background alone. Null where there is none (tests,
 * dialogs, sheets, menus): cards then keep their opaque look.
 */
val LocalCardBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * True where [LocalCardBackdrop] holds a picture and not only the smooth glow. A card's tint alone would
 * leave that picture sharp behind its words, so cards then frost and bend it ([glassCardSurface]).
 */
val LocalCardBackdropIsPicture = staticCompositionLocalOf { false }

/**
 * True inside a list group that draws one glass card for all its rows (owner, 11 Dec 2026: one big
 * card, no lines between rows). Rows then draw no glass of their own; a coloured row keeps its colour.
 */
val LocalInGroupCard = staticCompositionLocalOf { false }

/** Whether Battery Saver is on; updates when it changes. */
@Composable
fun rememberPowerSaveMode(): Boolean {
    val context = LocalContext.current
    val power = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var saving by remember(power) { mutableStateOf(power?.isPowerSaveMode == true) }
    DisposableEffect(context, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                saving = power?.isPowerSaveMode == true
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        onDispose { context.unregisterReceiver(receiver) }
    }
    return saving
}
