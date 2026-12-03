package vin.pam.closetly.feature.inspiration.data.repository

import kotlinx.coroutines.flow.StateFlow
import vin.pam.closetly.feature.inspiration.model.InspirationCollection
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.SavedPost

/**
 * Contract for the Inspiration feature. Flows expose the last known data; every suspend
 * function can fail with [InspirationException] (or [NotSignedInException]).
 * CancellationException is never swallowed.
 */
interface InspirationRepository {
    /** Public feed. Each post carries [InspirationPost.isLikedByMe] for the current user. */
    val posts: StateFlow<List<InspirationPost>>
    val collections: StateFlow<List<InspirationCollection>>
    val savedPosts: StateFlow<List<SavedPost>>

    /** Reloads everything from the network. Throws if the request fails; flows keep old data. */
    suspend fun refresh()

    suspend fun createCollection(name: String): InspirationCollection
    suspend fun renameCollection(collectionId: String, name: String)

    /** Deletes the collection and every saved post inside it. */
    suspend fun deleteCollection(collectionId: String)

    /** Saves (or moves) a post into a collection. A post lives in exactly one collection. */
    suspend fun savePost(postId: String, collectionId: String)
    suspend fun removeSavedPost(postId: String)

    /** Likes or unlikes a post. Updates the UI optimistically and rolls back on failure. */
    suspend fun toggleLike(postId: String)
}