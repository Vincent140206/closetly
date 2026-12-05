package vin.pam.closetly.feature.wishlist.data.dto

import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import vin.pam.closetly.feature.wishlist.model.WishlistItem

@Serializable
data class WishlistItemRecord(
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

    @SerialName("is_purchased")
    val isPurchased: Boolean,

    @SerialName("image_path")
    val imagePath: String?,

    @SerialName("created_at")
    val createdAt: String,

    @SerialName("updated_at")
    val updatedAt: String,
) {
    fun toDomain(): WishlistItem {
        return WishlistItem(
            id = id,
            userId = userId,
            name = name,
            category = category,
            estimatedPrice = estimatedPrice?.content?.toBigDecimal(),
            store = store,
            productUrl = productUrl,
            priority = priority,
            isPurchased = isPurchased,
            imagePath = imagePath,
            createdAt = OffsetDateTime.parse(createdAt)
                .toInstant()
                .toEpochMilli(),
            updatedAt = OffsetDateTime.parse(updatedAt)
                .toInstant()
                .toEpochMilli(),
        )
    }
}