package vin.pam.closetly.feature.inspiration.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vin.pam.closetly.feature.inspiration.MyPostsViewModel
import vin.pam.closetly.feature.inspiration.PostFormViewModel
import vin.pam.closetly.feature.inspiration.ui.components.ConfirmDialog

/*
 * Destinations for post management. Like the other destinations they take a ViewModel plus
 * plain callbacks and never a NavController: the central graph owns navigation.
 */

/** Upload (postId == null in the route) or edit form. [onDone] runs after a successful save. */
@Composable
fun PostFormDestination(
    viewModel: PostFormViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.done) { if (state.done) onDone() }
    val picker = rememberPostImagePicker(onPicked = viewModel::onImagePicked, onError = viewModel::onImageError)

    Box(modifier.fillMaxSize()) {
        PostFormScreen(
            state = state, onBack = onBack,
            onTitleChange = viewModel::onTitleChange, onCaptionChange = viewModel::onCaptionChange,
            onTagQueryChange = viewModel::onTagQueryChange,
            onTagAdd = viewModel::onTagAdd, onTagRemove = viewModel::onTagRemove,
            onPickGallery = picker.openGallery, onPickCamera = picker.openCamera,
            onSubmit = viewModel::onSubmit,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** Detail of one own post. [onDeleted] runs once the post and its photo have been deleted. */
@Composable
fun MyPostDetailDestination(
    viewModel: MyPostsViewModel,
    postId: String,
    onBack: () -> Unit,
    onEdit: (postId: String) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(state.deletedPostId) {
        if (state.deletedPostId == postId) {
            viewModel.onDeleteHandled()
            onDeleted()
        }
    }
    Box(modifier.fillMaxSize()) {
        MyPostDetailScreen(
            post = state.postById(postId), isLoading = state.isLoading,
            onBack = onBack, onEditClick = onEdit, onDeleteClick = viewModel::onDeleteClick,
        )
        if (state.pendingDeleteId != null) {
            ConfirmDialog(
                title = "Hapus Post?",
                message = "Post ini akan dihapus dari komunitas beserta fotonya. Suka dan bookmark dari pengguna lain " +
                    "juga ikut hilang. Tindakan ini tidak bisa dibatalkan.",
                confirmLabel = "Hapus",
                onConfirm = viewModel::onConfirmDelete,
                onDismiss = viewModel::onDismissDelete,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}
