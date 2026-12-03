package vin.pam.closetly.feature.inspiration.model

/** Silhouette used by the placeholder artwork. Previews and sample data only. */
enum class OutfitStyle { Coat, Suit, Dress, Tee }

/** Preview-only artwork. Real posts load their photo from [InspirationPost.imageUrl]. */
data class PlaceholderArt(
    val aspectRatio: Float,
    val outfit: OutfitStyle,
    val backgroundColor: Long,
    val topColor: Long,
    val bottomColor: Long,
    val skinColor: Long,
    val hatColor: Long? = null,
)

/**
 * A public Community post with its uploader.
 * Maps to `community_posts` joined with `profiles` (display_name, username, public_avatar_path).
 */
data class InspirationPost(
    val id: String,
    val authorId: String,
    val authorName: String,
    /** `profiles.public_avatar_path` (public bucket). Null shows the initial instead. */
    val authorAvatarPath: String?,
    val title: String,
    val caption: String,
    val tags: List<String>,
    /** `community_posts.like_count`. */
    val likeCount: Int,
    /** Path in the public Community bucket. Never a signed URL. */
    val imagePath: String?,
    val createdAt: Long,
    /** Public URL resolved from [imagePath]. Null in previews/sample data. */
    val imageUrl: String? = null,
    /** Public URL resolved from [authorAvatarPath]. */
    val authorAvatarUrl: String? = null,
    val authorUsername: String? = null,
    /** True when the signed-in user has a row in `community_post_likes` for this post. */
    val isLikedByMe: Boolean = false,
    val art: PlaceholderArt? = null,
) {
    /** width / height for the masonry grid; real images size themselves. */
    val aspectRatio: Float get() = art?.aspectRatio ?: 0.75f
}