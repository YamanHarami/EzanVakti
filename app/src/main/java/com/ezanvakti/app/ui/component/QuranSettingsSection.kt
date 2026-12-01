package com.ezanvakti.app.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.util.QuranConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranSettingsSection(
    selectedReciterId: String,
    onReciterSelected: (String) -> Unit,
    onDownloadFullQuran: () -> Unit,
    onScanFiles: () -> Unit,
    onClearLinks: () -> Unit,
    onLaunchFolderPicker: () -> Unit,
    fontSizeArabic: Int,
    fontSizeTranslation: Int,
    fontSizeTranscription: Int,
    downloadedVerseCount: Int,
    downloadedSuraTimingCount: Int,
    onFontSizeChanged: (String, Int) -> Unit
) {
    var reciterExpanded by remember { mutableStateOf(false) }
    val currentReciterName = QuranConstants.getReciterName(selectedReciterId)
    val context = LocalContext.current

    Column {
        Text(
            text = stringResource(R.string.quran_settings_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))

        FontSizeSlider(
            label = stringResource(R.string.arabic_font_size),
            value = fontSizeArabic,
            range = 18f..48f,
            onValueChange = { onFontSizeChanged(com.ezanvakti.app.util.AppConstants.PrefKeys.QURAN_ARABIC_FONT_SIZE, it) }
        )

        FontSizeSlider(
            label = stringResource(R.string.transcription_font_size),
            value = fontSizeTranscription,
            range = 10f..30f,
            onValueChange = { onFontSizeChanged(com.ezanvakti.app.util.AppConstants.PrefKeys.QURAN_TRANSCRIPTION_FONT_SIZE, it) }
        )

        FontSizeSlider(
            label = stringResource(R.string.translation_font_size),
            value = fontSizeTranslation,
            range = 10f..30f,
            onValueChange = { onFontSizeChanged(com.ezanvakti.app.util.AppConstants.PrefKeys.QURAN_TRANSLATION_FONT_SIZE, it) }
        )

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.audio_recitation_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))

        ExposedDropdownMenuBox(
            expanded = reciterExpanded,
            onExpandedChange = { reciterExpanded = !reciterExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = currentReciterName,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.audio_reciter_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reciterExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = reciterExpanded,
                onDismissRequest = { reciterExpanded = false }
            ) {
                QuranConstants.RECITERS.forEach { reciter ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(reciter.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    reciter.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            onReciterSelected(reciter.id)
                            reciterExpanded = false
                        },
                        trailingIcon = if (reciter.id == selectedReciterId) {
                            { Icon(Icons.Default.Check, contentDescription = null) }
                        } else null
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.offline_quran_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.offline_quran_desc),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val isAllDownloaded = downloadedVerseCount >= QuranConstants.TOTAL_VERSES
                val buttonText = when {
                    isAllDownloaded -> stringResource(R.string.download_all_done)
                    downloadedVerseCount > 0 -> stringResource(R.string.download_continue, downloadedVerseCount, QuranConstants.TOTAL_VERSES)
                    else -> stringResource(R.string.download_full_quran, currentReciterName)
                }
                
                Button(
                    onClick = onDownloadFullQuran,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isAllDownloaded,
                    colors = if (isAllDownloaded) 
                        ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.2f), contentColor = Color(0xFF4CAF50))
                        else ButtonDefaults.buttonColors()
                ) {
                    Text(buttonText)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onScanFiles,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.scan_files))
                    }
                    
                    OutlinedButton(
                        onClick = onClearLinks,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.clear_links))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                
                // Highlight Sync Status
                val isTimingSyncFinished = downloadedSuraTimingCount >= 114
                val timingStatusText = if (isTimingSyncFinished) stringResource(R.string.timing_sync_done)
                                       else stringResource(R.string.timing_sync_progress, downloadedSuraTimingCount)
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (!isTimingSyncFinished) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = timingStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isTimingSyncFinished) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onLaunchFolderPicker,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CFFD6).copy(alpha = 0.1f),
                        contentColor = Color(0xFF4CFFD6)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4CFFD6).copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.restore_downloads))
                }
                
                Text(
                    text = stringResource(R.string.restore_desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FontSizeSlider(
    label: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${value}sp",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
