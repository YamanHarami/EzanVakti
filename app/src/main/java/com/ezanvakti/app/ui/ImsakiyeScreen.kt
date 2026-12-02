package com.ezanvakti.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezanvakti.app.R
import com.ezanvakti.app.data.local.entity.PrayerTimeEntity
import com.ezanvakti.app.util.AppConstants
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImsakiyeScreen(
    viewModel: ImsakiyeViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val locale = if (com.ezanvakti.app.util.LanguageUtils.isGerman(uiState.appLanguage)) Locale.GERMANY else Locale("tr")
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("dd MMM EEEE", locale) }
    val monthChipFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.imsakiye_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.district.isNotEmpty()) {
                            Text(
                                text = "${uiState.city} / ${uiState.district}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Month & Ramadan Filter Row
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = ImsakiyeViewModel.FILTER_RAMADAN) {
                    val isRamadanSelected = uiState.selectedFilter == ImsakiyeViewModel.FILTER_RAMADAN
                    FilterChip(
                        selected = isRamadanSelected,
                        onClick = { viewModel.selectFilter(ImsakiyeViewModel.FILTER_RAMADAN) },
                        label = {
                            Text(
                                text = stringResource(R.string.imsakiye_ramadan_tab),
                                fontWeight = if (isRamadanSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }

                items(uiState.availableMonths, key = { it }) { ymStr ->
                    val isSelected = uiState.selectedFilter == ymStr
                    val label = remember(ymStr, locale) {
                        try {
                            YearMonth.parse(ymStr).format(monthChipFormatter)
                        } catch (_: Exception) {
                            ymStr
                        }
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectFilter(ymStr) },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF4CFFD6))
                }
            } else if (uiState.weekSections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.imsakiye_ramadan_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    uiState.weekSections.forEachIndexed { sectionIndex, (weekNo, times) ->
                        item(key = "week_header_${uiState.selectedFilter}_$sectionIndex") {
                            Text(
                                text = stringResource(R.string.week_format, weekNo),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFF9800),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 8.dp)
                            )
                        }
                        items(times, key = { "${uiState.selectedFilter}_${it.date}" }) { prayerTime ->
                            val isToday = prayerTime.date == uiState.today
                            val date = LocalDate.parse(prayerTime.date)
                            val formattedDate = date.format(dateFormatter)

                            ImsakiyeItem(
                                prayerTime = prayerTime,
                                formattedDate = formattedDate,
                                isToday = isToday
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImsakiyeItem(
    prayerTime: PrayerTimeEntity,
    formattedDate: String,
    isToday: Boolean
) {
    val accentColor = Color(0xFF4CFFD6)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (isToday) androidx.compose.foundation.BorderStroke(1.dp, accentColor) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isToday) accentColor else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = prayerTime.hicriTarih,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TimeColumn(AppConstants.PrayerNames.IMSAK, prayerTime.imsak)
                TimeColumn(AppConstants.PrayerNames.GUNES, prayerTime.gunes)
                TimeColumn(AppConstants.PrayerNames.OGLE, prayerTime.ogle)
                TimeColumn(AppConstants.PrayerNames.IKINDI, prayerTime.ikindi)
                TimeColumn(AppConstants.PrayerNames.AKSAM, prayerTime.aksam)
                TimeColumn(AppConstants.PrayerNames.YATSI, prayerTime.yatsi)
            }
        }
    }
}

@Composable
fun TimeColumn(label: String, time: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(com.ezanvakti.app.util.LanguageUtils.getPrayerNameResId(label)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = time,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
