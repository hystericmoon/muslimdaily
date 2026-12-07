package id.haho.design.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import id.haho.design.glass.GlassSlider
import id.haho.design.theme.HahoTheme

/**
 * A slider whose zero sits in the middle (exposure, warmth, a straighten angle): the track fills
 * in the accent from the centre to the thumb, with a tick at zero. 48dp tall.
 *
 * Accessibility: TalkBack reads [name] and [valueDescription] (say "plus 0.30", not "0.30"); the
 * volume keys call [onStep] with +1 / -1 while it has focus; [onReset] becomes a custom action
 * named [resetLabel], so there is always a non-drag way back to zero.
 *
 * @param valueRange symmetric around zero, e.g. -1f..1f.
 * @param steps as for Material's Slider; pick an odd count so zero is a stop.
 */
@Composable
fun CenterZeroSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    name: String,
    valueDescription: String,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -1f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onReset: (() -> Unit)? = null,
    resetLabel: String? = null,
) {
    // The glass slider draws the track (centre-filled, tick at zero) and the lens thumb; the
    // semantics (name, spoken value, reset action) and the volume keys stay here.
    GlassSlider(
        value = value,
        onValueChange = onValueChange,
        name = name,
        valueDescription = valueDescription,
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        centerZero = true,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HahoTheme.dimens.minTouchTarget)
            .onPreviewKeyEvent { e ->
                if (!enabled || e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.VolumeUp -> { onStep(1); true }
                    Key.VolumeDown -> { onStep(-1); true }
                    else -> false
                }
            }
            .semantics {
                if (onReset != null && resetLabel != null) {
                    customActions = listOf(CustomAccessibilityAction(resetLabel) { onReset(); true })
                }
            },
    )
}
