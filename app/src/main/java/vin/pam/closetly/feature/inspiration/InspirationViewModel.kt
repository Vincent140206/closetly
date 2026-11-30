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
import vin.pam.closetly.feature.inspiration.data.repository.InMemoryInspirationRepository
import vin.pam.closetly.feature.inspiration.data.repository.InspirationException
import vin.pam.closetly.feature.inspiration.data.repository.InspirationRepository
import vin.pam.closetly.feature.inspiration.data.repository.SupabaseInspirationRepository
import vin.pam.closetly.feature.inspiration.model.CollectionSummary
import vin.pam.closetly.feature.inspiration.model.InspirationCollection
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.SavedPost
import vin.pam.closetly.feature.inspiration.model.SortOrder
import vin.pam.closetly.feature.inspiration.ui.DialogState
import vin.pam.closetly.feature.inspiration.ui.InspirationUiState
import vin.pam.closetly.feature.inspiration.ui.SheetState

class InspirationViewModel(
    private val repository: InspirationRepository,
) : ViewModel() {

    private data class Local(
        val query: String = "",
        val selectedTag: String? = null,
        val sort: SortOrder = SortOrder.RecentlyAdded,
        val sheet: SheetState? = null,
        val dialog: DialogState? = null,
        val message: String? = null,
        val isLoading: Boolean = true,
        val error: String? = null,
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<InspirationUiState> = combine(
        repository.posts, repository.collections, repository.savedPosts, local, ::buildState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InspirationUiState())

    init {
        refresh()
    }

    private fun buildState(
        posts: List<InspirationPost>,
        collections: List<InspirationCollection>,
        saved: List<SavedPost>,
        l: Local,
    ): InspirationUiState {
        val byId = posts.associateBy { it.id }
        val ordered = if (l.sort == SortOrder.RecentlyAdded) {
            saved.sortedByDescending { it.savedAt }
        } else {
            saved.sortedBy { it.savedAt }
        }
        val collectionPosts = ordered.groupBy { it.collectionId }
            .mapValues { (_, items) -> items.mapNotNull { byId[it.postId] } }
        val summaries = collections.map { c ->
            val latest = saved.filter { it.collectionId == c.id }.maxByOrNull { it.savedAt }
            CollectionSummary(c, collectionPosts[c.id].orEmpty().size, latest?.let { byId[it.postId] })
        }
        val query = l.query.trim().lowercase()
        val tag = l.selectedTag
        val feed = posts.sortedByDescending { it.createdAt }.filter { p ->
            val matchesTag = tag == null || p.tags.any { it.equals(tag, ignoreCase = true) }
            val matchesQuery = query.isEmpty() ||
                    "${p.authorName} ${p.title} ${p.caption} ${p.tags.joinToString(" ")}".lowercase().contains(query)
            matchesTag && matchesQuery
        }
        // Category chips come from the data, most used first.
        val tags = posts.flatMap { it.tags }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }.take(8)

        return InspirationUiState(
            isLoading = l.isLoading, error = l.error,
            allPosts = posts, feedPosts = feed, query = l.query, selectedTag = tag, tags = tags,
            sortOrder = l.sort,
            savedPosts = ordered.mapNotNull { byId[it.postId] },
            savedIds = saved.map { it.postId }.toSet(),
            likedIds = posts.filter { it.isLikedByMe }.map { it.id }.toSet(),
            collections = summaries, collectionPosts = collectionPosts,
            sheet = l.sheet, dialog = l.dialog, message = l.message,
        )
    }

    // ---- Loading ----

    /** Loads from the network. Full-screen loading/error only when there is nothing to show yet. */
    fun refresh() {
        viewModelScope.launch {
            val hasData = repository.posts.value.isNotEmpty()
            local.update { it.copy(isLoading = !hasData, error = null) }
            try {
                repository.refresh()
                local.update { it.copy(isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val text = e.userMessage("Gagal memuat inspirasi")
                local.update {
                    if (repository.posts.value.isEmpty()) it.copy(isLoading = false, error = text)
                    else it.copy(isLoading = false, message = text)
                }
            }
        }
    }

    fun onRetry() = refresh()

    // ---- Feed, filter & sorting ----
    fun onQueryChange(value: String) = local.update { it.copy(query = value) }
    fun onSortSelected(order: SortOrder) = local.update { it.copy(sort = order) }

    /** `null` = "Semua". Tapping the selected chip again clears it. */
    fun onTagSelected(tag: String?) = local.update { it.copy(selectedTag = if (it.selectedTag == tag) null else tag) }

    // ---- Bookmark: save sheet, or remove confirmation if already saved ----
    fun onBookmarkClick(postId: String) {
        val alreadySaved = repository.savedPosts.value.any { it.postId == postId }
        local.update {
            if (alreadySaved) it.copy(dialog = DialogState.RemoveSaved(postId))
            else it.copy(sheet = SheetState.SaveToCollection(postId))
        }
    }

    fun onLikeClick(postId: String) = launchSafely("Gagal memperbarui suka") {
        repository.toggleLike(postId)
    }

    // ---- Save to Collection sheet ----
    fun onSelectCollection(collectionId: String) = updateSaveSheet { it.copy(selectedCollectionId = collectionId) }
    fun onStartCreateInSheet() = updateSaveSheet { it.copy(isCreating = true) }
    fun onCancelCreateInSheet() = updateSaveSheet { it.copy(isCreating = false) }

    /** Creates the collection and selects it. Does NOT bookmark the post. */
    fun onCreateCollectionInSheet(name: String) {
        val clean = name.trim()
        if (clean.isEmpty() || local.value.sheet !is SheetState.SaveToCollection) return
        launchSafely("Gagal membuat koleksi") {
            val created = repository.createCollection(clean)
            updateSaveSheet { it.copy(selectedCollectionId = created.id, isCreating = false) }
        }
    }

    /** On failure the sheet stays open so the user can retry. */
    fun onConfirmSave() {
        val sheet = local.value.sheet as? SheetState.SaveToCollection ?: return
        val collectionId = sheet.selectedCollectionId ?: return
        launchSafely("Gagal menyimpan inspirasi") {
            repository.savePost(sheet.postId, collectionId)
            val name = repository.collections.value.firstOrNull { it.id == collectionId }?.name.orEmpty()
            local.update { it.copy(sheet = null, message = "Tersimpan di $name") }
        }
    }

    private fun updateSaveSheet(transform: (SheetState.SaveToCollection) -> SheetState.SaveToCollection) =
        local.update { l ->
            val s = l.sheet as? SheetState.SaveToCollection ?: return@update l
            l.copy(sheet = transform(s))
        }

    // ---- Create / rename (My Inspiration "+" card and Manage Collections) ----
    fun onAddCollectionClick() = local.update { it.copy(sheet = SheetState.CreateCollection) }

    fun onEditCollectionClick(collectionId: String) {
        val name = repository.collections.value.firstOrNull { it.id == collectionId }?.name ?: return
        local.update { it.copy(sheet = SheetState.RenameCollection(collectionId, name)) }
    }

    fun onSubmitCollectionForm(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        when (val sheet = local.value.sheet) {
            SheetState.CreateCollection -> launchSafely("Gagal membuat koleksi") {
                repository.createCollection(clean)
                local.update { it.copy(sheet = null, message = "Koleksi dibuat") }
            }
            is SheetState.RenameCollection -> launchSafely("Gagal memperbarui koleksi") {
                repository.renameCollection(sheet.collectionId, clean)
                local.update { it.copy(sheet = null, message = "Koleksi diperbarui") }
            }
            else -> Unit
        }
    }

    fun onDismissSheet() = local.update { it.copy(sheet = null) }

    // ---- Destructive actions always go through a confirmation dialog ----
    fun onDeleteCollectionClick(collectionId: String) =
        local.update { it.copy(dialog = DialogState.DeleteCollection(collectionId)) }

    fun onDismissDialog() = local.update { it.copy(dialog = null) }

    fun onConfirmDialog() {
        val dialog = local.value.dialog ?: return
        local.update { it.copy(dialog = null) }
        launchSafely(
            when (dialog) {
                is DialogState.RemoveSaved -> "Gagal menghapus dari inspirasi tersimpan"
                is DialogState.DeleteCollection -> "Gagal menghapus koleksi"
            },
        ) {
            val message = when (dialog) {
                is DialogState.RemoveSaved -> {
                    repository.removeSavedPost(dialog.postId)
                    "Dihapus dari inspirasi tersimpan"
                }
                is DialogState.DeleteCollection -> {
                    repository.deleteCollection(dialog.collectionId)
                    "Koleksi dihapus"
                }
            }
            local.update { it.copy(message = message) }
        }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }

    // ---- Helpers ----

    /** Runs a repository call; failures become a snackbar message instead of crashing. */
    private fun launchSafely(failure: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(message = e.userMessage(failure)) }
            }
        }
    }

    private fun Throwable.userMessage(fallback: String): String =
        (this as? InspirationException)?.message ?: fallback

    companion object {
        /**
         * Builds the ViewModel from the shared Supabase client held by AppContainer.
         * Falls back to sample data when credentials are missing (client == null).
         */
        fun Factory(client: SupabaseClient?): ViewModelProvider.Factory = viewModelFactory {
            initializer { InspirationViewModel(sharedRepository(client)) }
        }

        // One repository per client so every screen's ViewModel sees the same collections/saved/likes.
        private var cached: Pair<SupabaseClient?, InspirationRepository>? = null

        @Synchronized
        private fun sharedRepository(client: SupabaseClient?): InspirationRepository {
            cached?.takeIf { it.first === client }?.let { return it.second }
            val repo = if (client != null) SupabaseInspirationRepository(client) else InMemoryInspirationRepository()
            cached = client to repo
            return repo
        }
    }
}