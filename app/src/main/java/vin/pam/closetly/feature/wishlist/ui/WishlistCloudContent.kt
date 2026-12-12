package vin.pam.closetly.feature.wishlist.ui

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vin.pam.closetly.feature.wishlist.WishlistViewModel
import vin.pam.closetly.feature.wishlist.model.WishlistItem

@Composable
fun WishlistCloudContent(
    viewModel: WishlistViewModel,
    onAddItem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LaunchedEffect(state.openItemId) {
        state.openItemId?.let { selectedId = it; editing = false; viewModel.consumeOpenItem() }
    }
    LaunchedEffect(state.deletedItemId) {
        if (state.deletedItemId != null && state.deletedItemId == selectedId) {
            selectedId = null; editing = false; viewModel.clearSaveResult()
        }
    }
    val cards = remember(state.items, state.localImages, state.photoErrors) {
        state.items.map { item -> item.toWishlistCardData(state.localImages[item.id], state.photoErrors[item.id]) }
    }
    WishlistScreen(
        entries = cards,
        onOpenItem = { id -> viewModel.clearSaveResult(); selectedId = id; editing = false },
        onAddItem = onAddItem,
        modifier = modifier,
        isLoading = state.isLoading,
        hasLoaded = state.hasLoaded,
        errorMessage = state.errorMessage,
        onRefresh = { viewModel.refresh(force = true) },
        onLoadPhoto = { id -> viewModel.loadPhoto(id) },
    )

    val selected = state.items.firstOrNull { it.id == selectedId }
    if (selected != null) {
        LaunchedEffect(selected.id, selected.imagePath) { viewModel.loadPhoto(selected.id) }
        Dialog(
            onDismissRequest = {
                if (!state.isSaving) {
                    if (editing) editing = false else selectedId = null
                    viewModel.clearSaveResult()
                }
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                if (editing) {
                    WishlistCloudEditor(
                        viewModel = viewModel, item = selected, localImage = state.localImages[selected.id],
                        modifier = Modifier.safeDrawingPadding(), onClose = { editing = false },
                    )
                } else {
                    WishlistCloudDetail(
                        item = selected, imageModel = state.localImages[selected.id],
                        photoError = state.photoErrors[selected.id], isSaving = state.isSaving,
                        errorMessage = state.saveErrorMessage, modifier = Modifier.safeDrawingPadding(),
                        onBack = { if (!state.isSaving) { selectedId = null; viewModel.clearSaveResult() } },
                        onEdit = { viewModel.clearSaveResult(); editing = true },
                        onTogglePurchased = { viewModel.setPurchased(selected.id, !selected.isPurchased) },
                        onDelete = { viewModel.deleteItem(selected.id) },
                        onRetryPhoto = { viewModel.loadPhoto(selected.id, force = true) },
                    )
                }
            }
        }
    }
}

internal fun formatWishlistPrice(price: BigDecimal?): String {
    if (price == null) return "Harga belum diisi"
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        minimumFractionDigits = 0; maximumFractionDigits = 2
    }
    return "Rp${formatter.format(price)}"
}

internal fun wishlistCategoryLabel(value: String): String = when (value.trim().lowercase(Locale.ROOT)) {
    "pakaian", "clothing" -> "Pakaian"
    "sepatu", "shoes" -> "Sepatu"
    "aksesori", "accessories" -> "Aksesori"
    else -> value
}

internal fun wishlistPriorityLabel(value: String): String = when (value.lowercase(Locale.ROOT)) {
    "high" -> "Tinggi"
    "medium" -> "Sedang"
    "low" -> "Rendah"
    else -> value
}

private fun WishlistItem.toWishlistCardData(localImage: String?, photoError: String?): WishlistCardData = WishlistCardData(
    id = id, name = name, isPurchased = isPurchased, priceLabel = formatWishlistPrice(estimatedPrice),
    store = store, productUrl = productUrl, priorityLabel = wishlistPriorityLabel(priority),
    category = when (category.trim().lowercase(Locale.ROOT)) {
        "pakaian", "clothing" -> WishlistCategory.Clothing
        "sepatu", "shoes" -> WishlistCategory.Shoes
        "aksesori", "accessories" -> WishlistCategory.Accessories
        else -> null
    },
    estimatedPriceDecimal = estimatedPrice, imageModel = localImage,
    remoteImagePath = imagePath, photoError = photoError,
)
