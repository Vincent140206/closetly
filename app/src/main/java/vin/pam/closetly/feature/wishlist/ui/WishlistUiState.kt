package vin.pam.closetly.feature.wishlist.ui

import vin.pam.closetly.feature.wishlist.model.WishlistItem

data class WishlistUiState(
    val items: List<WishlistItem> = emptyList(),
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saveErrorMessage: String? = null,
    val savedItemId: String? = null,
    val deletedItemId: String? = null,
    val openItemId: String? = null,
    val localImages: Map<String, String> = emptyMap(),
    val photoErrors: Map<String, String> = emptyMap(),
)
