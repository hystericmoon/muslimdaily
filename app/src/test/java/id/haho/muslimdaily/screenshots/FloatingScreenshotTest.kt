package id.haho.muslimdaily.screenshots

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import id.haho.design.glass.DockDefaults
import id.haho.design.glass.GlassMenuItem
import id.haho.design.glass.GlassMenuPanel
import id.haho.design.glass.GlassTier
import id.haho.design.glass.GlassToastHost
import id.haho.design.glass.LiquidDock
import id.haho.design.glass.LiquidSegmented
import id.haho.design.glass.LocalDockInset
import id.haho.design.glass.LocalGlassBackdrop
import id.haho.design.glass.LocalGlassTier
import id.haho.design.glass.ToastDuration
import id.haho.design.glass.rememberGlassToastState
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.feature.duas.components.WaslSearchField
import id.haho.muslimdaily.feature.today.TodayActions
import id.haho.muslimdaily.feature.today.TodayPreviewData
import id.haho.muslimdaily.feature.today.TodayScreen
import id.haho.muslimdaily.navigation.dockItems
import kotlinx.coroutines.launch
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The floating pieces: toasts over Today (each tier forced, as Robolectric's sdk is not the device's),
 * the glass menu, the segmented switch and the expanded search bar.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "id-w400dp-h860dp-xhdpi")
class FloatingScreenshotTest {
    @Test fun toastLens() = captureVariants("360-toast-lens") { ToastScene(GlassTier.LENS, count = 1) }

    @Test fun toastBlur() = captureVariants("361-toast-blur") { ToastScene(GlassTier.BLUR, count = 1) }

    @Test fun toastSolid() = captureVariants("362-toast-solid") { ToastScene(GlassTier.SOLID, count = 1) }

    @Test fun toastStackedLens() = captureVariants("363-toast-stacked-lens") { ToastScene(GlassTier.LENS, count = 3) }

    @Test fun toastStackedSolid() = captureVariants("364-toast-stacked-solid") { ToastScene(GlassTier.SOLID, count = 3) }

    @Test fun menu() = captureVariants("365-glass-menu") { MenuScene() }

    @Test fun segmentedFirst() = captureVariants("366-segmented-first") { SegmentedScene(0) }

    @Test fun segmentedSecond() = captureVariants("367-segmented-second") { SegmentedScene(1) }

    @Test fun searchExpanded() = captureVariants("368-search-expanded") { SearchScene(expanded = true) }

    @Test fun searchIdle() = captureVariants("369-search-idle") { SearchScene(expanded = false) }
}

/** Today under the dock with [count] toasts on the deck (the newest says "Tersimpan" with an action). */
@Composable
internal fun ToastScene(tier: GlassTier, count: Int) {
    val backdrop = rememberLayerBackdrop()
    val toasts = rememberGlassToastState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val messages = listOf("Doa dihapus dari hafalan", "Lokasi diperbarui", "Ditambahkan ke hafalan")
        repeat(count) { i ->
            scope.launch {
                toasts.show(messages[i], if (i == count - 1) "Urungkan" else null, ToastDuration.Indefinite)
            }
        }
    }
    CompositionLocalProvider(LocalGlassTier provides tier) {
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalDockInset provides PaddingValues(bottom = DockDefaults.bottomCover(0.dp))) {
                Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                    TodayScreen(TodayPreviewData.ready(), TodayActions())
                }
            }
            CompositionLocalProvider(
                LocalGlassBackdrop provides backdrop,
                LocalDockInset provides PaddingValues(bottom = DockDefaults.bottomCover(0.dp)),
            ) {
                GlassToastHost(toasts, Modifier.align(Alignment.BottomCenter))
                LiquidDock(
                    items = dockItems(reviewDueCount = 0),
                    selectedIndex = 0,
                    onSelect = {},
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = DockDefaults.Gap),
                    haptics = false,
                )
            }
        }
    }
}

@Composable
internal fun MenuScene() {
    Box(Modifier.fillMaxSize()) {
        TodayScreen(TodayPreviewData.ready(), TodayActions())
        // Below the Today islands, so the menu covers no tappable card (ATF counts a covered card as a tiny target).
        GlassMenuPanel(Modifier.align(Alignment.BottomEnd).padding(bottom = 160.dp, end = 16.dp)) {
            GlassMenuItem(text = { Text("Bagikan sebagai gambar") }, onClick = {})
            GlassMenuItem(text = { Text("Bagikan sebagai PDF") }, onClick = {})
            GlassMenuItem(text = { Text("Laporkan kesalahan") }, onClick = {})
        }
    }
}

@Composable
internal fun SegmentedScene(index: Int) {
    val options = listOf("Rangkaian saya", "Semua doa")
    Column(Modifier.fillMaxSize().padding(HahoTheme.dimens.screenGutter)) {
        LiquidSegmented(options = options, selected = options[index], onSelect = {}, label = { it })
    }
}

@Composable
internal fun SearchScene(expanded: Boolean) {
    val focus = androidx.compose.runtime.remember { FocusRequester() }
    LaunchedEffect(expanded) { if (expanded) runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().padding(HahoTheme.dimens.screenGutter)) {
        WaslSearchField(
            query = "",
            onQueryChange = {},
            label = "Cari doa",
            clearLabel = "Hapus",
            fieldModifier = Modifier.focusRequester(focus),
        )
    }
}
