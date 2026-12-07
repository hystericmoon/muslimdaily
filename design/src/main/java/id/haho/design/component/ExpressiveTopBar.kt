package id.haho.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import id.haho.design.R
import id.haho.design.glass.Glass
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.liftAboveDock
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme

/**
 * Top app bar of the 1.30.0 Expressive pass, the replacement for [HahoTopBar].
 *
 * By default a medium collapsing bar: a large title that shrinks on scroll, with an optional
 * [subtitle] line. With [compact] it is the small one-row `TopAppBar`, for reading views where the
 * text should keep the room. Transparent over the screen; it takes the glass chrome colour once
 * content scrolls under it. The title is a TalkBack heading. At 150 % text the subtitle is dropped
 * from the bar (the caller shows it in the body, as [ExpressiveScreen] does), because the collapsed
 * bar is too short for two lines.
 *
 * Material3 1.4.0 (our Compose BOM) marks `MediumFlexibleTopAppBar` and the subtitle `TopAppBar` as
 * internal, so this uses the public `MediumTopAppBar` / `TopAppBar` and puts the subtitle in the title
 * slot. When material3 makes the flexible bars public, swap the two calls here; callers do not change.
 *
 * Pass the same [scrollBehavior] to the bar and to `Modifier.nestedScroll(...)` on the screen. Use
 * [rememberExpressiveScrollBehavior] to make one that fits the bar kind.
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
    compact: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors = expressiveTopBarColors(),
    /** Replaces the back arrow, e.g. a close button for a screen that is closed rather than left. */
    navigationIcon: (@Composable () -> Unit)? = null,
) {
    val subtitleText = subtitle?.takeIf { !isLargeFontScale() }
    val titleContent: @Composable () -> Unit = {
        Column {
            Text(
                title,
                maxLines = if (compact || subtitleText != null) 1 else 2,
                overflow = TextOverflow.Ellipsis,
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
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.haho_ic_arrow_back), backContentDescription)
            }
        }
    }
    if (compact) {
        TopAppBar(
            title = titleContent,
            modifier = modifier,
            navigationIcon = navIcon,
            actions = actions,
            windowInsets = windowInsets,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    } else {
        MediumTopAppBar(
            title = titleContent,
            modifier = modifier,
            navigationIcon = navIcon,
            actions = actions,
            expandedHeight = if (subtitleText != null) TopAppBarDefaults.MediumAppBarExpandedHeight + 24.dp else TopAppBarDefaults.MediumAppBarExpandedHeight,
            windowInsets = windowInsets,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    }
}

/** Transparent bar that turns to the glass chrome colour once content scrolls under it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun expressiveTopBarColors(): TopAppBarColors = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Glass.colors.chrome,
)

/** The scroll behavior that goes with [ExpressiveTopBar]: collapses the medium bar, pins the compact one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberExpressiveScrollBehavior(compact: Boolean): TopAppBarScrollBehavior =
    if (compact) TopAppBarDefaults.pinnedScrollBehavior() else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

/**
 * Standard screen frame with the Expressive top bar: the same job as [HahoScreen] (readable width
 * on tablets, snackbar host, content above the dock) with an [ExpressiveTopBar]. Set [compact] for
 * a reading view. Put it inside a [id.haho.design.glass.GlassBackdrop].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = stringResource(R.string.haho_action_back),
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    subtitle: String? = null,
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val scrollBehavior = rememberExpressiveScrollBehavior(compact)
    val large = isLargeFontScale()
    var barPx by remember { mutableIntStateOf(0) }
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ExpressiveTopBar(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
                backContentDescription = backContentDescription,
                actions = actions,
                compact = compact,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            val lift = LocalDockInset.current.calculateBottomPadding()
            SnackbarHost(
                snackbarHostState,
                Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val extra = if (barPx == 0) lift.roundToPx() else 0
                    layout(placeable.width, placeable.height + extra) { placeable.place(0, 0) }
                },
            )
        },
        floatingActionButton = floatingActionButton,
        bottomBar = { Box(Modifier.liftAboveDock().onSizeChanged { barPx = it.height }) { bottomBar() } },
        contentWindowInsets = WindowInsets(0),
        containerColor = Color.Transparent,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = HahoTheme.dimens.maxContentWidth).fillMaxSize()) {
                if (subtitle != null && large) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = HahoTheme.dimens.screenGutter),
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
            }
        }
    }
}
