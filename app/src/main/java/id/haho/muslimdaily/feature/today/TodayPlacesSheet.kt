package id.haho.muslimdaily.feature.today

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.haho.design.glass.GlassBottomSheet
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
    onDismiss: () -> Unit,
) {
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = HahoTheme.spacing.xl)) {
            Text(
                stringResource(R.string.today_places_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = HahoTheme.dimens.screenGutter, vertical = HahoTheme.spacing.sm)
                    .semantics { heading() },
            )
            Column(Modifier.selectableGroup()) {
                PlaceRow(
                    title = stringResource(R.string.today_places_gps),
                    subtitle = null,
                    icon = R.drawable.ic_my_location,
                    selected = gps,
                    onClick = { onUseGps(); onDismiss() },
                )
                places.forEach { choice ->
                    PlaceRow(
                        title = placeName(choice.place),
                        subtitle = choice.place.cityName,
                        icon = placeIcon(choice.place),
                        selected = choice.active,
                        onClick = { onSwitchPlace(choice.place.id); onDismiss() },
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = HahoTheme.spacing.xs))
            ListItem(
                headlineContent = { Text(stringResource(R.string.today_places_manage)) },
                leadingContent = { Icon(painterResource(R.drawable.ic_settings), null) },
                colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button, onClick = { onManage(); onDismiss() }),
            )
        }
    }
}

@Composable
private fun PlaceRow(title: String, subtitle: String?, icon: Int, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = { Icon(painterResource(icon), null) },
        trailingContent = if (selected) {
            { Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.colorScheme.primary) }
        } else null,
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    )
}
