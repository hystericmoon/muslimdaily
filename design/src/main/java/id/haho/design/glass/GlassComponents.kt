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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.minimumInteractiveComponentSize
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
import id.haho.design.theme.HahoTheme

/**
 * A card: `surfaceContainerLow` by default. Glass (owner, 8 Dec 2026) where [cardGlassActive]: the
 * page background blurred under a [color] tint, with a rim ([glassCardSurface]); opaque with no rim on
 * the SOLID tier or with no backdrop. Pass [onClick] for a tappable card; it then scales slightly
 * while pressed.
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
    val fill = glassCardContainer(color)
    val glass = Modifier.glassCardSurface(shape, color)
    if (onClick == null) {
        Surface(
            modifier = modifier.then(glass),
            shape = shape,
            color = fill,
            contentColor = contentColor,
            content = content,
        )
    } else {
        val source = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.pressScale(source, pressed = 0.985f).then(glass),
            shape = shape,
            color = fill,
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

/**
 * Holds a 40 dp glass button inside its 48 dp touch area. Material's button grows its own layout to
 * 48 dp and centres the shape in it, so glass drawn by the button's modifier covered the whole 48 dp
 * and showed as a dark strip above and below the outline (owner, 9 Dec 2026). Here the outer box
 * keeps the 48 dp, the button inside is only as tall as its shape, and the glass fits the shape.
 * Taps in the 4 dp margins still reach the button (Compose widens small touch targets to 48 dp).
 */
@Composable
internal fun GlassButtonFrame(modifier: Modifier, button: @Composable () -> Unit) {
    Box(modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center, propagateMinConstraints = true) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) { button() }
    }
}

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
    GlassButtonFrame(modifier) { Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Filled, enabled),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        elevation = NoElevation,
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    ) }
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
    GlassButtonFrame(modifier) { FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Tonal, enabled),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        elevation = NoElevation,
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    ) }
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
    GlassButtonFrame(modifier) { OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = size.minHeight).glassButtonPress(source, shape).glassButtonSurface(shape, GlassButtonKind.Outlined, enabled, rim = false),
        enabled = enabled,
        shape = shape,
        colors = glassButtonColors(),
        border = glassOutlineBorder(enabled),
        contentPadding = contentPadding,
        interactionSource = source,
        content = { ProvideTextStyle(size.labelStyle) { content() } },
    ) }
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
    ) {
        // A sheet is its own window: cards inside it cannot sample the page background.
        androidx.compose.runtime.CompositionLocalProvider(LocalCardBackdrop provides null) { content() }
    }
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
    ) {
        // A sheet is its own window: cards inside it cannot sample the page background.
        androidx.compose.runtime.CompositionLocalProvider(LocalCardBackdrop provides null) { content() }
    }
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

/**
 * The 1 dp outline of an outlined glass button: `outline` at reduced alpha, soft but visible on
 * glass (owner, 9 Dec 2026: full `outline` read too dark). The label identifies the button, so the
 * edge is not the only cue (WCAG 1.4.11).
 */
@Composable
internal fun glassOutlineColor(enabled: Boolean): Color =
    MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) GlassOutlineAlpha else GlassOutlineAlpha * 0.4f)

internal const val GlassOutlineAlpha = 0.45f

@Composable
internal fun glassOutlineBorder(enabled: Boolean): BorderStroke = BorderStroke(1.dp, glassOutlineColor(enabled))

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
