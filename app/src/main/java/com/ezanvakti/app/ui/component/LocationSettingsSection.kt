package com.ezanvakti.app.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map

import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.data.remote.CityDto
import com.ezanvakti.app.data.remote.CountryDto
import com.ezanvakti.app.data.remote.DistrictDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSettingsSection(
    selectedCountryName: String?,
    selectedProvinceName: String?,
    selectedDistrictName: String?,
    countries: List<CountryDto>,
    cities: List<CityDto>,
    districts: List<DistrictDto>,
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
        Spacer(modifier = Modifier.height(16.dp))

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
            androidx.compose.material3.Icon(
                 imageVector = androidx.compose.material.icons.Icons.Default.Map,
                 contentDescription = null,
                 modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.select_from_map))
        }
    }
}
