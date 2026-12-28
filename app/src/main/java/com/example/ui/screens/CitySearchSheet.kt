package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PakistanLocations
import com.example.domain.CityLocation
import com.example.domain.PakistanProvince
import com.example.ui.theme.ArcticWhite
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.NavyHairline
import com.example.ui.theme.NavyHairlineSubtle
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchSheet(
    query: String,
    searchResults: List<CityLocation>,
    savedLocations: List<CityLocation>,
    selectedCityId: String,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeProvince by remember { mutableStateOf<PakistanProvince?>(null) }

    val displayedCities = remember(query, searchResults, activeProvince) {
        when {
            query.isNotBlank() -> searchResults
            activeProvince != null -> PakistanLocations.byProvince(activeProvince!!)
            else -> PakistanLocations.ALL
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NavySurface,
        contentColor = ArcticWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pakistan Locations", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back), tint = SlateMuted)
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search any city or town in Pakistan...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CyanPrimary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = SlateMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPrimary,
                    unfocusedBorderColor = NavyHairline,
                    focusedContainerColor = NavySurfaceElevated,
                    unfocusedContainerColor = NavySurfaceElevated,
                    focusedTextColor = ArcticWhite,
                    unfocusedTextColor = ArcticWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("city_search_input")
            )

            Spacer(Modifier.height(10.dp))

            // Province filter chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = activeProvince == null,
                        onClick = { activeProvince = null },
                        label = { Text("All (${PakistanLocations.ALL.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPrimary
                        )
                    )
                }
                items(PakistanProvince.entries) { prov ->
                    FilterChip(
                        selected = activeProvince == prov,
                        onClick = { activeProvince = if (activeProvince == prov) null else prov },
                        label = { Text(prov.shortCode) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CyanPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (query.isBlank() && activeProvince == null && savedLocations.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.section_saved_cities),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(savedLocations, key = { "saved_${it.id}" }) { city ->
                        CityRowItem(
                            city = city,
                            isSelected = city.id == selectedCityId,
                            isSaved = true,
                            onClick = {
                                onSelectCity(city)
                                onDismiss()
                            }
                        )
                        HorizontalDivider(color = NavyHairlineSubtle)
                    }
                    item {
                        Text(
                            text = stringResource(R.string.section_provinces),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                        )
                    }
                }

                if (displayedCities.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.empty_search_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    items(displayedCities, key = { it.id }) { city ->
                        CityRowItem(
                            city = city,
                            isSelected = city.id == selectedCityId,
                            isSaved = savedLocations.any { it.id == city.id },
                            onClick = {
                                onSelectCity(city)
                                onDismiss()
                            }
                        )
                        HorizontalDivider(color = NavyHairlineSubtle)
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRowItem(
    city: CityLocation,
    isSelected: Boolean,
    isSaved: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) CyanPrimary.copy(alpha = 0.12f) else MidnightBg.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (isSelected || isSaved) CyanPrimary else SlateMuted,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) CyanPrimary else ArcticWhite
                    )
                )
                Text(
                    text = "${city.province.displayName}${city.elevationM?.let { " · ${it}m" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Text(
            text = "${String.format("%.2f", city.latitude)}°N ${String.format("%.2f", city.longitude)}°E",
            style = MaterialTheme.typography.labelSmall
        )
    }
}
