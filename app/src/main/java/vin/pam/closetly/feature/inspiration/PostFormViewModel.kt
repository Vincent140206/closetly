package vin.pam.closetly.feature.inspiration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jan.supabase.SupabaseClient
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vin.pam.closetly.feature.inspiration.data.repository.PostException
import vin.pam.closetly.feature.inspiration.data.repository.PostManagementRepositories
import vin.pam.closetly.feature.inspiration.data.repository.PostManagementRepository
import vin.pam.closetly.feature.inspiration.ui.MAX_CAPTION
import vin.pam.closetly.feature.inspiration.ui.MAX_POST_TAGS
import vin.pam.closetly.feature.inspiration.ui.MAX_TAG_LENGTH
import vin.pam.closetly.feature.inspiration.ui.MAX_TITLE
import vin.pam.closetly.feature.inspiration.ui.PostFormUiState
import vin.pam.closetly.feature.inspiration.ui.normalizeTag

/** State and actions of the upload / edit form. [editingPostId] == null means "new post". */
class PostFormViewModel(
    private val repository: PostManagementRepository,
    private val editingPostId: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PostFormUiState(isEditing = editingPostId != null, isLoadingPost = editingPostId != null),
    )
    val uiState: StateFlow<PostFormUiState> = _uiState.asStateFlow()

    init {
        loadKnownTags()
        editingPostId?.let(::loadPostForEdit)
    }

    private fun loadKnownTags() {
        viewModelScope.launch {
            try {
                val tags = repository.loadKnownTags()
                _uiState.update { it.copy(knownTags = tags) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Suggestions are optional; the user can still type new tags.
            }
        }
    }

    private fun loadPostForEdit(postId: String) {
        viewModelScope.launch {
            try {
                if (repository.myPosts.value.none { it.id == postId }) repository.refreshMyPosts()
                val post = repository.myPosts.value.firstOrNull { it.id == postId }
                _uiState.update {
                    if (post == null) it.copy(isLoadingPost = false, message = "Post tidak ditemukan")
                    else it.copy(
                        isLoadingPost = false, title = post.title, caption = post.caption,
                        tags = post.tags, existingImageUrl = post.imageUrl,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingPost = false, message = "Gagal memuat post") }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value.take(MAX_TITLE)) }
    fun onCaptionChange(value: String) = _uiState.update { it.copy(caption = value.take(MAX_CAPTION)) }
    fun onTagQueryChange(value: String) = _uiState.update { it.copy(tagQuery = value.take(MAX_TAG_LENGTH + 1)) } // +1 for "#"

    /** Adds a tag. Reuses an existing tag's spelling so "OOTD" and "ootd" never both exist. */
    fun onTagAdd(raw: String) = _uiState.update { s ->
        val n = normalizeTag(raw)
        if (n.isEmpty() || s.tags.size >= MAX_POST_TAGS) return@update s.copy(tagQuery = "")
        val canonical = s.knownTags.firstOrNull { it.equals(n, ignoreCase = true) } ?: n
        if (s.tags.any { it.equals(canonical, ignoreCase = true) }) s.copy(tagQuery = "")
        else s.copy(tags = s.tags + canonical, tagQuery = "")
    }

    fun onTagRemove(tag: String) =
        _uiState.update { s -> s.copy(tags = s.tags.filterNot { it.equals(tag, ignoreCase = true) }) }

    fun onImagePicked(bytes: ByteArray) = _uiState.update { it.copy(newImage = bytes) }
    fun onImageError() = _uiState.update { it.copy(message = "Gagal membaca foto. Coba foto lain.") }
    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    fun onSubmit() {
        val s = _uiState.value
        if (s.isSubmitting) return
        if (!s.canSubmit) {
            _uiState.update { it.copy(showErrors = true) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            try {
                if (editingPostId == null) {
                    val image = s.newImage ?: return@launch
                    repository.createPost(s.title.trim(), s.caption.trim(), s.tags, image)
                } else {
                    repository.updatePost(editingPostId, s.title.trim(), s.caption.trim(), s.tags, s.newImage)
                }
                _uiState.update { it.copy(isSubmitting = false, done = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val text = (e as? PostException)?.message
                    ?: if (editingPostId == null) "Gagal mengunggah post" else "Gagal menyimpan perubahan"
                _uiState.update { it.copy(isSubmitting = false, message = text) }
            }
        }
    }

    companion object {
        fun factory(client: SupabaseClient?, postId: String?): ViewModelProvider.Factory = viewModelFactory {
            initializer { PostFormViewModel(PostManagementRepositories.get(client), postId) }
        }
    }
}