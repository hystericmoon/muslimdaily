package id.haho.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import id.haho.design.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalCardBackdrop
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.LocalHeaderCover
import id.haho.design.glass.glassRim
import id.haho.design.glass.glassSurface
import id.haho.design.glass.Glass
import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.rememberGlassToastState
import id.haho.design.glass.liftAboveDock
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme

/**
 * Top app bar of the 1.30.0 Expressive pass, the app top bar.
 *
 * One row: back button, then the title ([MaterialTheme.typography] titleLarge, one line, shrunk to
 * fit rather than cut), then the actions. Every button in it is a glass circle
 * ([GlassTopBarIconButton]); callers put `GlassTopBarIconButton`s in [actions] and [navigationIcon].
 * There is no large title below the bar. Transparent over the screen; it takes the glass chrome
 * colour once content scrolls under it. The title is a TalkBack heading. An optional [subtitle]
 * goes under the title; at 150 % text it is dropped from the bar (the caller shows it in the body,
 * as [ExpressiveScreen] does), because the bar is too short for two lines.
 *
 * Material3 1.4.0 (our Compose BOM) marks the subtitle `TopAppBar` as internal, so the subtitle
 * goes in the title slot of the public `TopAppBar`.
 *
 * Pass the same [scrollBehavior] to the bar and to `Modifier.nestedScroll(...)` on the screen. Use
 * [rememberExpressiveScrollBehavior] to make one.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = stringResource(R.string.haho_action_back),
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = expressiveTopBarColors(),
    /** Replaces the back arrow, e.g. a close button for a screen that is closed rather than left. */
    navigationIcon: (@Composable () -> Unit)? = null,
) {
    val subtitleText = subtitle?.takeIf { !isLargeFontScale() }
    val titleContent: @Composable () -> Unit = {
        Column {
            val style = MaterialTheme.typography.titleLarge
            val color = LocalContentColor.current
            BasicText(
                text = title,
                style = style,
                color = ColorProducer { color },
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                modifier = Modifier.semantics { heading() },
            )
            if (subtitleText != null) {
                Text(
                    subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    val navIcon: @Composable () -> Unit = navigationIcon ?: {
        if (onBack != null) {
            GlassTopBarIconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.haho_ic_arrow_back), backContentDescription)
            }
        }
    }
    // The bar insets its slots 4dp and the 48dp touch box insets the 40dp glass circle 4dp more;
    // 8dp more puts the circle's edge on the 16dp screen gutter, in line with the cards below.
    val hasNav = navigationIcon != null || onBack != null
    TopAppBar(
        title = titleContent,
        modifier = modifier,
        navigationIcon = { if (hasNav) Box(Modifier.padding(start = HahoTheme.spacing.sm)) { navIcon() } },
        actions = { Row(Modifier.padding(end = HahoTheme.spacing.sm), content = actions) },
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}

/** Transparent bar that turns to the glass chrome colour once content scrolls under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun expressiveTopBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Glass.colors.chrome,
)

/** The scroll behavior that goes with [ExpressiveTopBar]: the bar stays pinned and takes the chrome colour on scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberExpressiveScrollBehavior(): TopAppBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

/**
 * Standard screen frame with the Expressive top bar: readable width
 * on tablets, snackbar host, content above the dock) with an [ExpressiveTopBar]. Put it inside a [id.haho.design.glass.GlassBackdrop].
 *
 * Glass header (owner, 8 Dec 2026): on the LENS and BLUR tiers with a page backdrop, the content
 * fills the whole screen and runs under the bar. The bar is a sibling drawn above, with a glass fill
 * (the page background plus the scrolling content, blurred) that fades in once content is under it.
 * The top-most scrolling list pads its start with `headerTop()` so its first item starts below the
 * bar. On the SOLID tier (or with no backdrop) nothing changes: the content sits below an opaque
 * bar that takes the chrome colour on scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = stringResource(R.string.haho_action_back),
    actions: @Composable RowScope.() -> Unit = {},
    toastState: GlassToastState = rememberGlassToastState(),
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    subtitle: String? = null,
    /**
     * A strip under the bar that shares the header's glass and bottom line (the Shalat tab's tool
     * row, owner 9 Dec 2026). It does not count in [headerTop]: it floats over the list's top. On the
     * SOLID tier it floats over the content on the chrome colour. Size it 0 tall while hidden.
     */
    headerBelow: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scrollBehavior = rememberExpressiveScrollBehavior()
    val large = isLargeFontScale()
    var barPx by remember { mutableIntStateOf(0) }
    val cardBackdrop = LocalCardBackdrop.current
    val glass = LocalGlassTier.current != GlassTier.SOLID && cardBackdrop != null
    val body: @Composable (PaddingValues, Boolean) -> Unit = { padding, subtitleInBody ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize()) {
                if (subtitle != null && large && subtitleInBody) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
            if (!glass && headerBelow != null) {
                Box(Modifier.align(Alignment.TopCenter).widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxWidth().zIndex(1f).background(Glass.colors.chrome)) {
                    headerBelow()
                }
            }
        }
    }
    if (!glass) {
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                ExpressiveTopBar(
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    backContentDescription = backContentDescription,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                )
            },
            // The floating dock covers the bottom edge: a bottom bar and the toasts sit above it.
            snackbarHost = { GlassToastHost(toastState, liftAboveDock = barPx == 0) },
            floatingActionButton = floatingActionButton,
            bottomBar = { Box(Modifier.liftAboveDock().onSizeChanged { barPx = it.height }) { bottomBar() } },
            contentWindowInsets = WindowInsets(0),
            containerColor = Color.Transparent,
        ) { padding -> body(padding, true) }
        return
    }

    // The scrolling content is recorded here; the header (a sibling above, never inside) samples it.
    val contentBackdrop = rememberLayerBackdrop()
    val headerBackdrop = rememberCombinedBackdrop(cardBackdrop!!, contentBackdrop)
    val density = LocalDensity.current
    var headerPx by remember { mutableIntStateOf(0) }
    val scrolled by remember { derivedStateOf { scrollBehavior.state.overlappedFraction > 0.01f } }
    val glassAlpha by animateFloatAsState(if (scrolled) 1f else 0f, tween(150), label = "headerGlass")
    val dark = HahoTheme.isDark
    Box(modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) {
        Box(Modifier.fillMaxSize().layerBackdrop(contentBackdrop)) {
            CompositionLocalProvider(LocalHeaderCover provides with(density) { headerPx.toDp() }) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { GlassToastHost(toastState, liftAboveDock = barPx == 0) },
                    floatingActionButton = floatingActionButton,
                    bottomBar = { Box(Modifier.liftAboveDock().onSizeChanged { barPx = it.height }) { bottomBar() } },
                    contentWindowInsets = WindowInsets(0),
                    containerColor = Color.Transparent,
                ) { padding -> body(padding, false) }
            }
        }
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = glassAlpha }
                    .glassSurface(RectangleShape, backdrop = headerBackdrop, elevation = 2.dp, rim = false),
            ) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(glassRim(dark)))
            }
            Column {
                Column(Modifier.onSizeChanged { headerPx = it.height }) {
                ExpressiveTopBar(
                    title = title,
                    subtitle = subtitle,
                    onBack = onBack,
                    backContentDescription = backContentDescription,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
                )
                if (subtitle != null && large) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    )
                }
                }
                headerBelow?.let { Box(Modifier.align(Alignment.CenterHorizontally).widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxWidth()) { it() } }
            }
        }
    }
}
