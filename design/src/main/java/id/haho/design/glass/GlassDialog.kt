package id.haho.design.glass

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import id.haho.design.R
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.launch

/*
 * GlassDialog of Liquid Glass UI (github.com/bilalgursen/liquid-glass, MIT, Copyright (c) 2026
 * Bilal Abdullah Gürşen): the values below are its glass-dialog.tsx and glass-card.tsx.
 */

/** How dark the page goes behind the dialog (DIM). */
private const val DialogDim = 0.3f

/** The pane's corners: the buttons' (24) grown by the space around them (14). */
val GlassDialogCorner = 38.dp

/** In: up from 92% on a spring (omega 16, zeta 0.6), while it fades up in 0.2 s ease-out. */
private const val EnterFromScale = 0.92f
private const val EnterStiffness = 256f
private const val EnterDamping = 0.6f
private const val FadeMillis = 200
private val CssEaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/**
 * Alert dialog, Liquid Glass UI's GlassDialog. On Android 13+ ([GlassTier.LENS]) the pane is its
 * clear glass ([LiquidGlassMaterial.Dialog]) over a still picture of the screen behind, which dims
 * to 30% and stays sharp. Elsewhere (BLUR, SOLID) the pane is the opaque `surfaceContainerLow`
 * with the rim, and the screen behind frosts as before.
 *
 * It opens by fading up while it grows from 92% on a spring, a little past its size and back;
 * it closes in a quarter of the time, sinking to 97% as it fades (the window's exit animation, so
 * every way of closing it gets it). Reduced motion: it only fades. Laid out as the library's
 * pane: title and text 22 dp in, the buttons 14 dp in, 48 dp tall, side by side in one width
 * (the main one trailing) or stacked when they do not fit (the main one on top).
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val lens = LocalGlassTier.current == GlassTier.LENS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    // The glass pictures the page as it is: it must not frost or step back under the dialog.
    if (!lens) TrackOverlay()
    val reduced = HahoTheme.motion.reduced
    val host = LocalView.current
    // Live: the glass re-pictures the page whenever it draws a new frame behind the dialog.
    val live = rememberLivePageSnapshot(host, enabled = lens)
    val snapshot = live.snapshot.value
    val ready = live.ready.value
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window, reduced) {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window?.setWindowAnimations(if (reduced) R.style.haho_GlassDialogWindowFade else R.style.haho_GlassDialogWindow)
            onDispose { }
        }
        val fade = remember { Animatable(0f) }
        val scale = remember { Animatable(if (reduced) 1f else EnterFromScale) }
        LaunchedEffect(ready) {
            if (!ready) return@LaunchedEffect
            launch { fade.animateTo(1f, tween(FadeMillis, easing = CssEaseOut)) }
            if (!reduced) scale.animateTo(1f, spring(dampingRatio = EnterDamping, stiffness = EnterStiffness))
        }
        val shape = RoundedCornerShape(GlassDialogCorner)
        val dark = HahoTheme.isDark
        val g = Glass.colors
        // One shader for the dialog's life; each new picture is swapped in.
        val painter = remember(snapshot != null) {
            val s = snapshot
            if (s != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { LiquidGlassPainter(s) }.onFailure { android.util.Log.w("LiquidGlass", "glass shader failed, opaque pane instead", it) }.getOrNull() else null
        }
        var paneOnScreen by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = fade.value }
                .background(Color.Black.copy(alpha = DialogDim))
                .pointerInput(onDismissRequest) { detectTapGestures { onDismissRequest() } }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .widthIn(max = 448.dp)
                    .fillMaxWidth()
                    .onGloballyPositioned { paneOnScreen = it.positionOnScreen() }
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    // A deeper shadow than a card's (0 28 70 / 16%), over the card's two soft layers.
                    .dropShadow(shape, Shadow(radius = 70.dp, color = Color.Black.copy(alpha = 0.16f), offset = DpOffset(0.dp, 28.dp)))
                    .dropShadow(shape, Shadow(radius = 36.dp, color = Color.Black.copy(alpha = 0.08f), offset = DpOffset(0.dp, 16.5.dp)))
                    .dropShadow(shape, Shadow(radius = 55.9.dp, color = Color.Black.copy(alpha = 0.08f), offset = DpOffset(0.dp, 26.4.dp)))
                    // Taps on the pane are not taps outside it.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .then(modifier),
            ) {
                val glass = if (painter != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawBehind {
                        // Read in the draw phase: a new picture redraws the pane without recomposing.
                        live.snapshot.value?.let { painter.update(it) }
                        with(painter) { drawGlass(LiquidGlassMaterial.Dialog, dark, GlassDialogCorner.toPx(), paneOnScreen, scale.value) }
                    }
                } else {
                    Modifier.background(g.sheet, shape).border(g.rimStroke(), shape)
                }
                Box(Modifier.matchParentSize().then(glass))
                GlassDialogBody(title, text, dismissButton, confirmButton)
            }
        }
    }
}

@Composable
private fun GlassDialogBody(
    title: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
    dismissButton: (@Composable () -> Unit)?,
    confirmButton: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    // Buttons inside the dialog sample nothing: they sit on the pane, not over the page.
    CompositionLocalProvider(LocalContentColor provides scheme.onSurface, LocalGlassBackdrop provides null, LocalCardBackdrop provides null) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 23.dp, bottom = 14.dp)) {
            if (title != null) {
                Box(Modifier.padding(horizontal = 8.dp).semantics { heading() }) {
                    ProvideTextStyle(type.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold), title)
                }
            }
            if (text != null) {
                if (title != null) Spacer(Modifier.height(6.dp))
                Box(Modifier.weight(1f, fill = false).padding(horizontal = 8.dp)) {
                    CompositionLocalProvider(LocalContentColor provides scheme.onSurfaceVariant) {
                        ProvideTextStyle(type.bodyMedium.copy(fontSize = 15.sp, lineHeight = 20.sp), text)
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            GlassDialogFooter(dismissButton, confirmButton)
        }
    }
}

/**
 * The answers: one fills the row; two sit side by side in one width, Cancel first and the main
 * one trailing, while both fit in half the row; otherwise they stack, the main one on top.
 * Every button is at least 48 dp tall, 10 dp apart.
 */
@Composable
private fun GlassDialogFooter(dismissButton: (@Composable () -> Unit)?, confirmButton: @Composable () -> Unit) {
    Layout(
        content = {
            if (dismissButton != null) Box(propagateMinConstraints = true) { dismissButton() }
            Box(propagateMinConstraints = true) { confirmButton() }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val gap = 10.dp.roundToPx()
        val minHeight = 48.dp.roundToPx()
        val width = constraints.maxWidth
        fun exactly(w: Int) = Constraints(minWidth = w, maxWidth = w, minHeight = minHeight)
        if (measurables.size == 1) {
            val p = measurables[0].measure(exactly(width))
            return@Layout layout(width, p.height) { p.placeRelative(0, 0) }
        }
        val half = (width - gap) / 2
        val sideBySide = measurables.all { it.maxIntrinsicWidth(minHeight) <= half }
        if (sideBySide) {
            val (cancel, main) = measurables.map { it.measure(exactly(half)) }
            val height = maxOf(cancel.height, main.height)
            layout(width, height) {
                cancel.placeRelative(0, 0)
                main.placeRelative(width - half, 0)
            }
        } else {
            val (cancel, main) = measurables.map { it.measure(exactly(width)) }
            layout(width, main.height + gap + cancel.height) {
                main.placeRelative(0, 0)
                cancel.placeRelative(0, main.height + gap)
            }
        }
    }
}
