package vin.pam.closetly.feature.inspiration.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import vin.pam.closetly.feature.inspiration.data.dto.MY_POST_COLUMNS
import vin.pam.closetly.feature.inspiration.data.dto.MyPostDto
import vin.pam.closetly.feature.inspiration.data.dto.PostInsertDto
import vin.pam.closetly.feature.inspiration.data.dto.TagsDto
import vin.pam.closetly.feature.inspiration.data.dto.toModel
import vin.pam.closetly.feature.inspiration.model.MyPost

private const val BUCKET = "community-images"

/**
 * Supabase implementation over `community_posts` and the public `community-images` bucket.
 * RLS allows insert/update/delete only where user_id = auth.uid(), and Storage only under
 * "<user-id>/..." with jpg/jpeg/png/webp. Files are therefore always stored as "<user-id>/<uuid>.jpg".
 */
class SupabasePostManagementRepository(
    private val client: SupabaseClient,
) : PostManagementRepository {

    private val _myPosts = MutableStateFlow<List<MyPost>>(emptyList())
    override val myPosts: StateFlow<List<MyPost>> = _myPosts.asStateFlow()

    private val bucket get() = client.storage.from(BUCKET)
    private fun publicUrl(path: String): String = bucket.publicUrl(path)
    private fun requireUserId(): String =
        client.auth.currentUserOrNull()?.id ?: throw PostException("Masuk dulu untuk mengelola postinganmu")

    override suspend fun refreshMyPosts() {
        val uid = client.auth.currentUserOrNull()?.id
        if (uid == null) {
            _myPosts.value = emptyList()
            return
        }
        _myPosts.value = client.postgrest.from("community_posts")
            .select(Columns.raw(MY_POST_COLUMNS)) {
                filter { eq("user_id", uid) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<MyPostDto>()
            .map { it.toModel(::publicUrl) }
    }

    override suspend fun loadKnownTags(): List<String> {
        val groups = client.postgrest.from("community_posts")
            .select(Columns.list("tags")) { limit(500) }
            .decodeList<TagsDto>()
            .flatMap { it.tags }.map { it.trim() }.filter { it.isNotEmpty() }
            .groupBy { it.lowercase() }.values
        return groups.sortedWith(compareByDescending<List<String>> { it.size }.thenBy { it.first().lowercase() })
            .map { it.first() }
    }

    override suspend fun createPost(title: String, caption: String, tags: List<String>, image: ByteArray) {
        val uid = requireUserId()
        val path = "$uid/${UUID.randomUUID()}.jpg"
        bucket.upload(path, image) { upsert = false }
        try {
            client.postgrest.from("community_posts").insert(PostInsertDto(uid, title, caption, path, tags))
        } catch (e: Throwable) {
            removeFile(path) // do not leave an orphan photo behind
            throw e
        }
        refreshMyPosts()
    }

    override suspend fun updatePost(
        postId: String, title: String, caption: String, tags: List<String>, newImage: ByteArray?,
    ) {
        val uid = requireUserId()
        val old = _myPosts.value.firstOrNull { it.id == postId } ?: throw PostException("Post tidak ditemukan")
        val newPath = newImage?.let { "$uid/${UUID.randomUUID()}.jpg" }
        if (newPath != null && newImage != null) bucket.upload(newPath, newImage) { upsert = false }
        try {
            client.postgrest.from("community_posts").update({
                set("title", title)
                set("caption", caption)
                set("tags", tags)
                if (newPath != null) set("image_path", newPath)
                set("updated_at", Instant.now().toString())
            }) { filter { eq("id", postId); eq("user_id", uid) } }
        } catch (e: Throwable) {
            if (newPath != null) removeFile(newPath)
            throw e
        }
        if (newPath != null) removeFile(old.imagePath) // old photo is no longer referenced
        refreshMyPosts()
    }

    override suspend fun deletePost(postId: String) {
        val uid = requireUserId()
        val post = _myPosts.value.firstOrNull { it.id == postId }
        // Likes and bookmarks of this post are removed by the database (ON DELETE CASCADE).
        client.postgrest.from("community_posts").delete { filter { eq("id", postId); eq("user_id", uid) } }
        post?.let { removeFile(it.imagePath) }
        _myPosts.update { list -> list.filterNot { it.id == postId } }
    }

    /** Best effort: a failed file delete must not turn a successful post change into an error. */
    private suspend fun removeFile(path: String) = withContext(NonCancellable) {
        try {
            bucket.delete(path)
        } catch (_: Exception) {
            // leaves an orphan file at worst
        }
    }
}