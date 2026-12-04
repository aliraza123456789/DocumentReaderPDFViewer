package com.pdf.alldocument.office.pdfreaderapp.presentation.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.AppTopBar
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ConfirmDeleteDialog
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.EmptyStateComposable
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.RenameDialog
import com.pdf.alldocument.office.pdfreaderapp.domain.model.DocumentItem
import com.pdf.alldocument.office.pdfreaderapp.presentation.home.DocumentList
import kotlinx.coroutines.flow.collectLatest

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel = hiltViewModel(),
    onNavigateToPdfViewer: (DocumentItem) -> Unit,
    onNavigateToOfficeViewer: (DocumentItem) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? android.app.Activity
    var documentToDelete by remember { mutableStateOf<DocumentItem?>(null) }
    var documentToRename by remember { mutableStateOf<DocumentItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.interstitialAdHelper.loadAd(context)
    }

    LaunchedEffect(viewModel) {
        viewModel.refresh()
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collectLatest { effect ->
            when (effect) {
                is FavoritesEffect.NavigateToPdfViewer -> {
                    val adKey = com.pdf.alldocument.office.pdfreaderapp.core.ads.AdMobManager.KEY_PDF_INTERNAL_INTER
                    if (activity != null) {
                        viewModel.interstitialAdHelper.showAd(
                            activity = activity,
                            adKey = adKey,
                            frequencyEveryClicks = 2,
                            onAdDismissed = { onNavigateToPdfViewer(effect.document) }
                        )
                    } else {
                        onNavigateToPdfViewer(effect.document)
                    }
                }
                is FavoritesEffect.NavigateToOfficeViewer -> {
                    val adKey = com.pdf.alldocument.office.pdfreaderapp.core.ads.AdMobManager.KEY_ALL_INTERNAL_INTER
                    if (activity != null) {
                        viewModel.interstitialAdHelper.showAd(
                            activity = activity,
                            adKey = adKey,
                            frequencyEveryClicks = 2,
                            onAdDismissed = { onNavigateToOfficeViewer(effect.document) }
                        )
                    } else {
                        onNavigateToOfficeViewer(effect.document)
                    }
                }
                is FavoritesEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is FavoritesEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            AppTopBar(title = "Favourites")
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading && state.documents.isEmpty() -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.errorMessage != null && state.documents.isEmpty() -> {
                    EmptyStateComposable(
                        icon = Icons.Filled.FavoriteBorder,
                        title = "Unable to load favourites",
                        subtitle = state.errorMessage ?: "Please try again",
                        modifier = Modifier.clickable(onClick = viewModel::refresh)
                    )
                }

                state.documents.isEmpty() -> {
                    EmptyStateComposable(
                        icon = Icons.Filled.FavoriteBorder,
                        title = "No favourites yet",
                        subtitle = "Open a document menu and tap Add to Favorites"
                    )
                }

                else -> {
                    DocumentList(
                        documents = state.documents,
                        isGridView = false,
                        onDocumentClick = viewModel::openDocument,
                        onFavoriteClick = viewModel::removeFavorite,
                        onDeleteClick = { documentToDelete = it },
                        onRenameClick = { documentToRename = it }
                    )
                }
            }
        }
    }

    documentToDelete?.let { document ->
        ConfirmDeleteDialog(
            fileName = document.name,
            onDismiss = { documentToDelete = null },
            onConfirm = {
                viewModel.deleteDocument(document)
                documentToDelete = null
            }
        )
    }

    documentToRename?.let { document ->
        RenameDialog(
            initialName = document.name.substringBeforeLast('.'),
            onDismiss = { documentToRename = null },
            onConfirm = { newName ->
                viewModel.renameDocument(document, newName)
                documentToRename = null
            }
        )
    }
}
