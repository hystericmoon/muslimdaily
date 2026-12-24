package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import id.haho.design.theme.HahoTheme

/** A short "pop" (scale up, settle back) each time [trigger] becomes true after the first frame. */
@Composable
fun Modifier.popOn(trigger: Boolean, peak: Float = 1.18f): Modifier {
    val motion = HahoTheme.motion
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(trigger) {
        if (first) {
            first = false
        } else if (trigger && !motion.reduced) {
            scale.animateTo(peak, tween(90))
            scale.animateTo(1f, motion.countTap())
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Rotates a chevron to point up when [expanded]. */
@Composable
fun Modifier.chevronRotation(expanded: Boolean): Modifier {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, HahoTheme.motion.layout(), label = "chevron")
    return graphicsLayer { rotationZ = angle }
}
