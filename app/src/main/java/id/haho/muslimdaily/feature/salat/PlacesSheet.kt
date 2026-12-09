package id.haho.muslimdaily.feature.salat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.haho.design.component.ListRow
import id.haho.design.component.SectionHeader
import id.haho.design.component.SettingsListCard
import id.haho.design.component.SwitchRow
import id.haho.design.glass.WaslBottomSheet
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.R
import id.haho.muslimdaily.data.db.SavedPlaceEntity
import id.haho.muslimdaily.feature.settings.location.placeIcon
import id.haho.muslimdaily.feature.settings.location.placeName

/** A saved place as the Today sheet lists it; [active] when it is the current location (never while on GPS). */
data class PlaceChoice(val place: SavedPlaceEntity, val active: Boolean)

/**
 * Opens from the location chip: GPS, each saved place and a way to manage them. One tap picks
 * and closes. GPS goes through [onUseGps] (permission prompt and fix, as in the location
 * settings); a place goes through [onSwitchPlace] (the same PlaceRepository.switchTo).
 */
@Composable
internal fun PlacesSheet(
    gps: Boolean,
    places: List<PlaceChoice>,
    onUseGps: () -> Unit,
    onSwitchPlace: (String) -> Unit,
    onManage: () -> Unit,
    travelMode: Boolean,
    onSetTravelMode: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    WaslBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = HahoTheme.spacing.xl)) {
            SectionHeader(stringResource(R.string.today_places_title), Modifier)
            SettingsListCard(Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter)) {
                Column(Modifier.selectableGroup()) {
                    PlaceRow(
                        title = stringResource(R.string.today_places_gps),
                        subtitle = null,
                        icon = R.drawable.ic_my_location,
                        selected = gps,
                        onClick = { onUseGps(); onDismiss() },
                    )
                    places.forEach { choice ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PlaceRow(
                            title = placeName(choice.place),
                            subtitle = choice.place.cityName,
                            icon = placeIcon(choice.place),
                            selected = choice.active,
                            onClick = { onSwitchPlace(choice.place.id); onDismiss() },
                        )
                    }
                }
                ListRow(
                    headline = stringResource(R.string.today_places_manage),
                    leading = { Icon(painterResource(R.drawable.ic_settings), null) },
                    modifier = Modifier.clickable(role = Role.Button, onClick = { onManage(); onDismiss() }),
                )
            }
            // Travel mode is its own card, not a row under a heavy line (owner, 9 Dec 2026).
            SettingsListCard(
                Modifier.fillMaxWidth().padding(horizontal = HahoTheme.dimens.screenGutter).padding(top = HahoTheme.spacing.md),
            ) {
                SwitchRow(
                    title = stringResource(R.string.settings_travel_mode),
                    summary = stringResource(R.string.settings_travel_mode_summary),
                    checked = travelMode,
                    onCheckedChange = onSetTravelMode,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun PlaceRow(title: String, subtitle: String?, icon: Int, selected: Boolean, onClick: () -> Unit) {
    ListRow(
        headline = title,
        supporting = subtitle,
        leading = { Icon(painterResource(icon), null) },
        trailing = if (selected) {
            { Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.colorScheme.primary) }
        } else null,
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    )
}
