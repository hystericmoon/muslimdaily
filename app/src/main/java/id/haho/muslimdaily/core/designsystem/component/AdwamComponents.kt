package id.haho.muslimdaily.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import id.haho.design.component.CheckRow
import id.haho.design.theme.HahoTheme
import androidx.compose.material3.MaterialTheme
import id.haho.design.glass.GlassToastState
import id.haho.design.glass.GlassTopBarIconButton
import id.haho.design.glass.LocalCardBackdrop
import id.haho.design.glass.LocalGlassBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import id.haho.design.glass.rememberGlassToastState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import id.haho.design.glass.GlassBadge
import id.haho.design.component.ExpressiveScreen
import id.haho.muslimdaily.R
import id.haho.muslimdaily.core.model.Tier

/**
 * [ExpressiveScreen] with Adwam's back label: the Material 3 Expressive frame (flexible top bar) used by
 * the Doa area.
 */
@Composable
fun AdwamExpressiveScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    toastState: GlassToastState = rememberGlassToastState(),
    floatingActionButton: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    subtitle: String? = null,
    content: @Composable () -> Unit,
) = ExpressiveScreen(
    title = title,
    modifier = modifier,
    onBack = onBack,
    backContentDescription = stringResource(R.string.action_back),
    actions = actions,
    toastState = toastState,
    floatingActionButton = floatingActionButton,
    bottomBar = bottomBar,
    subtitle = subtitle,
    content = content,
)

/** The shared [CheckRow] with Adwam's state labels ("Sudah dikerjakan" / "Belum dikerjakan"). */
@Composable
fun AdwamCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = HahoTheme.dimens.minTouchTarget,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit,
) = CheckRow(
    checked = checked,
    onCheckedChange = onCheckedChange,
    modifier = modifier,
    minHeight = minHeight,
    verticalAlignment = verticalAlignment,
    checkedDescription = stringResource(R.string.check_state_done),
    uncheckedDescription = stringResource(R.string.check_state_not_done),
    content = content,
)

@Composable
fun TierBadge(tier: Tier, modifier: Modifier = Modifier) {
    when (tier) {
        Tier.MUAKKADAH -> GlassBadge(
            text = stringResource(R.string.tier_muakkadah),
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = modifier,
        )
        Tier.GHAIRU_MUAKKADAH -> GlassBadge(
            text = stringResource(R.string.tier_ghairu),
            container = MaterialTheme.colorScheme.surfaceContainerHighest,
            content = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
    }
}

/**
 * The gear in the title bar of each tab root; it opens Settings. IconButton is a 48 dp target. In the page
 * there is no glass backdrop, so a glass button draws only its flat tint; the gear samples the page
 * background (the layer the glass cards use) and gets the blur and lit edge (owner, 9 Dec 2026).
 */
@Composable
fun SettingsGearButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalGlassBackdrop provides (LocalGlassBackdrop.current ?: LocalCardBackdrop.current)) {
        GlassTopBarIconButton(onClick = onClick, modifier = modifier) {
            Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.nav_settings))
        }
    }
}
