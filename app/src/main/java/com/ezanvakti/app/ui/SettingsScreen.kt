package com.ezanvakti.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import com.ezanvakti.app.ui.component.*
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.util.AppConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onLaunchFolderPicker: () -> Unit,
    onNavigateToMap: () -> Unit
) {

    val uiState by viewModel.uiState.collectAsState()
    val countries by viewModel.countries.collectAsState()
    val cities by viewModel.cities.collectAsState()
    val districts by viewModel.districts.collectAsState()
    val scrollState = rememberScrollState()

    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopPreview()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // --- APP LOGO AND CREDITS ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(90.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.widget.ImageView(ctx).apply {
                                setImageResource(R.mipmap.ic_launcher)
                            }
                        },
                        modifier = Modifier.padding(12.dp).fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                val creditsLabel = if (com.ezanvakti.app.util.LanguageUtils.isGerman(uiState.appLanguage)) "Entwicklung & Design" else "Program & Tasarım"
                Text(text = creditsLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.5.sp)
                Text(text = "Celal Osmanbaş", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            }
        }

        // --- TANILAMA KONSOLU (DEBUG HUD) ---
        if (uiState.isDiagnosticRunning || uiState.diagnosticLogs.isNotEmpty()) {
            DiagnosticConsole(uiState.isDiagnosticRunning, uiState.diagnosticLogs)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // --- SİSTEM İZİNLERİ VE DURUM PANELİ ---
        PermissionStatusDashboard()
        Spacer(modifier = Modifier.height(24.dp))

        // --- GÖRÜNÜM (TEMA) ---
        ThemeSelectionSection(uiState.themeMode) { viewModel.onThemeSelected(it) }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // --- DİL SEÇİMİ ---
        LanguageSelectionSection(uiState.appLanguage) { viewModel.onLanguageChanged(it) }
        
        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        // --- LOKASYON SEÇİMİ ---
        LocationSettingsSection(
            selectedCountryName = uiState.selectedCountryName,
            selectedProvinceName = uiState.tempSelectedCityName,
            selectedDistrictName = uiState.selectedDistrictName,
            countries = countries,
            cities = cities,
            districts = districts,
            quickSearchQuery = uiState.quickSearchQuery,
            quickSearchResults = uiState.quickSearchResults,
            isSearchingQuickLocations = uiState.isSearchingQuickLocations,
            onQuickSearchQueryChanged = viewModel::onQuickSearchQueryChanged,
            onQuickLocationSelected = viewModel::onQuickLocationSelected,
            onCountrySelected = viewModel::onCountrySelected,
            onCitySelected = viewModel::onCitySelected,
            onDistrictSelected = viewModel::onDistrictSelected,
            onNavigateToMap = onNavigateToMap
        )


        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        // --- KURAN AYARLARI ---
        QuranSettingsSection(
            selectedReciterId = uiState.selectedReciterId,
            onReciterSelected = viewModel::onReciterSelected,
            onDownloadFullQuran = viewModel::downloadQuran,
            onScanFiles = viewModel::scanQuranFiles,
            onClearLinks = viewModel::clearQuranFiles,
            onLaunchFolderPicker = onLaunchFolderPicker,
            fontSizeArabic = uiState.quranFontSizeArabic,
            fontSizeTranslation = uiState.quranFontSizeTranslation,
            fontSizeTranscription = uiState.quranFontSizeTranscription,
            downloadedVerseCount = uiState.downloadedVerseCount,
            downloadedSuraTimingCount = uiState.downloadedSuraTimingCount,
            onFontSizeChanged = viewModel::onQuranFontSizeChanged
        )

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        // --- BİLDİRİM AYARLARI ---
        NotificationSettingsSection(
            selectedAlarmSound = uiState.selectedAlarmSound,
            notificationSettings = uiState.notificationSettings,
            reminderMinutes = uiState.reminderMinutes,
            onAlarmSoundSelected = viewModel::onAlarmSoundSelected,
            onNotificationToggle = viewModel::onNotificationToggle,
            onReminderMinutesChanged = viewModel::onReminderMinutesChanged
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        // --- WIDGET AYARLARI ---
        WidgetSettingsSection()

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        // --- GLOBAL TOGGLES (Sticky, AutoLocation) ---
        GlobalTogglesSection(
            notificationSettings = uiState.notificationSettings,
            isDiagnosticRunning = uiState.isDiagnosticRunning,
            onToggleSticky = viewModel::toggleStickyNotification,
            onToggleAutoLocation = viewModel::toggleAutoLocation,
            onRunDiagnostic = { viewModel.runLocationDiagnostic() }
        )

        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun DiagnosticConsole(isRunning: Boolean, logs: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("KONUM TANILAMA KONSOLU", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00FF00), fontWeight = FontWeight.Bold)
                if (isRunning) CircularProgressIndicator(modifier = Modifier.size(12.dp), color = Color(0xFF00FF00), strokeWidth = 2.dp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            logs.forEach { log ->
                Text(text = log, style = MaterialTheme.typography.bodySmall, color = if (log.contains("❌") || log.contains("💥")) Color.Red else if (log.contains("✅")) Color(0xFF00FF00) else Color.White)
            }
        }
    }
}

@Composable
fun ThemeSelectionSection(currentMode: String, onSelect: (String) -> Unit) {
    Text(text = stringResource(R.string.appearance_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            stringResource(R.string.theme_system) to AppConstants.Theme.SYSTEM,
            stringResource(R.string.theme_light) to AppConstants.Theme.LIGHT,
            stringResource(R.string.theme_dark) to AppConstants.Theme.DARK
        ).forEach { (label, mode) ->
            val isSelected = currentMode == mode
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(mode) },
                label = { Text(label) },
                leadingIcon = if (isSelected) { { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) } } else null
            )
        }
    }
}

@Composable
fun LanguageSelectionSection(currentLang: String, onSelect: (String) -> Unit) {
    Text(text = stringResource(R.string.language_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            stringResource(R.string.lang_system) to AppConstants.Language.SYSTEM,
            stringResource(R.string.lang_tr) to AppConstants.Language.TURKISH,
            stringResource(R.string.lang_de) to AppConstants.Language.GERMAN
        ).forEach { (label, lang) ->
            val isSelected = currentLang == lang
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(lang) },
                label = { Text(label) },
                leadingIcon = if (isSelected) { { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) } } else null
            )
        }
    }
}

@Composable
fun GlobalTogglesSection(
    notificationSettings: Map<String, Boolean>,
    isDiagnosticRunning: Boolean,
    onToggleSticky: () -> Unit,
    onToggleAutoLocation: () -> Unit,
    onRunDiagnostic: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Sticky Notification
    SettingsToggleRow(
        title = stringResource(R.string.sticky_notif_title),
        description = stringResource(R.string.sticky_notif_desc),
        checked = notificationSettings[AppConstants.PrefKeys.STICKY_NOTIFICATION] ?: false,
        onCheckedChange = { onToggleSticky() }
    )
    
    Spacer(modifier = Modifier.height(8.dp))
    
    // Auto Location
    SettingsToggleRow(
        title = stringResource(R.string.auto_location_title),
        description = stringResource(R.string.auto_location_desc),
        checked = notificationSettings[AppConstants.PrefKeys.AUTO_LOCATION] ?: false,
        onCheckedChange = { onToggleAutoLocation() }
    )

    if (notificationSettings[AppConstants.PrefKeys.AUTO_LOCATION] == true) {
        OutlinedButton(
            onClick = { onRunDiagnostic() },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = !isDiagnosticRunning,
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.scan_location_btn))
        }
    }
}

@Composable
fun SettingsToggleRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
