package com.ezanvakti.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import com.ezanvakti.app.data.local.entity.ZikirEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikirListScreen(
    viewModel: ZikirViewModel,
    onBack: () -> Unit,
    onNavigateToDetail: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val sdf = SimpleDateFormat("HH:mm:ss / dd.MM.yyyy", Locale.getDefault())
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.dhikr_list_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add), tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uiState.zikirs) { zikir ->
                ZikirListItem(
                    zikir = zikir,
                    dateStr = sdf.format(Date(zikir.lastUpdateTime)),
                    onClick = {
                        viewModel.selectZikir(zikir)
                        onNavigateToDetail()
                    }
                )
            }
        }

        if (showAddDialog) {
            AddZikirDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { name, pron, meaning, arabic, count ->
                    viewModel.addZikir(name, count, pron, meaning, arabic)
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun ZikirListItem(
    zikir: ZikirEntity,
    dateStr: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF2E7D32).copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = zikir.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.Transparent, CircleShape)
                    .border(1.5.dp, Color(0xFF2E7D32), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val safeTarget = zikir.targetCount.coerceAtLeast(1)
                    Text(
                        stringResource(R.string.lap_format, (zikir.totalCount / safeTarget) + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp
                    )
                    Text(
                        "${zikir.currentCount}/$safeTarget",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddZikirDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var pron by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var arabic by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        content = {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF333333) // Dark background from screenshot
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.add_new_dhikr),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
 
                    ZikirInputField(value = name, onValueChange = { name = it }, label = stringResource(R.string.dhikr_name_label))
                    ZikirInputField(value = pron, onValueChange = { pron = it }, label = stringResource(R.string.dhikr_pronunciation))
                    ZikirInputField(value = meaning, onValueChange = { meaning = it }, label = stringResource(R.string.dhikr_meaning))
                    ZikirInputField(value = arabic, onValueChange = { arabic = it }, label = stringResource(R.string.dhikr_arabic))
                    ZikirInputField(value = count, onValueChange = { count = it }, label = stringResource(R.string.dhikr_count_label), isNumber = true)

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            val parsedCount = count.toIntOrNull()?.coerceAtLeast(1)
                            if (name.isNotBlank() && parsedCount != null) {
                                onConfirm(name.trim(), pron.trim(), meaning.trim(), arabic.trim(), parsedCount)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                        shape = RoundedCornerShape(27.dp)
                    ) {
                        Text(stringResource(R.string.save), color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }
    )
}

@Composable
fun ZikirInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isNumber: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = Color.Gray, fontSize = 14.sp) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Gray,
            unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.5f),
            cursorColor = Color.White,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White
        ),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = if (isNumber) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Text
        )
    )
}
