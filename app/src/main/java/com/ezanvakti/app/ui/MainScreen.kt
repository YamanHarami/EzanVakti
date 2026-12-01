package com.ezanvakti.app.ui

import android.content.Context

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.ui.component.NextPrayerCard
import com.ezanvakti.app.ui.component.PrayerTimeRow
import com.ezanvakti.app.util.AppConstants
import com.ezanvakti.app.util.LanguageUtils
import com.ezanvakti.app.R
import com.ezanvakti.app.ui.util.UiEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiEvent.Navigate -> {
                    // Handled in MainActivity
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    val province = state.selectedProvinceName?.uppercase() ?: ""
                    val district = state.selectedDistrictName?.uppercase() ?: ""
                    val headerTitle = if (province.isNotEmpty() && district.isNotEmpty()) "$province / $district" 
                                     else if (district.isNotEmpty()) district 
                                     else stringResource(R.string.no_city_selected)
                    
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                actions = {
                    val icon = if (state.isDaytime) Icons.Filled.WbSunny 
                              else Icons.Filled.NightsStay
                    val color = if (state.isDaytime) Color(0xFFFFD700) else Color(0xFF4CFFD6)
                    
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
        ) {
            NextPrayerCard(
                prayerName = state.nextPrayerName,
                countdown = state.timeToNextPrayer
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.today_prayer_times),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            state.prayerTimes?.let { times ->
                val prayerList = listOf(
                    AppConstants.PrayerNames.IMSAK to times.imsak,
                    AppConstants.PrayerNames.GUNES to times.gunes,
                    AppConstants.PrayerNames.OGLE to times.ogle,
                    AppConstants.PrayerNames.IKINDI to times.ikindi,
                    AppConstants.PrayerNames.AKSAM to times.aksam,
                    AppConstants.PrayerNames.YATSI to times.yatsi
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(prayerList.size) { index ->
                        val (label, time) = prayerList[index]
                        val isNotifyEnabled = state.notificationSettings[label] ?: false
                        
                        PrayerTimeRow(
                            label = label,
                            time = time,
                            isActive = state.nextPrayerName == label,
                            notificationEnabled = isNotifyEnabled,
                            onNotificationToggle = { viewModel.onNotificationToggle(label, !isNotifyEnabled) }
                        )
                    }
                }
            } ?: run {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else if (state.isLoadingLocation) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 5.dp,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            Text(
                                text = stringResource(R.string.fetching_location), 
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = stringResource(R.string.waiting_for_sync),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (state.error != null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.LocationOff,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (state.selectedProvinceName != null) (state.error ?: stringResource(R.string.prayer_times_failed)) else stringResource(R.string.no_city_selected),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (state.selectedProvinceName != null) stringResource(R.string.check_internet_or_retry) else stringResource(R.string.select_city_to_view),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            val context = androidx.compose.ui.platform.LocalContext.current
                            val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                                androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
                            ) { results ->
                                if (results.values.all { it }) {
                                    viewModel.runLocationDiagnostic()
                                }
                            }

                            Button(
                                onClick = {
                                    val permissions = arrayOf(
                                        android.Manifest.permission.ACCESS_FINE_LOCATION,
                                        android.Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                    permissionLauncher.launch(permissions)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(androidx.compose.material.icons.Icons.Default.MyLocation, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.find_my_location))
                            }
                            
                            TextButton(
                                onClick = { viewModel.onCountrySelected("2", "Türkiye") },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Text(stringResource(R.string.select_from_list))
                            }
                        }
                    }
                }
            }
        }
    }
}



