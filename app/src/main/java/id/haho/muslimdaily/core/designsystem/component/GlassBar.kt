package id.haho.muslimdaily.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.LocalGlassBackdrop
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.glassSurface

/**
 * A screen with one media bar at the bottom. The content fills the whole area and is told the bar's height
 * ([content]'s argument) to pad its end by, so text scrolls behind the bar and can still scroll clear of it.
 * [bar] draws a [GlassBarSurface]; null shows no bar (and no padding). The content is drawn into a
 * backdrop the bar samples (the bar is a sibling above it, so it never samples itself).
 */
@Composable
fun GlassBarHost(
    bar: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable (barHeight: Dp) -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    var barHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    Box(modifier) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            // The content must not see the bar's backdrop: it would sample itself.
            CompositionLocalProvider(LocalGlassBackdrop provides null) {
                content(if (bar == null) 0.dp else with(density) { barHeightPx.toDp() })
            }
        }
        if (bar != null) {
            // With the floating dock showing, the bar sits above it (and the bar height includes that lift).
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { barHeightPx = it.height }
                    .padding(bottom = LocalDockInset.current.calculateBottomPadding()),
            ) {
                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) { bar() }
            }
        }
    }
}

/**
 * The media bar's surface: full width, floating glass ([glassSurface]) over what scrolls behind it
 * (blur on Android 12 and newer, edge bending on 13 and newer, solid below or with Reduce transparency),
 * a light rim and no handle. [expanded] (a dock whose settings are open) is solid so sliders and lists
 * stay readable. [insets] pads the gesture bar and side cut-outs; leave it off where a tab bar below takes them.
 */
@Composable
fun GlassBarSurface(
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    insets: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Above the floating dock the system bar is already cleared; padding for it again would leave a gap.
    val aboveDock = LocalDockInset.current.calculateBottomPadding() > 0.dp
    Column(
        modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(0.dp), tier = if (expanded) GlassTier.SOLID else LocalGlassTier.current)
            .then(
                if (insets) {
                    Modifier
                        .then(if (aboveDock) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)))
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}
