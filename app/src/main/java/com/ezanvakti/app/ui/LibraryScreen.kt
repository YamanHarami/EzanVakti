package com.ezanvakti.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.ezanvakti.app.R
import coil.compose.AsyncImage
import com.ezanvakti.app.data.local.entity.BookEntity
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    preferencesManager: com.ezanvakti.app.util.PreferencesManager,
    onBack: () -> Unit,
    onNavigateToBook: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val treeUriStr by preferencesManager.storageTreeUri.collectAsState(initial = null)

    // Show error Snackbar if error exists in UI state
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    val categories = uiState.categories
    val pagerState = rememberPagerState(pageCount = { categories.size })

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.library_title),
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
            if (categories.isNotEmpty()) {
                // Fixed Tabs for Categories to spread across width
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFF4CFFD6),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                            color = Color(0xFF4CFFD6)
                        )
                    },
                    divider = {}
                ) {
                    categories.forEachIndexed { index, category ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            text = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Content Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.Top
                ) { pageIndex ->
                    val category = categories[pageIndex]
                    val categoryBooks = uiState.books.filter { it.category == category }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(categoryBooks) { book ->
                            LibraryGridItem(
                                book = book,
                                treeUriStr = treeUriStr,
                                isDownloading = uiState.isDownloading.contains(book.id),
                                onDownload = { viewModel.downloadBook(book.id) },
                                onRead = { onNavigateToBook(book.id) }
                            )
                        }
                    }
                }
            } else if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF4CFFD6))
                }
            } else if (uiState.books.isEmpty() && !uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.no_books_added),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun LibraryGridItem(
    book: BookEntity,
    treeUriStr: String?,
    isDownloading: Boolean,
    onDownload: () -> Unit,
    onRead: () -> Unit
) {
    // Generate thumbnail as fallback if cover is missing and book is downloaded
    val thumbnail = rememberPdfThumbnail(if (book.isDownloaded) book.localPath else null, if (book.isDownloaded) book.localUri else null, treeUriStr)
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { 
                if (book.isDownloaded) onRead() else onDownload() 
            },
        horizontalAlignment = Alignment.Start
    ) {
        // Book Cover
        Box(
            modifier = Modifier
                .aspectRatio(0.7f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = if (book.coverUrl?.contains("archive.org/services/img") == true && book.isDownloaded && thumbnail != null) {
                    // If book is downloaded and we have a local thumbnail, it might be better than a failing archive.org link
                    thumbnail
                } else if (book.coverUrl.isNullOrBlank() && book.isDownloaded) {
                    thumbnail
                } else {
                    book.coverUrl
                },
                contentDescription = book.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )

            // Download/Read Indicator Overlay
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.BottomEnd)
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Color(0xFF4CFFD6),
                        strokeWidth = 3.dp
                    )
                } else {
                    Surface(
                        color = (if (book.isDownloaded) Color(0xFF4CFFD6) else Color.Black).copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = if (book.isDownloaded) Icons.Default.MenuBook else Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.padding(6.dp).size(18.dp),
                            tint = if (book.isDownloaded) Color.Black else Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Book Info
        Text(
            text = book.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = book.author,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Renders the first page of a PDF file as a Bitmap for thumbnails.
 */
@Composable
fun rememberPdfThumbnail(path: String?, uriStr: String?, treeUriStr: String?): Bitmap? {
    var bitmap by remember(path, uriStr, treeUriStr) { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current
    
    LaunchedEffect(path, uriStr, treeUriStr) {
        if (path == null && uriStr == null) {
            bitmap = null
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            try {
                var pfd: ParcelFileDescriptor? = null
                
                if (path != null && java.io.File(path).exists()) {
                    pfd = ParcelFileDescriptor.open(java.io.File(path), ParcelFileDescriptor.MODE_READ_ONLY)
                } else if (uriStr != null) {
                    val uri = android.net.Uri.parse(uriStr)
                    val treeUri = treeUriStr?.let { android.net.Uri.parse(it) }
                    
                    try {
                        if (treeUri != null) {
                            // Official Android standard for tree-bound access:
                            // Reconstruction via stable Document ID ensures permission inheritance.
                            val docId = android.provider.DocumentsContract.getDocumentId(uri)
                            val finalUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            pfd = context.contentResolver.openFileDescriptor(finalUri, "r")
                        } else {
                            pfd = context.contentResolver.openFileDescriptor(uri, "r")
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("Thumbnails", "Document ID access failed, trying direct: ${e.message}")
                        try {
                            pfd = context.contentResolver.openFileDescriptor(uri, "r")
                        } catch (e2: Exception) {
                            android.util.Log.e("Thumbnails", "All methods failed for: $uriStr")
                        }
                    }
                }

                pfd?.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        if (renderer.pageCount > 0) {
                            renderer.openPage(0).use { page ->
                                val b = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                                page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap = b
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("Thumbnails", "Failed to generate thumbnail: ${e.message}")
                bitmap = null
            }
        }
    }
    return bitmap
}
