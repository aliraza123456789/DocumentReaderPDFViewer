package com.pdf.alldocument.office.pdfreaderapp.presentation.viewer.pdf

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.pdf.alldocument.office.pdfreaderapp.core.util.ShareUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    filePath: String,
    title: String,
    lastReadPage: Int = 0,
    viewModel: PdfViewerViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val enterTime = remember { System.currentTimeMillis() }
    val coroutineScope = rememberCoroutineScope()
    var showJumpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(filePath) {
        // Only preload Reader Exit ad after user stays in the document for 4.5s and cooldown permits
        kotlinx.coroutines.delay(4500L)
        if (!viewModel.interstitialAdHelper.isWithinCooldown()) {
            viewModel.interstitialAdHelper.loadAd(
                context,
                com.pdf.alldocument.office.pdfreaderapp.core.ads.AdMobManager.getReaderExitInterstitialId(context)
            )
        }
    }

    val handleBack: () -> Unit = {
        val duration = System.currentTimeMillis() - enterTime
        if (activity != null) {
            viewModel.interstitialAdHelper.showReaderExitAd(activity, duration, onBack)
        } else {
            onBack()
        }
    }

    BackHandler(onBack = handleBack)

    LaunchedEffect(filePath) {
        viewModel.initialize(filePath, title, lastReadPage)
    }

    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = lastReadPage.coerceAtLeast(0))

    // Night mode color filter
    val nightModeTint = if (state.isNightMode) Color(0xFFD0D0D0) else Color.White

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.title.ifEmpty { title },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (state.totalPages > 0) {
                            Text(
                                text = "Page ${state.currentPage + 1} / ${state.totalPages}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleNightMode() }) {
                        Icon(
                            if (state.isNightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Night Mode"
                        )
                    }
                    if (state.totalPages > 1) {
                        IconButton(onClick = { showJumpDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Jump to Page")
                        }
                    }
                    IconButton(onClick = { ShareUtils.shareFile(context, filePath) }) {
                        Icon(Icons.Default.Share, contentDescription = "Share")
                    }
                    IconButton(onClick = { ShareUtils.printPdf(context, filePath, title) }) {
                        Icon(Icons.Default.Print, contentDescription = "Print")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(if (state.isNightMode) Color(0xFF121212) else Color(0xFFF2F4F7))
        ) {
            when {
                state.isLoading && state.pages.isEmpty() -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading document...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.errorMessage != null && state.pages.isEmpty() -> {
                    ViewerErrorView(
                        errorMessage = state.errorMessage ?: "Unable to open or read document",
                        onRetry = { viewModel.retryLoading() },
                        onUnlockPassword = {
                            viewModel.unlockWithPassword("")
                        },
                        onBack = onBack
                    )
                }
                else -> {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            count = state.pages.size,
                            key = { index -> "page_$index" }
                        ) { index ->
                            val page = state.pages.getOrNull(index)
                            if (page != null && page.cachedFilePath.isNotEmpty()) {
                                val imageFile = File(page.cachedFilePath)
                                if (imageFile.exists()) {
                                    ZoomablePageCard(
                                        imageFile = imageFile,
                                        index = index,
                                        nightModeTint = nightModeTint
                                    )
                                } else {
                                    PagePlaceholder(index)
                                }
                            } else {
                                PagePlaceholder(index)
                            }
                        }
                    }

                    // Track current page based on scroll
                    LaunchedEffect(lazyListState.firstVisibleItemIndex) {
                        viewModel.onPageChanged(lazyListState.firstVisibleItemIndex)
                    }
                }
            }
        }

        // Jump to Page Dialog
        if (showJumpDialog) {
            JumpToPageDialog(
                totalPages = state.totalPages,
                currentPage = state.currentPage + 1,
                onDismiss = { showJumpDialog = false },
                onConfirm = { pageNumber ->
                    showJumpDialog = false
                    val targetIndex = (pageNumber - 1).coerceIn(0, (state.totalPages - 1).coerceAtLeast(0))
                    viewModel.jumpToPage(targetIndex)
                    coroutineScope.launch {
                        lazyListState.scrollToItem(targetIndex)
                    }
                }
            )
        }

        // Password Protected Dialog
        if (state.isPasswordProtected) {
            EnterViewerPasswordDialog(
                errorMessage = state.passwordError,
                onDismiss = onBack,
                onUnlock = { pass -> viewModel.unlockWithPassword(pass) }
            )
        }
    }
}

@Composable
private fun ZoomablePageCard(
    imageFile: File,
    index: Int,
    nightModeTint: Color
) {
    val context = LocalContext.current
    var pageScale by remember { mutableFloatStateOf(1f) }
    var pageOffsetX by remember { mutableFloatStateOf(0f) }
    var pageOffsetY by remember { mutableFloatStateOf(0f) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = nightModeTint),
        shape = RoundedCornerShape(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (pageScale > 1.2f) {
                                pageScale = 1f
                                pageOffsetX = 0f
                                pageOffsetY = 0f
                            } else {
                                pageScale = 2.2f
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (pageScale * zoom).coerceIn(1.0f, 4.0f)
                        pageScale = newScale
                        if (newScale > 1.05f) {
                            pageOffsetX += pan.x
                            pageOffsetY += pan.y
                        } else {
                            pageOffsetX = 0f
                            pageOffsetY = 0f
                        }
                    }
                }
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageFile)
                    .crossfade(true)
                    .build(),
                contentDescription = "Page ${index + 1}",
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pageScale
                        scaleY = pageScale
                        translationX = pageOffsetX
                        translationY = pageOffsetY
                    },
                contentScale = ContentScale.FillWidth
            )
        }
    }
}

@Composable
private fun ViewerErrorView(
    errorMessage: String,
    onRetry: () -> Unit,
    onUnlockPassword: () -> Unit,
    onBack: () -> Unit
) {
    val isPasswordLikely = errorMessage.contains("password", ignoreCase = true) ||
            errorMessage.contains("encrypt", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (isPasswordLikely) Icons.Default.Lock else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isPasswordLikely) "Password Required" else "Unable to Open Document",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onBack) {
                Text("Go Back")
            }
            if (isPasswordLikely) {
                Button(onClick = onUnlockPassword) {
                    Text("Enter Password")
                }
            } else {
                Button(onClick = onRetry) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Try Again")
                }
            }
        }
    }
}

@Composable
private fun EnterViewerPasswordDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onUnlock: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Password Protected",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column {
                Text(
                    text = "This PDF document is encrypted. Enter the password to view its contents.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (isPasswordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                            Icon(
                                imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (isPasswordVisible) "Hide" else "Show"
                            )
                        }
                    },
                    isError = errorMessage != null
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUnlock(password) },
                enabled = password.isNotBlank()
            ) {
                Text("Open")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PagePlaceholder(index: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun JumpToPageDialog(
    totalPages: Int,
    currentPage: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var pageText by remember { mutableStateOf(currentPage.toString()) }
    val pageNumber = pageText.toIntOrNull()
    val isValid = pageNumber != null && pageNumber in 1..totalPages

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Jump to Page", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter page number (1 – $totalPages)")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { pageText = it.filter { c -> c.isDigit() } },
                    label = { Text("Page") },
                    singleLine = true,
                    isError = !isValid && pageText.isNotEmpty()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { pageNumber?.let { onConfirm(it) } },
                enabled = isValid
            ) {
                Text("Go")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
