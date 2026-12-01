package com.ezanvakti.app.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun WheelDatePicker(
    onDateChanged: (day: Int, month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
    initialDay: Int = 1,
    initialMonth: Int = 1,
    initialYear: Int = 2026
) {
    val locale = androidx.compose.ui.platform.LocalContext.current.resources.configuration.locales[0]
    val isDe = locale.language.lowercase().startsWith("de")
    val days = (1..31).toList()
    val months = if (isDe) {
        listOf(
            "Januar", "Februar", "März", "April", "Mai", "Juni",
            "Juli", "August", "September", "Oktober", "November", "Dezember"
        )
    } else {
        listOf(
            "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
            "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
        )
    }
    val years = (1900..2100).toList()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        WheelPicker(
            items = days,
            initialIndex = days.indexOf(initialDay).coerceAtLeast(0),
            onItemSelected = { day -> onDateChanged(day as Int, -1, -1) },
            modifier = Modifier.weight(1f),
            label = if (isDe) "Tag" else "Gün"
        )
        WheelPicker(
            items = months,
            initialIndex = initialMonth - 1,
            onItemSelected = { month -> onDateChanged(-1, months.indexOf(month as String) + 1, -1) },
            modifier = Modifier.weight(1.5f),
            label = if (isDe) "Monat" else "Ay"
        )
        WheelPicker(
            items = years,
            initialIndex = years.indexOf(initialYear).coerceAtLeast(0),
            onItemSelected = { year -> onDateChanged(-1, -1, year as Int) },
            modifier = Modifier.weight(1.2f),
            label = if (isDe) "Jahr" else "Yıl"
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelPicker(
    items: List<Any>,
    initialIndex: Int,
    onItemSelected: (Any) -> Unit,
    modifier: Modifier = Modifier,
    label: String = ""
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(initialIndex) {
        if (listState.firstVisibleItemIndex != initialIndex) {
            listState.animateScrollToItem(initialIndex)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { (scrollInProgress, index) ->
                if (!scrollInProgress && index < items.size) {
                    onItemSelected(items[index])
                }
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        Box(
            modifier = Modifier
                .height(120.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Selection highlight
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            ) {}

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(vertical = 40.dp),
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                itemsIndexed(items) { index, item ->
                    val isSelected = listState.firstVisibleItemIndex == index
                    Text(
                        text = item.toString(),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .height(24.dp)
                    )
                }
            }
        }
    }
}
