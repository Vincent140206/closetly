package vin.pam.closetly.feature.inspiration.model

/** A post written by the signed-in user (a `community_posts` row they own). */
data class MyPost(
    val id: String,
    val title: String,
    val caption: String,
    val tags: List<String>,
    /** Path inside the `community-images` bucket, e.g. "<user-id>/<uuid>.jpg". Needed to delete the file. */
    val imagePath: String,
    val imageUrl: String?,
    val likeCount: Int,
    val createdAt: Long,
)