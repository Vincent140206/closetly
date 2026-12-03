package vin.pam.closetly.feature.inspiration.data.repository

import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import vin.pam.closetly.feature.inspiration.model.MyPost

/** Local fallback (no credentials) and test double. Photos are not stored. */
class InMemoryPostManagementRepository(
    private val clock: () -> Long = System::currentTimeMillis,
) : PostManagementRepository {

    private val _myPosts = MutableStateFlow<List<MyPost>>(emptyList())
    override val myPosts: StateFlow<List<MyPost>> = _myPosts.asStateFlow()

    override suspend fun refreshMyPosts() = Unit

    override suspend fun loadKnownTags(): List<String> =
        listOf("ootd", "casual", "formal", "minimalist", "streetwear")

    override suspend fun createPost(title: String, caption: String, tags: List<String>, image: ByteArray) {
        val id = UUID.randomUUID().toString()
        _myPosts.update {
            listOf(MyPost(id, title, caption, tags, "local/$id.jpg", null, 0, clock())) + it
        }
    }

    override suspend fun updatePost(
        postId: String, title: String, caption: String, tags: List<String>, newImage: ByteArray?,
    ) {
        _myPosts.update { list ->
            list.map { if (it.id == postId) it.copy(title = title, caption = caption, tags = tags) else it }
        }
    }

    override suspend fun deletePost(postId: String) {
        _myPosts.update { list -> list.filterNot { it.id == postId } }
    }
}