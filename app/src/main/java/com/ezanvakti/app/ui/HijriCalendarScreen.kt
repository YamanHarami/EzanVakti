package com.ezanvakti.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ezanvakti.app.ui.component.MoonPhaseView
import com.ezanvakti.app.ui.component.WheelDatePicker
import com.ezanvakti.app.util.DateConverter
import java.time.LocalDate
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import androidx.compose.ui.platform.LocalContext
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HijriCalendarScreen(
    onBack: () -> Unit
) {
    val currentLocale = LocalContext.current.resources.configuration.locales[0]
    val isDe = currentLocale.language.lowercase().startsWith("de")
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val hijriData = remember(selectedDate, isDe) { DateConverter.toHijri(selectedDate, isDe) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.hijri_calendar_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(onClick = { selectedDate = LocalDate.now() }) {
                        Text(stringResource(R.string.today_caps), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            StarryBackground()
            
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Section: Moon and Hijri Date
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.2f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MoonPhaseView(
                            hijriDay = hijriData.day,
                            modifier = Modifier.size(180.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = stringResource(R.string.hijri_calendar_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = hijriData.fullDate,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = selectedDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, LocalContext.current.resources.configuration.locales[0]),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Interaction Section: Date Picker
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.date_selection),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        
                        WheelDatePicker(
                            initialDay = selectedDate.dayOfMonth,
                            initialMonth = selectedDate.monthValue,
                            initialYear = selectedDate.year,
                            onDateChanged = { d, m, y ->
                                val newDate = selectedDate
                                    .let { if (y != -1) it.withYear(y) else it }
                                    .let { if (m != -1) it.withMonth(m) else it }
                                    .let { if (d != -1) {
                                        val lastDay = it.lengthOfMonth()
                                        it.withDayOfMonth(d.coerceAtMost(lastDay))
                                    } else it }
                                selectedDate = newDate
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StarryBackground() {
    val starColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    Canvas(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val random = Random(42) // Constant seed for stable stars
        repeat(100) {
            drawCircle(
                color = starColor,
                radius = random.nextFloat() * 2.dp.toPx(),
                center = Offset(
                    random.nextFloat() * size.width,
                    random.nextFloat() * size.height
                )
            )
        }
        
        // Soft gradient glow from top
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    starColor.copy(alpha = 0.1f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height / 2
            )
        )
    }
}
