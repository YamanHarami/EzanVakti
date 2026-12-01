package com.ezanvakti.app.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZikirDetailScreen(
    viewModel: ZikirViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val zikir = uiState.selectedZikir ?: return
    val context = LocalContext.current
    
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.dhikr_pronunciation),
        stringResource(R.string.dhikr_meaning),
        stringResource(R.string.dhikr_arabic)
    )
    
    var isVibrationEnabled by remember { mutableStateOf(true) }
    var isSoundEnabled by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.dhikrs_title), color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.Green)
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.Green)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color(0xFF333333))
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reset), color = Color.White) },
                                onClick = {
                                    showMenu = false
                                    showResetConfirm = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete), color = Color.Red) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color(0xFF0F1210)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dhikr Name Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFD54F), RoundedCornerShape(8.dp))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    zikir.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selectedTab == index) Color(0xFF2E7D32) else Color(0xFF1B5E20).copy(alpha = 0.3f),
                                RoundedCornerShape(4.dp)
                            )
                            .clickable { selectedTab = index }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            // Content Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2E7D32))
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = when(selectedTab) {
                            0 -> zikir.pronunciation.ifEmpty { zikir.meaning }
                            1 -> zikir.meaning
                            else -> zikir.arabic.ifEmpty { stringResource(R.string.no_arabic_text) }
                        },
                        color = Color.White,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            
            // Counter Section
            val safeTarget = zikir.targetCount.coerceAtLeast(1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                IconButton(onClick = { isSoundEnabled = !isSoundEnabled }) {
                    Icon(
                        if (isSoundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff, 
                        contentDescription = "Ses",
                        tint = if (isSoundEnabled) Color(0xFFFFD54F) else Color.Gray,
                        modifier = Modifier.size(32.dp)
                    )
                }
                
                // Circular Counter
                ZikirCircularCounter(
                    current = zikir.currentCount,
                    target = safeTarget,
                    round = (zikir.totalCount / safeTarget) + 1
                )
                
                IconButton(onClick = { isVibrationEnabled = !isVibrationEnabled }) {
                    Icon(
                        Icons.Default.Vibration, 
                        contentDescription = "Titreşim",
                        tint = if (isVibrationEnabled) Color(0xFFFFD54F) else Color.Gray,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // OKUDUM Button
            Button(
                onClick = {
                    viewModel.incrementCount()
                    if (isSoundEnabled) {
                        playClickSound()
                    }
                    if (isVibrationEnabled) {
                        triggerVibration(context)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD54F)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(stringResource(R.string.i_read), color = Color.Black, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showDeleteConfirm) {
            ZikirConfirmDialog(
                title = stringResource(R.string.delete_dhikr_title),
                message = stringResource(R.string.delete_dhikr_msg),
                confirmText = stringResource(R.string.delete),
                confirmColor = Color.Red,
                onDismiss = { showDeleteConfirm = false },
                onConfirm = {
                    viewModel.deleteZikir(zikir)
                    showDeleteConfirm = false
                    onBack()
                }
            )
        }

        if (showResetConfirm) {
            ZikirConfirmDialog(
                title = stringResource(R.string.reset),
                message = stringResource(R.string.reset_dhikr_msg),
                confirmText = stringResource(R.string.reset),
                confirmColor = Color(0xFFFFD54F),
                onDismiss = { showResetConfirm = false },
                onConfirm = {
                    viewModel.resetCount()
                    showResetConfirm = false
                }
            )
        }
    }
}

@Composable
fun ZikirConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = Color.LightGray) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = confirmColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = Color.White)
            }
        },
        containerColor = Color(0xFF333333),
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun ZikirCircularCounter(
    current: Int,
    target: Int,
    round: Int
) {
    Box(contentAlignment = Alignment.Center) {
        // Progress Arc
        Canvas(modifier = Modifier.size(160.dp)) {
            val safeTarget = target.coerceAtLeast(1)
            val progress = (current.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
            drawCircle(
                color = Color.Gray.copy(alpha = 0.3f),
                style = Stroke(width = 8.dp.toPx())
            )
            drawArc(
                color = Color(0xFFFFD54F),
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        
        // Counter Text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$current",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Divider(color = Color.White, modifier = Modifier.width(60.dp), thickness = 1.dp)
            Text(
                "$target",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
        
        // Round Indicator (Lap)
        Box(
            modifier = Modifier
                .offset(x = 80.dp)
                .size(44.dp)
                .background(Color(0xFF2C2C2C), CircleShape)
                .border(2.dp, Color(0xFFFFD54F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                String.format("%02d", round),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}

private fun playClickSound() {
    try {
        val toneGen = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 60)
        toneGen.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 35)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            toneGen.release()
        }, 100)
    } catch (_: Exception) {
    }
}

private fun triggerVibration(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager
        vm.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(50)
    }
}
