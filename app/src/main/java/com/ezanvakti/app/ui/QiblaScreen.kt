package com.ezanvakti.app.ui

import android.Manifest
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ezanvakti.app.R
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    viewModel: QiblaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Permission Launcher
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.requestLocation()
        }
    }

    LaunchedEffect(Unit) {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.requestLocation()
        } else {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.startListening()
                if (androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    viewModel.requestLocation()
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.stopListening()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopListening()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.qibla_compass_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.qibla_hold_flat),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        QiblaCompass(
            compassDegree = state.compassDegree,
            qiblaDegree = state.qiblaDegree,
            isAligned = state.isAligned
        )

        Spacer(modifier = Modifier.weight(1f))

        // Info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (state.isLocationBased) Icons.Default.LocationOn else Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (state.isLocationBased) stringResource(R.string.live_location_active) else stringResource(R.string.city_based_backup),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = stringResource(R.string.calculated_city_format, state.currentCity),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.latitude != null && state.longitude != null) {
                        Text(
                            text = String.format("%.2f° N, %.2f° E", state.latitude, state.longitude),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QiblaCompass(
    compassDegree: Float,
    qiblaDegree: Float,
    isAligned: Boolean
) {
    // Animate rotations for smoothness
    val animatedCompassRotation by animateFloatAsState(
        targetValue = -compassDegree,
        animationSpec = tween(durationMillis = 300),
        label = "CompassRotation"
    )

    Box(
        modifier = Modifier
            .size(300.dp)
            .background(Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // The Rotating Rose
        val dirN = stringResource(R.string.direction_n)
        val dirE = stringResource(R.string.direction_e)
        val dirS = stringResource(R.string.direction_s)
        val dirW = stringResource(R.string.direction_w)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2

            // Draw outer circle
            drawContext.canvas.nativeCanvas.apply {
                rotate(animatedCompassRotation, center.x, center.y)
                
                // Draw Dial Marks
                val paint = Paint().apply {
                    color = Color.Gray.copy(alpha = 0.3f).toArgb()
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                
                for (i in 0 until 360 step 10) {
                    val angle = Math.toRadians(i.toDouble())
                    val outerX = center.x + radius * sin(angle).toFloat()
                    val outerY = center.y - radius * cos(angle).toFloat()
                    val innerX = center.x + (radius - 20) * sin(angle).toFloat()
                    val innerY = center.y - (radius - 20) * cos(angle).toFloat()
                    
                    drawLine(innerX, innerY, outerX, outerY, paint)
                }
                
                // Draw Cardinal Points
                val textPaint = Paint().apply {
                    color = Color.Gray.toArgb()
                    textSize = 40f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                
                drawText(dirN, center.x, center.y - radius + 60, textPaint.apply { color = Color.Red.toArgb() })
                drawText(dirE, center.x + radius - 60, center.y + 15, textPaint.apply { color = Color.Gray.toArgb() })
                drawText(dirS, center.x, center.y + radius - 40, textPaint)
                drawText(dirW, center.x - radius + 60, center.y + 15, textPaint)
            }
        }

        // Qibla Indicator (Original Icon on the Rim)
        Image(
            painter = painterResource(id = R.drawable.ic_kaaba),
            contentDescription = "Kaaba",
            modifier = Modifier
                .size(40.dp)
                .rotate(animatedCompassRotation + qiblaDegree)
                .offset(y = (-110).dp)
        )

        // Center static indicator & Degree Display
        val centerGlowColor by animateColorAsState(
            targetValue = if (isAligned) Color(0xFF4CAF50).copy(alpha = 0.2f) else Color.Transparent,
            animationSpec = tween(500),
            label = "CenterGlow"
        )

        Box(
            modifier = Modifier
                .size(100.dp)
                .background(centerGlowColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${compassDegree.toInt()}°",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isAligned) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(getDirectionResId(compassDegree)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        // Needle/Arrow pointing up (Device Forward)
        Canvas(modifier = Modifier.size(20.dp).align(Alignment.TopCenter)) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width / 2, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, Color.Red)
        }
    }
}

private fun getDirectionResId(degree: Float): Int {
    return when (degree) {
        in 337.5..360.0, in 0.0..22.5 -> R.string.direction_n
        in 22.5..67.5 -> R.string.direction_ne
        in 67.5..112.5 -> R.string.direction_e
        in 112.5..157.5 -> R.string.direction_se
        in 157.5..202.5 -> R.string.direction_s
        in 202.5..247.5 -> R.string.direction_sw
        in 247.5..292.5 -> R.string.direction_w
        in 292.5..337.5 -> R.string.direction_nw
        else -> R.string.direction_n
    }
}
