package vin.pam.closetly.feature.inspiration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jan.supabase.SupabaseClient
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vin.pam.closetly.feature.inspiration.data.repository.PostException
import vin.pam.closetly.feature.inspiration.data.repository.PostManagementRepositories
import vin.pam.closetly.feature.inspiration.data.repository.PostManagementRepository
import vin.pam.closetly.feature.inspiration.ui.MyPostsUiState

/** The "Postinganku" tab and the post detail screen: list, detail and delete. */
class MyPostsViewModel(
    private val repository: PostManagementRepository,
) : ViewModel() {

    private data class Local(
        val isLoading: Boolean = true,
        val error: String? = null,
        val pendingDeleteId: String? = null,
        val message: String? = null,
        val deletedPostId: String? = null,
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<MyPostsUiState> = combine(repository.myPosts, local) { posts, l ->
        MyPostsUiState(
            isLoading = l.isLoading, error = l.error, posts = posts,
            pendingDeleteId = l.pendingDeleteId, message = l.message, deletedPostId = l.deletedPostId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyPostsUiState())

    init {
        refresh()
    }

    /** Full-screen loading/error only when there is nothing to show yet. */
    fun refresh() {
        viewModelScope.launch {
            local.update { it.copy(isLoading = repository.myPosts.value.isEmpty(), error = null) }
            try {
                repository.refreshMyPosts()
                local.update { it.copy(isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val text = e.userText("Gagal memuat postinganmu")
                local.update {
                    if (repository.myPosts.value.isEmpty()) it.copy(isLoading = false, error = text)
                    else it.copy(isLoading = false, message = text)
                }
            }
        }
    }

    // Deleting always goes through a confirmation dialog.
    fun onDeleteClick(postId: String) = local.update { it.copy(pendingDeleteId = postId) }
    fun onDismissDelete() = local.update { it.copy(pendingDeleteId = null) }

    fun onConfirmDelete() {
        val id = local.value.pendingDeleteId ?: return
        local.update { it.copy(pendingDeleteId = null) }
        viewModelScope.launch {
            try {
                repository.deletePost(id)
                local.update { it.copy(deletedPostId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(message = e.userText("Gagal menghapus post")) }
            }
        }
    }

    fun onDeleteHandled() = local.update { it.copy(deletedPostId = null) }
    fun onMessageShown() = local.update { it.copy(message = null) }

    private fun Throwable.userText(fallback: String): String = (this as? PostException)?.message ?: fallback

    companion object {
        fun factory(client: SupabaseClient?): ViewModelProvider.Factory = viewModelFactory {
            initializer { MyPostsViewModel(PostManagementRepositories.get(client)) }
        }
    }
}