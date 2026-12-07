package id.haho.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Material's outlined text field in Liquid Glass UI's input shape: its pill ends (`rounded-full`,
 * 24 dp radius here so a tall or multi-line field keeps soft corners), typed text in medium weight
 * (`font-medium`; the placeholder stays at full contrast, not the library's 50%, to keep WCAG AA), and the
 * shake of a value that fails its check (INPUT_SHAKE: translateX 0, -2, 2, -2, 2, 0 dp over 200 ms
 * on motion's easeIn). The outline is `outline` (3:1); the label and supporting text follow Material.
 */
@Composable
fun HahoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
) {
    // INPUT_SHAKE: steps of translateX (px = dp) in 200 ms, each on cubic-bezier(.42,0,1,1). Reduced motion: none.
    val motion = HahoTheme.motion
    val shake = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError && !motion.reduced) {
            val ease = CubicBezierEasing(0.42f, 0f, 1f, 1f)
            shake.animateTo(
                0f,
                keyframes {
                    durationMillis = 200
                    0f at 0 using ease
                    -2f at 40 using ease
                    2f at 80 using ease
                    -2f at 120 using ease
                    2f at 160 using ease
                    0f at 200
                },
            )
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.copy(fontWeight = FontWeight.Medium),
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        shape = RoundedCornerShape(24.dp),
    )
}
