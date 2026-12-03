package vin.pam.closetly.feature.inspiration.ui

import vin.pam.closetly.feature.inspiration.model.MyPost

data class MyPostsUiState(
    val isLoading: Boolean = true,
    /** Full-screen error, only when there is nothing to show. */
    val error: String? = null,
    val posts: List<MyPost> = emptyList(),
    val pendingDeleteId: String? = null,
    val message: String? = null,
    /** Set after a successful delete so the detail screen can leave. */
    val deletedPostId: String? = null,
) {
    fun postById(id: String): MyPost? = posts.firstOrNull { it.id == id }
}