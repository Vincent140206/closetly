package vin.pam.closetly.feature.inspiration.data.repository

import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.flow.StateFlow
import vin.pam.closetly.feature.inspiration.model.MyPost

/** An error whose message is safe to show to the user. */
class PostException(message: String) : Exception(message)

/** Create, edit, list and delete the signed-in user's own Community posts. */
interface PostManagementRepository {
    val myPosts: StateFlow<List<MyPost>>

    suspend fun refreshMyPosts()

    /** Tags already used in the Community, most used first. Used for the tag search suggestions. */
    suspend fun loadKnownTags(): List<String>

    /** Uploads the (already compressed) JPEG, then inserts the row. Cleans up the file if the insert fails. */
    suspend fun createPost(title: String, caption: String, tags: List<String>, image: ByteArray)

    /** [newImage] null keeps the current photo. */
    suspend fun updatePost(postId: String, title: String, caption: String, tags: List<String>, newImage: ByteArray?)

    /** Deletes the row first, then the photo in Storage (best effort). */
    suspend fun deletePost(postId: String)
}

/** One repository per client so the form, the list and the detail screen share the same state. */
object PostManagementRepositories {
    private var cached: Pair<SupabaseClient?, PostManagementRepository>? = null

    @Synchronized
    fun get(client: SupabaseClient?): PostManagementRepository {
        cached?.takeIf { it.first === client }?.let { return it.second }
        val repo = if (client != null) SupabasePostManagementRepository(client) else InMemoryPostManagementRepository()
        cached = client to repo
        return repo
    }
}