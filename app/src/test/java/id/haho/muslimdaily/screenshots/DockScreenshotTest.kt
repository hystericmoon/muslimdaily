package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.haho.design.glass.DockDefaults
import id.haho.design.glass.GlassTier
import id.haho.design.glass.LiquidDock
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.LocalGlassBackdrop
import id.haho.design.glass.LocalGlassTier
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import id.haho.muslimdaily.navigation.dockItems
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The floating dock over the real Today screen, as the app lays it out: the screen draws into the
 * backdrop, the dock floats above it and the list pads its end by what the dock covers. Doa is the
 * selected tab and Hafalan carries a review badge. Robolectric's sdk is not the device's, so each
 * tier is forced through [LocalGlassTier].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class DockScreenshotTest {
    @Test fun lens() = captureVariants("340-dock-lens") { DockScene(GlassTier.LENS) }

    @Test fun blur() = captureVariants("341-dock-blur") { DockScene(GlassTier.BLUR) }

    @Test fun solid() = captureVariants("342-dock-solid") { DockScene(GlassTier.SOLID) }
}

/** The app's shell in miniature: Today under a floating dock with Doa selected and 3 reviews due. */
@Composable
internal fun DockScene(tier: GlassTier, selectedIndex: Int = 1) {
    val backdrop = rememberLayerBackdrop()
    CompositionLocalProvider(LocalGlassTier provides tier) {
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalDockInset provides PaddingValues(bottom = DockDefaults.bottomCover(0.dp))) {
                Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                    TodayScreen(TodayPreviewData.ready(), TodayActions())
                }
            }
            CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                LiquidDock(
                    items = dockItems(reviewDueCount = 3),
                    selectedIndex = selectedIndex,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = DockDefaults.Gap),
                    haptics = false,
                )
            }
        }
    }
}
