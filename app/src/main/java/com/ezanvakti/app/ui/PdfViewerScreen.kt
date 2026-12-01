package com.ezanvakti.app.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    bookId: String,
    viewModel: LibraryViewModel,
    preferencesManager: com.ezanvakti.app.util.PreferencesManager,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val book = remember(uiState.books, bookId) { uiState.books.find { it.id == bookId } }
    val context = androidx.compose.ui.platform.LocalContext.current
    val treeUriStr by preferencesManager.storageTreeUri.collectAsState(initial = null)
    
    val rendererMutex = remember { Mutex() }
    
    // Using produceState for safe renderer management
    val rendererState = produceState<PdfRenderer?>(initialValue = null, book, treeUriStr) {
        val file = book?.localPath?.let { java.io.File(it) }
        val uriStr = book?.localUri
        
        try {
            var pfd: ParcelFileDescriptor? = null
            
            if (file?.exists() == true) {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            } else if (!uriStr.isNullOrEmpty()) {
                val uri = android.net.Uri.parse(uriStr)
                val treeUri = treeUriStr?.let { android.net.Uri.parse(it) }
                
                try {
                    if (treeUri != null) {
                        // Official Android standard for robust tree-based access:
                        // 1. Extract the document ID (the stable unique identifier)
                        val docId = android.provider.DocumentsContract.getDocumentId(uri)
                        // 2. Re-build a fresh URI using the current tree context (refreshes permissions)
                        val finalUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        pfd = context.contentResolver.openFileDescriptor(finalUri, "r")
                    } else {
                        pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("PdfViewer", "Document ID access failed, trying fallback: ${e.message}")
                    try {
                        // Fallback: If it's a legacy or malformed URI, try to open it directly
                        pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    } catch (e2: Exception) {
                        android.util.Log.e("PdfViewer", "All access methods failed: ${e2.message}")
                    }
                }
            }

            if (pfd != null) {
                val renderer = PdfRenderer(pfd)
                value = renderer
                awaitDispose {
                    renderer.close()
                    pfd.close()
                }
            } else {
                value = null
            }
        } catch (e: Exception) {
            android.util.Log.e("PdfViewer", "Critical error opening PDF: ${e.message}", e)
            value = null
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = book?.title?.uppercase() ?: stringResource(R.string.reader_fallback),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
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
        val renderer = rendererState.value
        if (renderer == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (book?.isDownloaded == true) {
                    CircularProgressIndicator(color = Color(0xFF4CFFD6))
                } else {
                    Text(stringResource(R.string.file_not_found))
                }
            }
        } else {
            val listState = rememberLazyListState()
            val totalPages = renderer.pageCount
            
            // Zoom state
            var scale by remember { mutableFloatStateOf(1f) }

            Column(modifier = Modifier.padding(padding)) {
                // Page Indicator (Fixed, does not zoom)
                val currentVisiblePage = remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = stringResource(R.string.page_format, currentVisiblePage.value, totalPages),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(8.dp),
                        textAlign = TextAlign.Center,
                        color = Color(0xFF4CFFD6)
                    )
                }

                // Global Gesture Detector for Scale
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    scale = if (scale > 1f) 1f else 2f
                                }
                            )
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(totalPages) { pageIndex ->
                            PdfPageItem(renderer, pageIndex, rendererMutex, scale)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfPageItem(renderer: PdfRenderer, pageIndex: Int, mutex: Mutex, scale: Float) {
    val bitmapState = remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val scrollState = rememberScrollState()
    
    // Reset horizontal scroll when scale is 1
    LaunchedEffect(scale == 1f) {
        if (scale == 1f) scrollState.scrollTo(0)
    }

    DisposableEffect(pageIndex) {
        onDispose {
            bitmapState.value = null
        }
    }

    LaunchedEffect(pageIndex) {
        val renderedBitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            mutex.withLock {
                try {
                    renderer.openPage(pageIndex).use { page ->
                        val density = context.resources.displayMetrics.density
                        val screenWidthPx = (config.screenWidthDp * density * 1.5f).toInt().coerceIn(720, 2048)
                        val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.4f
                        val width = screenWidthPx
                        val height = (width * aspect).toInt().coerceAtLeast(1)

                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                        val canvas = android.graphics.Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.WHITE)

                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
        bitmapState.value = renderedBitmap
    }

    bitmapState.value?.let { bitmap ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
        ) {
            Surface(
                modifier = Modifier
                    .width(config.screenWidthDp.dp * scale)
                    .wrapContentHeight(),
                color = Color.White,
                shadowElevation = 4.dp,
                shape = RoundedCornerShape(4.dp)
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.page_desc, pageIndex + 1),
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    } ?: Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = Color(0xFF4CFFD6))
    }
}
