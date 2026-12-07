package id.haho.design.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import id.haho.design.glass.glassFieldSurface
import id.haho.design.theme.HahoTheme

/** Error pill colours (glass-input.tsx:444-445): background and text, light then dark. */
private val ErrorPillBgLight = Color(0xFFCE2C3C).copy(alpha = 0x1F / 255f)
private val ErrorPillBgDark = Color(0xFFFF5C6C).copy(alpha = 0x29 / 255f)
private val ErrorPillTextLight = Color(0xFFA12D39)
private val ErrorPillTextDark = Color(0xFFFFA3AC)

/**
 * Liquid Glass UI's GlassInput (glass-input.tsx): a rounded glass field (tint 0.74, blur 3.5 dp, the
 * glass tiers of `glassFieldSurface`; fully round when one line tall, 24 dp corners when taller),
 * typed text in medium weight, and the shake of a value that fails its check (INPUT_SHAKE:
 * translateX 0, -2, 2, -2, 2, 0 dp over 200 ms on motion's easeIn). A failed value also shows its
 * [supportingText] as the library's error pill, which rises in on a spring (bounce 0.2, 0.2 s:
 * stiffness 685.4, ratio 0.8) and leaves by growing and fading. [label] sits above the field; the
 * hint ([placeholder]) is at full contrast, not the library's 50%, to keep WCAG AA.
 * Not in the library: the pill stays while the value is wrong (the library hides it after 2 s), the
 * field shows a 2 dp primary ring while focused and a 1.5 dp error ring while wrong, and there is
 * no clear droplet (the field has no clear callback).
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
    val scheme = MaterialTheme.colorScheme
    val dark = HahoTheme.isDark
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = if (singleLine) CircleShape else RoundedCornerShape(24.dp)
    val ring = when {
        isError -> Modifier.border(1.5.dp, scheme.error, shape)
        focused -> Modifier.border(2.dp, scheme.primary, shape)
        else -> Modifier
    }
    val rise = with(LocalDensity.current) { 20.dp.roundToPx() }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.copy(fontWeight = FontWeight.Medium, color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = source,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        decorationBox = { inner ->
            Column(Modifier.alpha(if (enabled) 1f else 0.4f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (label != null) {
                    CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
                        ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                            Box(Modifier.padding(horizontal = 16.dp)) { label() }
                        }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .glassFieldSurface(shape)
                        .then(ring)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (leadingIcon != null) {
                        CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { leadingIcon() }
                    }
                    Box(Modifier.weight(1f).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
                                ProvideTextStyle(textStyle) { placeholder() }
                            }
                        }
                        inner()
                    }
                    if (trailingIcon != null) {
                        CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) { trailingIcon() }
                    }
                }
                if (supportingText != null) {
                    val pillText = if (dark) ErrorPillTextDark else ErrorPillTextLight
                    val pillBg = if (dark) ErrorPillBgDark else ErrorPillBgLight
                    // Error pill in: from 20 dp below, scale .9, spring (685.4, 0.8). Out: up 20 dp, scale 1.4, 300 ms. Reduced motion: 150 ms fade.
                    val enter = if (motion.reduced) {
                        fadeIn(tween(150))
                    } else {
                        fadeIn(spring(0.8f, 685.4f)) + slideInVertically(spring(0.8f, 685.4f)) { rise } + scaleIn(spring(0.8f, 685.4f), 0.9f)
                    }
                    val exit = if (motion.reduced) {
                        fadeOut(tween(150))
                    } else {
                        fadeOut(tween(300)) + slideOutVertically(tween(300, easing = CubicBezierEasing(0f, 0f, 0.58f, 1f))) { -rise } + scaleOut(tween(300), 1.4f)
                    }
                    AnimatedVisibility(isError, enter = enter, exit = exit) {
                        Box(
                            Modifier
                                .padding(horizontal = 4.dp)
                                .glassFieldSurface(CircleShape)
                                .background(pillBg, CircleShape)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            CompositionLocalProvider(LocalContentColor provides pillText) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium.copy(letterSpacing = 0.02.em)) { supportingText() }
                            }
                        }
                    }
                    if (!isError) {
                        CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
                            ProvideTextStyle(MaterialTheme.typography.bodySmall) {
                                Box(Modifier.padding(horizontal = 16.dp)) { supportingText() }
                            }
                        }
                    }
                }
            }
        },
    )
}
