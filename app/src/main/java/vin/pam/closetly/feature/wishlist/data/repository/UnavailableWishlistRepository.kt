package vin.pam.closetly.feature.wishlist.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import vin.pam.closetly.feature.wishlist.model.WishlistDraft
import vin.pam.closetly.feature.wishlist.model.WishlistItem

class UnavailableWishlistRepository(private val message: String) : WishlistRepository {
    private val state = MutableStateFlow<List<WishlistItem>>(emptyList())
    override val items = state.asStateFlow()
    override suspend fun refresh(force: Boolean) { error(message) }
    override suspend fun createItem(requestId: String, draft: WishlistDraft): WishlistItem = error(message)
    override suspend fun updateItem(id: String, draft: WishlistDraft): WishlistItem = error(message)
    override suspend fun setPurchased(id: String, purchased: Boolean): WishlistItem = error(message)
    override suspend fun deleteItem(id: String) { error(message) }
    override suspend fun loadPhoto(id: String): String? = error(message)
}
