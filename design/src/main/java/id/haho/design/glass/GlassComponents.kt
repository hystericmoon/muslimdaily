package id.haho.design.glass

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.graphicsLayer
import id.haho.design.motion.lerpFloat
import id.haho.design.motion.rememberEnterMorph
import id.haho.design.theme.HahoTheme

/**
 * An opaque card: `surfaceContainerLow` by default, no rim. Pass [onClick] for a tappable card;
 * it then scales slightly while pressed.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (onClick == null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = color,
            contentColor = contentColor,
            content = content,
        )
    } else {
        val source = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.pressScale(source, pressed = 0.985f),
            shape = shape,
            color = color,
            contentColor = contentColor,
            interactionSource = source,
            content = content,
        )
    }
}

/**
 * Colours of a glass button: no container (the glass is drawn by [glassButtonSurface]) and
 * `onSurface` text, so contrast holds over the tint (GlassContrastTest).
 */
@Composable
internal fun glassButtonColors(): androidx.compose.material3.ButtonColors {
    val on = MaterialTheme.colorScheme.onSurface
    return ButtonDefaults.buttonColors(
        containerColor = Color.Transparent,
        contentColor = on,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = on.copy(alpha = 0.38f),
    )
}

internal val NoElevation @Composable get() = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)

/** Primary action: a glass button with the stronger `secondaryContainer` tint. */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: GlassButtonSize = GlassButtonSize.Md,
    contentPadding: PaddingValues = size.padding,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val shape = ButtonDefaults.shape
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Filled, enabled),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        elevation = NoElevation,
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    )
}

/** Secondary action: a glass button with a surface tint. */
@Composable
fun GlassTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: GlassButtonSize = GlassButtonSize.Md,
    contentPadding: PaddingValues = size.padding,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val shape = ButtonDefaults.shape
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Tonal, enabled),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        elevation = NoElevation,
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    )
}

/** Low-emphasis action: a light glass button with an outline. */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: GlassButtonSize = GlassButtonSize.Md,
    contentPadding: PaddingValues = size.padding,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val shape = ButtonDefaults.shape
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Outlined, enabled, rim = false),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        border = glassOutlineBorder(enabled),
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    )
}

/** Round primary button (play / pause, a main action): a glass icon button with the stronger tint. Size it with [modifier]. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.glassButtonPress(source, CircleShape).glassButtonSurface(CircleShape, GlassButtonKind.Filled, enabled),
        enabled = enabled,
        colors = glassIconButtonColors(),
        interactionSource = source,
        content = content,
    )
}

/**
 * Round low-emphasis icon button: a light glass circle with an outline. 48dp by default; give the icon
 * a content description (or none when a visible label names the action).
 */
@Composable
fun GlassOutlinedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    OutlinedIconButton(
        onClick = onClick,
        modifier = modifier.size(HahoTheme.dimens.minTouchTarget).glassButtonPress(source, CircleShape)
            .glassButtonSurface(CircleShape, GlassButtonKind.Outlined, enabled, rim = false),
        enabled = enabled,
        colors = glassIconButtonColors(),
        border = glassOutlineBorder(enabled),
        interactionSource = source,
        content = content,
    )
}

/**
 * An extended floating action button drawn as glass (the stronger tint). The label collapses (animated) when
 * [expanded] is false, e.g. while the list scrolls.
 */
@Composable
fun GlassExtendedFab(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
) {
    val source = remember { MutableInteractionSource() }
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier.glassButtonPress(source, ButtonDefaults.shape).glassButtonSurface(ButtonDefaults.shape, GlassButtonKind.Filled),
        expanded = expanded,
        shape = ButtonDefaults.shape,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        icon = icon,
        text = text,
        interactionSource = source,
    )
}

/** Marks the screen as one where Arabic is read; see [OverlayState.reading]. Call once at the top of it. */
@Composable
fun TrackReading() {
    val overlays = LocalOverlayState.current
    DisposableEffect(overlays) {
        overlays.reading++
        onDispose { overlays.reading-- }
    }
}

/** Registers an open overlay so the app behind it frosts. */
@Composable
fun TrackOverlay() {
    val overlays = LocalOverlayState.current
    DisposableEffect(overlays) {
        overlays.open++
        onDispose { overlays.open-- }
    }
}

/**
 * Bottom sheet: an opaque `surfaceContainerLow` container with the rim. Sheets live in their own
 * window and cannot sample the app, so the screen behind blurs while it is open (Android 12+) and dims.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    TrackOverlay()
    val g = Glass.colors
    val shape = MaterialTheme.shapes.extraLarge
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.border(g.rimStroke(), shape),
        sheetState = sheetState,
        shape = shape,
        containerColor = g.sheet,
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

/**
 * Bottom sheet in the Wasl look: a flat surface (no frost, no rim), for sheets whose rows sit in
 * [id.haho.design.component.SettingsListCard]s. The screen behind still dims and blurs like [GlassBottomSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaslBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    TrackOverlay()
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

/** Alert dialog: an opaque `surfaceContainerLow` container with the rim; the screen behind blurs while it is open (Android 12+). */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    TrackOverlay()
    val g = Glass.colors
    val shape = AlertDialogDefaults.shape
    // Enters with scale 0.92 to 1 and a fade, on the morph spring.
    val enter = rememberEnterMorph()
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier
            .graphicsLayer {
                val p = enter.progress
                val sc = lerpFloat(0.92f, 1f, p)
                scaleX = sc
                scaleY = sc
                alpha = p.coerceIn(0f, 1f)
            }
            .border(g.rimStroke(), shape),
        dismissButton = dismissButton,
        title = title,
        text = text,
        shape = shape,
        containerColor = g.sheet,
    )
}

/** Segmented buttons: the stock Material 3 colours (the selected segment is `secondaryContainer`). */
@Composable
fun glassSegmentedColors(): SegmentedButtonColors = SegmentedButtonDefaults.colors()

/**
 * A bar docked on the bottom navigation (or the screen edge where there is none): full width,
 * floating glass ([glassSurface]). For a screen's persistent controls, so they line
 * up with the menu instead of floating as a narrower card above it.
 *
 * The bar's fill runs edge to edge; its content keeps clear of side insets (a landscape navigation
 * bar, display cut-outs). [above] is an optional line over the buttons, e.g. a total or a hint.
 */
@Composable
fun DockedBar(
    modifier: Modifier = Modifier,
    above: (@Composable () -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val spacing = HahoTheme.spacing
    Row(
        modifier
            .fillMaxWidth()
            .glassSurface(RectangleShape)
            // Zero under the phone's bottom navigation (it consumes the inset); the gesture-bar
            // height on tablets, where the rail leaves the bottom edge free.
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (above == null) {
            content()
        } else {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                above()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun glassIconButtonColors(): androidx.compose.material3.IconButtonColors {
    val on = MaterialTheme.colorScheme.onSurface
    return IconButtonDefaults.iconButtonColors(
        containerColor = Color.Transparent,
        contentColor = on,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = on.copy(alpha = 0.38f),
    )
}

/** The 1 dp outline of an outlined glass button. */
@Composable
internal fun glassOutlineBorder(enabled: Boolean): BorderStroke {
    val outline = MaterialTheme.colorScheme.outline
    return BorderStroke(1.dp, if (enabled) outline else outline.copy(alpha = 0.38f))
}

/**
 * The glass circle for an icon in a top bar (back, close, settings, actions). A 48 dp touch target
 * holding a 40 dp glass circle; the icon uses `onSurface`. Give the icon a content description.
 */
@Composable
fun GlassTopBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = glassIconButtonColors(),
        interactionSource = source,
    ) {
        Box(
            Modifier.size(40.dp).glassButtonPress(source, CircleShape).glassButtonSurface(CircleShape, GlassButtonKind.Tonal, enabled),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/** Round secondary icon button (steppers): a glass circle with a surface tint. 48 dp by default. */
@Composable
fun GlassTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    androidx.compose.material3.FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(HahoTheme.dimens.minTouchTarget).glassButtonPress(source, CircleShape)
            .glassButtonSurface(CircleShape, GlassButtonKind.Tonal, enabled),
        enabled = enabled,
        colors = glassIconButtonColors(),
        interactionSource = source,
        content = content,
    )
}
