package com.ezanvakti.app.ui.map

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ezanvakti.app.R
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.infowindow.InfoWindow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    autoFind: Boolean = false,
    onBack: () -> Unit,
    onLocationConfirmed: (Double, Double, String?, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val mosqueListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            viewModel.findMe()
        }
    }

    // Show errors in a Snackbar
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    // OSM Configuration
    Configuration.getInstance().userAgentValue = "EzanVakti-Android-App"

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            @Suppress("DEPRECATION")
            setBuiltInZoomControls(false)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(41.0082, 28.9784))
        }
    }

    // Cache Selection / User Marker Icon (High visibility Location Pin)
    val selectionIcon = remember {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            color = 0xFFD32F2F.toInt() // Strong Red
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val strokePaint = Paint().apply {
            color = Color.White.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }

        val path = android.graphics.Path()
        path.moveTo(size / 2f, size.toFloat())
        path.cubicTo(size * 0.1f, size * 0.6f, size * 0.1f, size * 0.1f, size / 2f, size * 0.1f)
        path.cubicTo(size * 0.9f, size * 0.1f, size * 0.9f, size * 0.6f, size / 2f, size.toFloat())
        path.close()

        canvas.drawPath(path, paint)
        canvas.drawPath(path, strokePaint)

        paint.color = Color.White.toArgb()
        canvas.drawCircle(size / 2f, size * 0.35f, size * 0.12f, paint)

        BitmapDrawable(context.resources, bitmap)
    }

    // Cache Mosque Icon (Normal & Highlighted)
    val mosqueIcon = remember { createMosqueDrawable(context, 0xFF2E7D32.toInt()) }
    val selectedMosqueIcon = remember { createMosqueDrawable(context, 0xFF00C853.toInt()) }

    // Request permission if needed and locate user on startup
    LaunchedEffect(Unit) {
        viewModel.setMosqueSearchEnabled(autoFind)
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.findMe()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Center on user location when first obtained
    var hasCenteredOnUser by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.userLat, uiState.userLon) {
        if (uiState.userLat != null && uiState.userLon != null && !hasCenteredOnUser) {
            hasCenteredOnUser = true
            mapView.controller.animateTo(GeoPoint(uiState.userLat!!, uiState.userLon!!))
            mapView.controller.setZoom(if (autoFind) 15.5 else 17.0)
        }
    }

    // In manual location selection mode (!autoFind), center when user taps a spot
    LaunchedEffect(uiState.selectedLat, uiState.selectedLon) {
        if (!autoFind) {
            uiState.selectedLat?.let { lat ->
                uiState.selectedLon?.let { lon ->
                    mapView.controller.animateTo(GeoPoint(lat, lon))
                    mapView.controller.setZoom(17.5)
                }
            }
        }
    }

    // Automatically frame the entire route when a new route is calculated
    LaunchedEffect(uiState.routeVersion) {
        if (uiState.routePoints.size >= 2) {
            mapView.post {
                try {
                    val bbox = BoundingBox.fromGeoPoints(uiState.routePoints)
                    mapView.zoomToBoundingBox(bbox, true, 140)
                } catch (_: Exception) {
                    mapView.controller.animateTo(uiState.routePoints.first())
                }
            }
        }
    }

    // Rebuild map overlays ONLY when relevant map data changes (prevents closing InfoWindows on unrelated state changes)
    LaunchedEffect(
        uiState.mosques,
        uiState.selectedMosqueId,
        uiState.routePoints,
        uiState.userLat,
        uiState.userLon,
        uiState.selectedLat,
        uiState.selectedLon,
        autoFind
    ) {
        InfoWindow.closeAllInfoWindowsOn(mapView)
        mapView.overlays.clear()

        // 1. Background Tap Receiver
        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                InfoWindow.closeAllInfoWindowsOn(mapView)
                if (!autoFind && p != null) {
                    viewModel.onLocationSelected(p.latitude, p.longitude, triggerMosqueSearch = false)
                }
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (autoFind && p != null) {
                    // Allow long-press in mosque discovery mode to search around a specific point
                    viewModel.onLocationSelected(p.latitude, p.longitude, triggerMosqueSearch = true)
                    return true
                }
                return false
            }
        })
        mapView.overlays.add(eventsOverlay)

        // 2. Route Polyline (casing + inner line for high contrast on street tiles)
        if (uiState.routePoints.size >= 2) {
            val borderLine = Polyline().apply {
                setPoints(uiState.routePoints)
                outlinePaint.color = 0xFF0D47A1.toInt()
                outlinePaint.strokeWidth = 16f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
            }
            val innerLine = Polyline().apply {
                setPoints(uiState.routePoints)
                outlinePaint.color = 0xFF42A5F5.toInt()
                outlinePaint.strokeWidth = 10f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.isAntiAlias = true
            }
            mapView.overlays.add(borderLine)
            mapView.overlays.add(innerLine)
        }

        // 3. User / Selected Pin Marker
        val pinLat = if (autoFind) (uiState.userLat ?: uiState.selectedLat) else uiState.selectedLat
        val pinLon = if (autoFind) (uiState.userLon ?: uiState.selectedLon) else uiState.selectedLon
        if (pinLat != null && pinLon != null) {
            val userMarker = Marker(mapView).apply {
                position = GeoPoint(pinLat, pinLon)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = selectionIcon
                title = context.getString(R.string.selected_location)
            }
            mapView.overlays.add(userMarker)
        }

        // 4. Mosque Markers (in discovery mode)
        if (autoFind) {
            uiState.mosques.forEachIndexed { index, mosque ->
                val isSelected = mosque.id == uiState.selectedMosqueId
                val mosqueName = mosque.displayName() ?: context.getString(R.string.unnamed_mosque)
                val marker = Marker(mapView).apply {
                    position = GeoPoint(mosque.latitude, mosque.longitude)
                    icon = if (isSelected) selectedMosqueIcon else mosqueIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = mosqueName
                    subDescription = mosque.formatDistance()
                    setOnMarkerClickListener { clickedMarker, _ ->
                        InfoWindow.closeAllInfoWindowsOn(mapView)
                        clickedMarker.showInfoWindow()
                        viewModel.selectMosque(mosque.id)
                        coroutineScope.launch {
                            mosqueListState.animateScrollToItem(index)
                        }
                        true
                    }
                }
                mapView.overlays.add(marker)
                if (isSelected) {
                    marker.showInfoWindow()
                }
            }
        }

        mapView.invalidate()
    }

    // Lifecycle management for MapView
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(if (autoFind) stringResource(R.string.top_bar_nearby_mosques) else stringResource(R.string.top_bar_select_location))
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Black,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    )
                )
                if (uiState.isLoading || uiState.isSearchingMosques || uiState.isRouting) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF4CAF50),
                        trackColor = Color.Black
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )

            // Transport Mode & "Search This Area" Controls (Top Center)
            if (autoFind) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeColor = Color(0xFF4CAF50)
                        IconButton(onClick = { viewModel.setTravelMode("walking") }) {
                            Icon(
                                Icons.Default.DirectionsWalk,
                                contentDescription = stringResource(R.string.walking),
                                tint = if (uiState.travelMode == "walking") modeColor else Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = { viewModel.setTravelMode("driving") }) {
                            Icon(
                                Icons.Default.DirectionsCar,
                                contentDescription = stringResource(R.string.driving),
                                tint = if (uiState.travelMode == "driving") modeColor else Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FilledTonalButton(
                        onClick = {
                            val center = mapView.mapCenter
                            viewModel.searchMosquesAt(center.latitude, center.longitude)
                        },
                        enabled = !uiState.isSearchingMosques,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.78f),
                            contentColor = Color(0xFF4CFFD6)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.search_this_area), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Dynamic Content Overlay (Bottom)
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                if (uiState.mosques.isNotEmpty() && autoFind) {
                    LazyRow(
                        state = mosqueListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            count = uiState.mosques.size,
                            key = { idx -> uiState.mosques[idx].id }
                        ) { index ->
                            val mosque = uiState.mosques[index]
                            val isSelected = mosque.id == uiState.selectedMosqueId
                            MosqueInfoCard(
                                mosque = mosque,
                                isSelected = isSelected,
                                isRouting = uiState.isRouting && isSelected,
                                onShowOnMap = {
                                    viewModel.selectMosque(mosque.id)
                                    mapView.controller.animateTo(GeoPoint(mosque.latitude, mosque.longitude))
                                    mapView.controller.setZoom(18.0)
                                },
                                onGetRoute = {
                                    viewModel.selectMosque(mosque.id)
                                    viewModel.fetchRoute(mosque.latitude, mosque.longitude)
                                },
                                onStartNavigation = {
                                    val modeParam = if (uiState.travelMode == "walking") "w" else "d"
                                    val gmmIntentUri = android.net.Uri.parse("google.navigation:q=${mosque.latitude},${mosque.longitude}&mode=$modeParam")
                                    val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, gmmIntentUri).apply {
                                        setPackage("com.google.android.apps.maps")
                                    }
                                    try {
                                        context.startActivity(mapIntent)
                                    } catch (_: Exception) {
                                        val webIntent = android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${mosque.latitude},${mosque.longitude}&travelmode=${if (uiState.travelMode == "walking") "walking" else "driving"}")
                                        )
                                        context.startActivity(webIntent)
                                    }
                                }
                            )
                        }
                    }
                }

                // Info and Confirmation Panel (Selection mode)
                if ((uiState.selectedLat != null || uiState.isLoading) && !autoFind) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.85f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (uiState.error != null) {
                                Text(text = uiState.error!!, color = Color.Red, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = uiState.selectedAddress ?: if (uiState.isLoading) stringResource(R.string.searching_location) else stringResource(R.string.getting_address),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Button(
                                    onClick = {
                                        onLocationConfirmed(
                                            uiState.selectedLat!!,
                                            uiState.selectedLon!!,
                                            uiState.geocodedCountry,
                                            uiState.geocodedCity,
                                            uiState.geocodedDistrict
                                        )
                                    },
                                    enabled = !uiState.isLoading && uiState.selectedLat != null,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    if (uiState.isLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                    } else {
                                        Text(stringResource(R.string.select_this_location))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine || hasCoarse) {
                        hasCenteredOnUser = false
                        viewModel.findMe()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.find_my_location))
            }

            // Error Snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (uiState.mosques.isNotEmpty() && autoFind) 136.dp else 24.dp)
            )
        }
    }
}

private fun createMosqueDrawable(context: android.content.Context, fillColor: Int): BitmapDrawable {
    val iconSize = 96
    val bitmap = Bitmap.createBitmap(iconSize, iconSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply {
        color = fillColor
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    val strokePaint = Paint().apply {
        color = Color.White.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 3f
        isAntiAlias = true
    }

    // 1. Minaret Left
    canvas.drawRect(iconSize * 0.15f, iconSize * 0.3f, iconSize * 0.25f, iconSize * 0.9f, paint)
    canvas.drawRect(iconSize * 0.15f, iconSize * 0.3f, iconSize * 0.25f, iconSize * 0.9f, strokePaint)

    // 2. Minaret Right
    canvas.drawRect(iconSize * 0.75f, iconSize * 0.3f, iconSize * 0.85f, iconSize * 0.9f, paint)
    canvas.drawRect(iconSize * 0.75f, iconSize * 0.3f, iconSize * 0.85f, iconSize * 0.9f, strokePaint)

    // 3. Building Base
    canvas.drawRect(iconSize * 0.25f, iconSize * 0.6f, iconSize * 0.75f, iconSize * 0.9f, paint)
    canvas.drawRect(iconSize * 0.25f, iconSize * 0.6f, iconSize * 0.75f, iconSize * 0.9f, strokePaint)

    // 4. Dome
    val domeRect = android.graphics.RectF(iconSize * 0.3f, iconSize * 0.35f, iconSize * 0.7f, iconSize * 0.75f)
    canvas.drawArc(domeRect, 180f, 180f, true, paint)
    canvas.drawArc(domeRect, 180f, 180f, true, strokePaint)

    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun MosqueInfoCard(
    mosque: MapElement,
    isSelected: Boolean,
    isRouting: Boolean,
    onShowOnMap: () -> Unit,
    onGetRoute: () -> Unit,
    onStartNavigation: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(300.dp)
            .height(118.dp)
            .clickable { onShowOnMap() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.92f)),
        border = if (isSelected) BorderStroke(1.5.dp, Color(0xFF4CAF50)) else BorderStroke(0.5.dp, Color.White.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = mosque.displayName() ?: stringResource(R.string.unnamed_mosque),
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) Color(0xFF4CFFD6) else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.distance_format_label, mosque.formatDistance()),
                style = MaterialTheme.typography.bodySmall,
                color = Color.LightGray
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onShowOnMap,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(R.string.show_on_map), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }

                OutlinedButton(
                    onClick = onGetRoute,
                    enabled = !isRouting,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isRouting) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF4CAF50))
                    } else {
                        Text(stringResource(R.string.route), style = MaterialTheme.typography.labelSmall, color = Color(0xFF4CAF50))
                    }
                }

                Button(
                    onClick = onStartNavigation,
                    modifier = Modifier.weight(1.2f),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.start_navigation), style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
