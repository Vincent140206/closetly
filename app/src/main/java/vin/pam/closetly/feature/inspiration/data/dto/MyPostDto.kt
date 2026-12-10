package vin.pam.closetly.feature.inspiration.data.dto

import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import vin.pam.closetly.feature.inspiration.model.MyPost

/** `community_posts` row owned by the current user. */
@Serializable
data class MyPostDto(
    val id: String,
    val title: String,
    val caption: String = "",
    @SerialName("image_path") val imagePath: String,
    val tags: List<String> = emptyList(),
    @SerialName("like_count") val likeCount: Int = 0,
    @SerialName("created_at") val createdAt: String,
)

/** Insert payload. Never sends like_count, id or timestamps; the database owns those. */
@Serializable
data class PostInsertDto(
    @SerialName("user_id") val userId: String,
    val title: String,
    val caption: String,
    @SerialName("image_path") val imagePath: String,
    val tags: List<String>,
)

@Serializable
data class TagsDto(val tags: List<String> = emptyList())

internal const val MY_POST_COLUMNS = "id,title,caption,image_path,tags,like_count,created_at"

fun MyPostDto.toModel(publicUrl: (String) -> String) = MyPost(
    id = id,
    title = title,
    caption = caption,
    tags = tags,
    imagePath = imagePath,
    imageUrl = publicUrl(imagePath),
    likeCount = likeCount,
    createdAt = OffsetDateTime.parse(createdAt).toInstant().toEpochMilli(),
)