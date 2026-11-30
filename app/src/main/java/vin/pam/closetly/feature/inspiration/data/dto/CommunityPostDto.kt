package vin.pam.closetly.feature.inspiration.data.dto

import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import vin.pam.closetly.feature.inspiration.model.InspirationPost

/** Columns selected from `profiles` when embedding the uploader. */
@Serializable
data class UploaderProfileDto(
    @SerialName("display_name") val displayName: String? = null,
    val username: String? = null,
    @SerialName("public_avatar_path") val publicAvatarPath: String? = null,
)

/** A `community_posts` row with its embedded uploader (`profiles(...)`). */
@Serializable
data class CommunityPostDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val title: String,
    val caption: String = "",
    val tags: List<String> = emptyList(),
    @SerialName("like_count") val likeCount: Int = 0,
    @SerialName("image_path") val imagePath: String,
    @SerialName("created_at") val createdAt: String,
    /** Embedded via `profiles(...)`; null if the profile row is not visible. */
    val profiles: UploaderProfileDto? = null,
) {
    fun toDomain(
        imageUrl: (String) -> String,
        avatarUrl: (String) -> String,
        likedIds: Set<String>,
    ): InspirationPost {
        val avatarPath = profiles?.publicAvatarPath?.takeIf { it.isNotBlank() }
        return InspirationPost(
            id = id,
            authorId = userId,
            authorName = profiles?.displayName?.takeIf { it.isNotBlank() }
                ?: profiles?.username?.takeIf { it.isNotBlank() }
                ?: "Closetly User",
            authorUsername = profiles?.username,
            authorAvatarPath = avatarPath,
            authorAvatarUrl = avatarPath?.let(avatarUrl),
            title = title,
            caption = caption,
            tags = tags,
            likeCount = likeCount,
            imagePath = imagePath,
            imageUrl = imageUrl(imagePath),
            createdAt = createdAt.toEpochMillis(),
            isLikedByMe = id in likedIds,
        )
    }

    companion object {
        /** Columns for `select(...)`: post fields plus the uploader. */
        const val SELECT =
            "id,user_id,title,caption,tags,like_count,image_path,created_at," +
                    "profiles(display_name,username,public_avatar_path)"
    }
}

/** PostgREST returns offsets like `+00:00` with microseconds; OffsetDateTime parses both. */
internal fun String.toEpochMillis(): Long = OffsetDateTime.parse(this).toInstant().toEpochMilli()