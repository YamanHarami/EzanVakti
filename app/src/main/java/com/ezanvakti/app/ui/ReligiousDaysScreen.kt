package com.ezanvakti.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.data.ReligiousDay
import com.ezanvakti.app.data.ReligiousDayProvider
import com.ezanvakti.app.util.ReligiousContentLocalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReligiousDaysScreen(
    appLanguage: String,
    onBack: () -> Unit
) {
    val availableYears = remember { ReligiousDayProvider.getAvailableYears() }
    var selectedYear by remember { mutableIntStateOf(LocalDate.now().year.coerceIn(availableYears.first(), availableYears.last())) }
    val days = remember(selectedYear, appLanguage) { 
        ReligiousDayProvider.getReligiousDays(selectedYear).map { 
            ReligiousContentLocalizer.localizeReligiousDay(it, appLanguage) 
        } 
    }
    val today = remember { LocalDate.now() }
    
    // Detail Sheet State
    var selectedDayForDetail by remember { mutableStateOf<ReligiousDay?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.religious_days_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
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
            // Year Selection Tabs
            ScrollableTabRow(
                selectedTabIndex = availableYears.indexOf(selectedYear),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                edgePadding = 16.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[availableYears.indexOf(selectedYear)]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                availableYears.forEach { year ->
                    Tab(
                        selected = selectedYear == year,
                        onClick = { selectedYear = year },
                        text = {
                            Text(
                                text = year.toString(),
                                fontWeight = if (selectedYear == year) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp).let { 
                    PaddingValues(it.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr), 
                    it.calculateTopPadding(), 
                    it.calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr), 
                    it.calculateBottomPadding() + 80.dp) 
                },
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(days, key = { it.name + it.date.toString() }) { day ->
                    val diff = ChronoUnit.DAYS.between(today, day.date)
                    val isPast = diff < 0
                    val isToday = diff == 0L
                    
                    ReligiousDayItem(
                        day = day,
                        daysDiff = diff,
                        isPast = isPast,
                        isToday = isToday,
                        onClick = {
                            selectedDayForDetail = day
                            showSheet = true
                        }
                    )
                }
            }
        }
        
        // Detail Bottom Sheet
        if (showSheet && selectedDayForDetail != null) {
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                com.ezanvakti.app.ui.component.ReligiousDayDetailContent(
                    day = selectedDayForDetail!!,
                    onClose = { showSheet = false }
                )
            }
        }
    }
}

@Composable
fun ReligiousDayItem(
    day: ReligiousDay,
    daysDiff: Long,
    isPast: Boolean,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val alpha = if (isPast) 0.5f else 1f
    val accentColor = if (isToday) MaterialTheme.colorScheme.primary else Color(0xFF4CFFD6)
    
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) 
                            else MaterialTheme.colorScheme.surface
        ),
        border = if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Left: Name and Description
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = day.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = day.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Hijri Date with Moon hint
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Brightness3,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = accentColor.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.hijri)}: ${day.hijriDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Right: Date and Counter
            Column(horizontalAlignment = Alignment.End) {
                val counterText = when {
                    isToday -> stringResource(R.string.today)
                    isPast -> stringResource(R.string.days_ago, kotlin.math.abs(daysDiff))
                    daysDiff == 1L -> stringResource(R.string.tomorrow)
                    else -> stringResource(R.string.days_left, daysDiff)
                }

                Surface(
                    color = if (isPast) Color.Gray.copy(alpha = 0.1f) else accentColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = counterText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPast) Color.Gray else accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = day.gregorianDate.replace(day.year.toString(), "").trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End
                )
            }
        }
    }
}
