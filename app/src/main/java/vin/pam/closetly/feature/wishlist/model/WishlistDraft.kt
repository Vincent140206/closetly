package vin.pam.closetly.feature.wishlist.model

import java.math.BigDecimal

data class WishlistDraft(
    val name: String,
    val category: String,
    val estimatedPrice: BigDecimal?,
    val store: String?,
    val productUrl: String?,
    val priority: String,
    val localImagePath: String?,
    val replacePhoto: Boolean = false,
)
