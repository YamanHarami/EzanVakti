package com.ezanvakti.app.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ezanvakti.app.R
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.DistrictDto
import com.ezanvakti.app.data.remote.LocationSearchResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSettingsSection(
    selectedCountryName: String?,
    selectedProvinceName: String?,
    selectedDistrictName: String?,
    countries: List<CountryDto>,
    cities: List<CityDto>,
    districts: List<DistrictDto>,
    quickSearchQuery: String = "",
    quickSearchResults: List<LocationSearchResult> = emptyList(),
    isSearchingQuickLocations: Boolean = false,
    onQuickSearchQueryChanged: (String) -> Unit = {},
    onQuickLocationSelected: (LocationSearchResult) -> Unit = {},
    onCountrySelected: (String, String) -> Unit,
    onCitySelected: (String, String) -> Unit,
    onDistrictSelected: (String, String) -> Unit,
    onNavigateToMap: () -> Unit
) {
    var countryExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }

    Column {
        Text(
            text = stringResource(R.string.location_settings_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 0. Tek Adımda Hızlı Şehir / İlçe Arama
        OutlinedTextField(
            value = quickSearchQuery,
            onValueChange = onQuickSearchQueryChanged,
            singleLine = true,
            label = { Text(stringResource(R.string.quick_location_search_label)) },
            placeholder = { Text(stringResource(R.string.quick_location_search_placeholder)) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null)
            },
            trailingIcon = {
                when {
                    isSearchingQuickLocations -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    quickSearchQuery.isNotEmpty() -> {
                        IconButton(onClick = { onQuickSearchQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (quickSearchQuery.trim().length >= 2 && !isSearchingQuickLocations) {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                )
            ) {
                if (quickSearchResults.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quick_location_no_results),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        quickSearchResults.take(8).forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onQuickLocationSelected(item) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.districtName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val sub = buildList {
                                        if (!item.provinceName.equals(item.districtName, ignoreCase = true)) {
                                            add(item.provinceName)
                                        }
                                        if (item.countryName.isNotBlank()) {
                                            add(item.countryName)
                                        }
                                    }.joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (idx < minOf(quickSearchResults.size, 8) - 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Ülke Seçimi
        ExposedDropdownMenuBox(
            expanded = countryExpanded,
            onExpandedChange = { countryExpanded = !countryExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedCountryName ?: stringResource(R.string.select_country_hint),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.country_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = countryExpanded,
                onDismissRequest = { countryExpanded = false }
            ) {
                countries.forEach { country ->
                    DropdownMenuItem(
                        text = { Text(country.name) },
                        onClick = {
                            onCountrySelected(country.id, country.name)
                            countryExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Şehir Seçimi
        val isCountrySelected = selectedCountryName != null
        ExposedDropdownMenuBox(
            expanded = cityExpanded && isCountrySelected,
            onExpandedChange = { if (isCountrySelected) cityExpanded = !cityExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedProvinceName ?: stringResource(R.string.select_city_hint),
                onValueChange = {},
                readOnly = true,
                enabled = isCountrySelected,
                label = { Text(stringResource(R.string.city_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = cityExpanded && isCountrySelected,
                onDismissRequest = { cityExpanded = false }
            ) {
                cities.forEach { city ->
                    DropdownMenuItem(
                        text = { Text(city.name) },
                        onClick = {
                            onCitySelected(city.id, city.name)
                            cityExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. İlçe Seçimi
        val isCitySelected = selectedProvinceName != null
        ExposedDropdownMenuBox(
            expanded = districtExpanded && isCitySelected,
            onExpandedChange = { if (isCitySelected) districtExpanded = !districtExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedDistrictName ?: stringResource(R.string.select_district_hint),
                onValueChange = {},
                readOnly = true,
                enabled = isCitySelected,
                label = { Text(stringResource(R.string.district_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = districtExpanded && isCitySelected,
                onDismissRequest = { districtExpanded = false }
            ) {
                districts.forEach { district ->
                    DropdownMenuItem(
                        text = { Text(district.name) },
                        onClick = {
                            onDistrictSelected(district.id, district.name)
                            districtExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = onNavigateToMap,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(
                imageVector = Icons.Default.Map,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.select_from_map))
        }
    }
}
