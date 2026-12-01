package com.ezanvakti.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReligiousInfoScreen(
    onNavigateToDays: () -> Unit,
    onNavigateToEsmaulHusna: () -> Unit,
    onNavigateToHijriCalendar: () -> Unit,
    onNavigateToImsakiye: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToZikirmatik: () -> Unit,
    onNavigateToMosques: () -> Unit,
    onNavigateToDualar: () -> Unit
) {

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.religious_info_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_days_title),
                    subtitle = stringResource(R.string.info_days_subtitle),
                    icon = Icons.Default.Brightness3,
                    iconColor = Color(0xFFFFD700), // Gold
                    onClick = onNavigateToDays
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_esma_title),
                    subtitle = stringResource(R.string.info_esma_subtitle),
                    icon = Icons.Default.Brightness3, 
                    iconColor = Color(0xFF4CFFD6), // Neon Mint
                    onClick = onNavigateToEsmaulHusna
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_calendar_title),
                    subtitle = stringResource(R.string.info_calendar_subtitle),
                    icon = Icons.Default.Event,
                    iconColor = Color(0xFF4CFFD6), // Neon Mint
                    onClick = onNavigateToHijriCalendar
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_imsakiye_title),
                    subtitle = stringResource(R.string.info_imsakiye_subtitle),
                    icon = Icons.Default.CalendarToday,
                    iconColor = Color(0xFFFF9800), // Orange
                    onClick = onNavigateToImsakiye
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_library_title),
                    subtitle = stringResource(R.string.info_library_subtitle),
                    icon = Icons.Default.MenuBook,
                    iconColor = Color(0xFF4CFFD6), // Neon Mint
                    onClick = onNavigateToLibrary
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_dualar_title),
                    subtitle = stringResource(R.string.info_dualar_subtitle),
                    icon = Icons.Default.MenuBook, // Or a better one if available
                    iconColor = Color(0xFFFFD700), // Gold
                    onClick = onNavigateToDualar
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_zikirmatik_title),
                    subtitle = stringResource(R.string.info_zikirmatik_subtitle),
                    icon = Icons.Default.AddCircleOutline,
                    iconColor = Color(0xFFFFEB3B), // Yellow
                    onClick = onNavigateToZikirmatik
                )
            }
            
            item {
                InfoActionCard(
                    title = stringResource(R.string.info_mosques_title),
                    subtitle = stringResource(R.string.info_mosques_subtitle),
                    icon = Icons.Default.Place,
                    iconColor = Color(0xFF00BCD4), // Cyan
                    onClick = onNavigateToMosques
                )
            }
            
            // Gelecekte eklenebilecek diğer kartlar için yer tutucular
            item {
               Text(
                   text = stringResource(R.string.info_coming_soon),
                   style = MaterialTheme.typography.labelSmall,
                   color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                   modifier = Modifier.padding(top = 12.dp, start = 4.dp)
               )
            }
        }
    }
}

@Composable
fun InfoActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            width = 0.5.dp, 
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = RoundedCornerShape(16.dp),
                color = iconColor.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}
