package vin.pam.closetly.feature.wishlist.model

import java.math.BigDecimal

data class WishlistItem(
    val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val estimatedPrice: BigDecimal?,
    val store: String?,
    val productUrl: String?,
    val priority: String,
    val isPurchased: Boolean,
    val imagePath: String?,
    val createdAt: Long,
    val updatedAt: Long,
)