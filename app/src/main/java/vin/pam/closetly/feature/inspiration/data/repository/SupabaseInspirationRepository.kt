package vin.pam.closetly.feature.inspiration.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import vin.pam.closetly.feature.inspiration.data.dto.CollectionDto
import vin.pam.closetly.feature.inspiration.data.dto.CollectionInsertDto
import vin.pam.closetly.feature.inspiration.data.dto.CommunityPostDto
import vin.pam.closetly.feature.inspiration.data.dto.LikeDto
import vin.pam.closetly.feature.inspiration.data.dto.LikeInsertDto
import vin.pam.closetly.feature.inspiration.data.dto.SavedPostDto
import vin.pam.closetly.feature.inspiration.data.dto.SavedPostInsertDto
import vin.pam.closetly.feature.inspiration.model.InspirationCollection
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.SavedPost

/**
 * Supabase-backed repository (PostgREST + Storage public URLs).
 * Security is enforced by RLS; the explicit `user_id` filters below are only a second guard.
 *
 * @param communityBucket public bucket holding `community_posts.image_path`. VERIFY the name.
 * @param avatarBucket public bucket holding `profiles.public_avatar_path`. VERIFY the name.
 */
class SupabaseInspirationRepository(
    private val client: SupabaseClient,
    private val communityBucket: String = "community-images",
    private val avatarBucket: String = "avatars",
    private val feedLimit: Long = 100,
) : InspirationRepository {

    private val _posts = MutableStateFlow<List<InspirationPost>>(emptyList())
    private val _collections = MutableStateFlow<List<InspirationCollection>>(emptyList())
    private val _saved = MutableStateFlow<List<SavedPost>>(emptyList())

    override val posts: StateFlow<List<InspirationPost>> = _posts.asStateFlow()
    override val collections: StateFlow<List<InspirationCollection>> = _collections.asStateFlow()
    override val savedPosts: StateFlow<List<SavedPost>> = _saved.asStateFlow()

    private fun imageUrl(path: String) = client.storage.from(communityBucket).publicUrl(path)
    private fun avatarUrl(path: String) = client.storage.from(avatarBucket).publicUrl(path)

    /** The user ID always comes from the Auth session. */
    private fun requireUserId(): String =
        client.auth.currentUserOrNull()?.id ?: throw NotSignedInException()

    /** Maps any non-cancellation failure to a user-facing [InspirationException]. */
    private suspend fun <T> guarded(failure: String, block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: InspirationException) {
        throw e
    } catch (e: Exception) {
        throw InspirationException(failure, e)
    }

    // ---- Reads ----

    override suspend fun refresh() = guarded("Gagal memuat inspirasi. Periksa koneksi internetmu.") {
        client.auth.awaitInitialization()
        val userId = client.auth.currentUserOrNull()?.id
        val feed = fetchFeed()

        if (userId == null) {
            // The feed is public; user data needs a session.
            _posts.value = feed.map { it.toDomain(::imageUrl, ::avatarUrl, emptySet()) }
            _collections.value = emptyList()
            _saved.value = emptyList()
            return@guarded
        }

        val (collections, saved, liked) = coroutineScope {
            val c = async { fetchCollections(userId) }
            val s = async { fetchSaved(userId) }
            val l = async { fetchLikedIds(userId) }
            Triple(c.await(), s.await(), l.await())
        }

        // Saved posts may be older than the feed window; fetch the missing ones so they still render.
        val missing = saved.map { it.postId }.toSet() - feed.map { it.id }.toSet()
        val extra = if (missing.isEmpty()) emptyList() else fetchPostsByIds(missing)

        _posts.value = (feed + extra).map { it.toDomain(::imageUrl, ::avatarUrl, liked) }
        _collections.value = collections.map { it.toDomain() }
        _saved.value = saved.map { it.toDomain() }
    }

    private suspend fun fetchFeed(): List<CommunityPostDto> =
        client.from("community_posts")
            .select(Columns.raw(CommunityPostDto.SELECT)) {
                order("created_at", Order.DESCENDING)
                limit(feedLimit)
            }
            .decodeList()

    private suspend fun fetchPostsByIds(ids: Set<String>): List<CommunityPostDto> =
        client.from("community_posts")
            .select(Columns.raw(CommunityPostDto.SELECT)) { filter { isIn("id", ids.toList()) } }
            .decodeList()

    private suspend fun fetchCollections(userId: String): List<CollectionDto> =
        client.from("inspiration_collections")
            .select { filter { eq("user_id", userId) }; order("created_at", Order.ASCENDING) }
            .decodeList()

    private suspend fun fetchSaved(userId: String): List<SavedPostDto> =
        client.from("inspiration_saved_posts")
            .select { filter { eq("user_id", userId) } }
            .decodeList()

    private suspend fun fetchLikedIds(userId: String): Set<String> =
        client.from("community_post_likes")
            .select(Columns.list("post_id")) { filter { eq("user_id", userId) } }
            .decodeList<LikeDto>()
            .map { it.postId }
            .toSet()

    // ---- Collections ----

    override suspend fun createCollection(name: String): InspirationCollection =
        guarded("Gagal membuat koleksi") {
            val userId = requireUserId()
            val created = client.from("inspiration_collections")
                .insert(CollectionInsertDto(userId, name.trim())) { select() }
                .decodeSingle<CollectionDto>()
                .toDomain()
            _collections.update { it + created }
            created
        }

    override suspend fun renameCollection(collectionId: String, name: String) =
        guarded("Gagal mengganti nama koleksi") {
            val userId = requireUserId()
            val clean = name.trim()
            client.from("inspiration_collections").update({ set("name", clean) }) {
                filter { eq("id", collectionId); eq("user_id", userId) }
            }
            _collections.update { list -> list.map { if (it.id == collectionId) it.copy(name = clean) else it } }
        }

    override suspend fun deleteCollection(collectionId: String) =
        guarded("Gagal menghapus koleksi") {
            val userId = requireUserId()
            // The saved-posts FK has no cascade, so remove the children first.
            client.from("inspiration_saved_posts").delete {
                filter { eq("collection_id", collectionId); eq("user_id", userId) }
            }
            client.from("inspiration_collections").delete {
                filter { eq("id", collectionId); eq("user_id", userId) }
            }
            _saved.update { list -> list.filterNot { it.collectionId == collectionId } }
            _collections.update { list -> list.filterNot { it.id == collectionId } }
        }

    // ---- Saved posts ----

    override suspend fun savePost(postId: String, collectionId: String) =
        guarded("Gagal menyimpan inspirasi") {
            val userId = requireUserId()
            // Insert first, then remove older rows for this post, so a failure never loses the bookmark.
            val inserted = client.from("inspiration_saved_posts")
                .insert(SavedPostInsertDto(userId, postId, collectionId)) { select() }
                .decodeSingle<SavedPostDto>()
            client.from("inspiration_saved_posts").delete {
                filter { eq("user_id", userId); eq("post_id", postId); neq("id", inserted.id) }
            }
            _saved.update { list -> list.filterNot { it.postId == postId } + inserted.toDomain() }
        }

    override suspend fun removeSavedPost(postId: String) =
        guarded("Gagal menghapus dari inspirasi tersimpan") {
            val userId = requireUserId()
            client.from("inspiration_saved_posts").delete {
                filter { eq("user_id", userId); eq("post_id", postId) }
            }
            _saved.update { list -> list.filterNot { it.postId == postId } }
        }

    // ---- Likes ----

    override suspend fun toggleLike(postId: String) {
        val userId = requireUserId()
        val wasLiked = _posts.value.firstOrNull { it.id == postId }?.isLikedByMe ?: return
        applyLike(postId, liked = !wasLiked)
        try {
            guarded("Gagal memperbarui suka") {
                if (wasLiked) {
                    client.from("community_post_likes").delete {
                        filter { eq("post_id", postId); eq("user_id", userId) }
                    }
                } else {
                    client.from("community_post_likes").insert(LikeInsertDto(postId, userId))
                }
            }
        } catch (e: Exception) {
            applyLike(postId, liked = wasLiked) // roll back (also on cancellation)
            throw e
        }
    }

    private fun applyLike(postId: String, liked: Boolean) = _posts.update { list ->
        list.map {
            if (it.id != postId || it.isLikedByMe == liked) it
            else it.copy(isLikedByMe = liked, likeCount = (it.likeCount + if (liked) 1 else -1).coerceAtLeast(0))
        }
    }
}