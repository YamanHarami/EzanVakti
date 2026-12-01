package com.ezanvakti.app.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.util.AppConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsSection(
    selectedAlarmSound: String,
    notificationSettings: Map<String, Boolean>,
    reminderMinutes: Int,
    onAlarmSoundSelected: (String) -> Unit,
    onNotificationToggle: (String, Boolean) -> Unit,
    onReminderMinutesChanged: (Int) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var alarmSoundExpanded by remember { mutableStateOf(false) }
    val alarmSoundOptions = remember(context) {
        listOf(
            "system" to null,
            "abdulkadir_sehitoglu_saba" to "Abdülkadir Şehitoğlu (Sabah - Saba)",
            "abdulkadir_sehitoglu_rast" to "Abdülkadir Şehitoğlu (Öğle - Rast)",
            "abdulkadir_sehitoglu_hicaz" to "Abdülkadir Şehitoğlu (İkindi - Hicaz)",
            "abdulkadir_sehitoglu_segah" to "Abdülkadir Şehitoğlu (Akşam - Segah)",
            "abdulkadir_sehitoglu_ussak" to "Abdülkadir Şehitoğlu (Yatsı - Uşşak)"
        ).filter { (id, _) ->
            id == "system" || context.resources.getIdentifier(id, "raw", context.packageName) != 0
        }
    }
    val defaultSoundLabel = stringResource(R.string.sound_default)
    val resolvedSoundOptions = alarmSoundOptions.map { (id, label) -> id to (label ?: defaultSoundLabel) }
    val currentAlarmSoundName = resolvedSoundOptions.find { it.first == selectedAlarmSound }?.second ?: defaultSoundLabel

    Column {
        Text(
            text = stringResource(R.string.settings_notifications),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))

        // --- Alarm Sesi Seçimi ---
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.settings_alarm_sound),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.settings_alarm_sound_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                ExposedDropdownMenuBox(
                    expanded = alarmSoundExpanded,
                    onExpandedChange = { alarmSoundExpanded = !alarmSoundExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = currentAlarmSoundName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = alarmSoundExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = alarmSoundExpanded,
                        onDismissRequest = { alarmSoundExpanded = false }
                    ) {
                        resolvedSoundOptions.forEach { sound ->
                            DropdownMenuItem(
                                text = { Text(sound.second) },
                                onClick = {
                                    onAlarmSoundSelected(sound.first)
                                    alarmSoundExpanded = false
                                },
                                trailingIcon = if (sound.first == selectedAlarmSound) {
                                    { Icon(Icons.Default.Check, contentDescription = null) }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        // --- Bildirim Tablosu ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.header_prayer), modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.header_on_time), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.header_before), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                }

                val prayers = AppConstants.PrayerNames.all()
                prayers.forEach { prayer ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(com.ezanvakti.app.util.LanguageUtils.getPrayerNameResId(prayer)), modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.bodyLarge)
                        
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (prayer != AppConstants.PrayerNames.GUNES) {
                                Switch(
                                    checked = notificationSettings[prayer] ?: false,
                                    onCheckedChange = { onNotificationToggle(prayer, it) },
                                    modifier = Modifier.scale(0.8f)
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            val reminderKey = "${prayer}${AppConstants.PrayerNames.REMINDER_SUFFIX}"
                            Switch(
                                checked = notificationSettings[reminderKey] ?: false,
                                onCheckedChange = { onNotificationToggle(reminderKey, it) },
                                modifier = Modifier.scale(0.8f)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Reminder Minutes Selector
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_reminder_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Slider(
                            value = reminderMinutes.toFloat(),
                            onValueChange = { onReminderMinutesChanged(it.toInt()) },
                            valueRange = 5f..120f,
                            steps = 22,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.minutes_format, reminderMinutes),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}
