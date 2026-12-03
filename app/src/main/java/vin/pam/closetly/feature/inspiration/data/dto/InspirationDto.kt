package vin.pam.closetly.feature.inspiration.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import vin.pam.closetly.feature.inspiration.model.InspirationCollection
import vin.pam.closetly.feature.inspiration.model.SavedPost

// ---- Rows read from the database ----

@Serializable
data class CollectionDto(
    val id: String,
    val name: String,
    @SerialName("created_at") val createdAt: String? = null,
) {
    fun toDomain() = InspirationCollection(id = id, name = name)
}

@Serializable
data class SavedPostDto(
    val id: String,
    @SerialName("post_id") val postId: String,
    @SerialName("collection_id") val collectionId: String,
    @SerialName("created_at") val createdAt: String,
) {
    fun toDomain() = SavedPost(postId = postId, collectionId = collectionId, savedAt = createdAt.toEpochMillis())
}

/** Only the post id is needed to know which posts the user liked. */
@Serializable
data class LikeDto(
    @SerialName("post_id") val postId: String,
)

// ---- Insert payloads. user_id always comes from the Auth session, never the UI. ----

@Serializable
data class CollectionInsertDto(
    @SerialName("user_id") val userId: String,
    val name: String,
)

@Serializable
data class SavedPostInsertDto(
    @SerialName("user_id") val userId: String,
    @SerialName("post_id") val postId: String,
    @SerialName("collection_id") val collectionId: String,
)

@Serializable
data class LikeInsertDto(
    @SerialName("post_id") val postId: String,
    @SerialName("user_id") val userId: String,
)