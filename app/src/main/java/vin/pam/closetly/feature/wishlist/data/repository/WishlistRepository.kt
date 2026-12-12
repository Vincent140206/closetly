package vin.pam.closetly.feature.wishlist.data.repository

import kotlinx.coroutines.flow.StateFlow
import vin.pam.closetly.feature.wishlist.model.WishlistDraft
import vin.pam.closetly.feature.wishlist.model.WishlistItem

interface WishlistRepository {
    val items: StateFlow<List<WishlistItem>>
    suspend fun refresh(force: Boolean = false)
    suspend fun createItem(requestId: String, draft: WishlistDraft): WishlistItem
    suspend fun updateItem(id: String, draft: WishlistDraft): WishlistItem
    suspend fun setPurchased(id: String, purchased: Boolean): WishlistItem
    suspend fun deleteItem(id: String)
    suspend fun loadPhoto(id: String): String?
}
