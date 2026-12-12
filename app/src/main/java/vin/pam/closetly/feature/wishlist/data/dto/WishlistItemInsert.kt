package vin.pam.closetly.feature.wishlist.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class WishlistItemInsert(
    val id: String,

    @SerialName("user_id")
    val userId: String,

    val name: String,
    val category: String,

    @SerialName("estimated_price")
    val estimatedPrice: JsonPrimitive?,

    val store: String?,

    @SerialName("product_url")
    val productUrl: String?,

    val priority: String,

    @SerialName("image_path")
    val imagePath: String?,
)