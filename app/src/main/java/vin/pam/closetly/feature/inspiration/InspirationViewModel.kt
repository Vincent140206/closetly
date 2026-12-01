package vin.pam.closetly.feature.inspiration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jan.supabase.SupabaseClient
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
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
import vin.pam.closetly.feature.inspiration.model.FeedSort
import vin.pam.closetly.feature.inspiration.model.InspirationCollection
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.SavedPost
import vin.pam.closetly.feature.inspiration.model.SortOrder
import vin.pam.closetly.feature.inspiration.ui.DialogState
import vin.pam.closetly.feature.inspiration.ui.InspirationUiState
import vin.pam.closetly.feature.inspiration.ui.SheetState
import kotlin.math.exp
import kotlin.math.ln
import kotlin.random.Random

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
        val feedSort: FeedSort = FeedSort.ForYou, // NEW
        val shuffleSeed: Long = Random.nextLong(), // NEW: changes only on refresh / re-picking the same sort
        val feedTime: Long = System.currentTimeMillis(), // NEW: fixed "now" so the order does not drift between updates
        val savedSnapshot: Set<String> = emptySet(), // NEW: bookmarks at load time, used to push saved posts down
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
        // CHANGED: group tags case-insensitively and skip blanks, so "OOTD" and "ootd" become one chip
        val tagGroups = posts.flatMap { it.tags }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .groupBy { it.lowercase() }
            .values
            .sortedWith(compareByDescending<List<String>> { it.size }.thenBy { it.first().lowercase() }) // CHANGED: ties sorted A-Z
        val allTags = tagGroups.map { it.first() } // NEW: every tag, not cut by take(8)
        // CHANGED: if the selected tag no longer exists, fall back to "Semua" instead of an empty feed
        val tag = l.selectedTag?.takeIf { sel -> allTags.any { it.equals(sel, ignoreCase = true) } }
        val feed = orderFeed(posts, l, demoteSaved = query.isEmpty() && tag == null).filter { p -> // CHANGED: was posts.sortedByDescending { it.createdAt }
            val matchesTag = tag == null || p.tags.any { it.trim().equals(tag, ignoreCase = true) } // CHANGED: trim before compare
            val matchesQuery = query.isEmpty() ||
                    "${p.authorName} ${p.title} ${p.caption} ${p.tags.joinToString(" ")}".lowercase().contains(query)
            matchesTag && matchesQuery
        }
        // CHANGED: show the top 8 chips, but always keep the selected tag visible even if it is beyond 8
        val tags = allTags.take(5).let { top ->
            if (tag != null && top.none { it.equals(tag, ignoreCase = true) }) {
                top + allTags.first { it.equals(tag, ignoreCase = true) }
            } else top
        }

        return InspirationUiState(
            isLoading = l.isLoading, error = l.error,
            allPosts = posts, feedPosts = feed, query = l.query, selectedTag = tag, tags = tags,
            sortOrder = l.sort,
            savedPosts = ordered.mapNotNull { byId[it.postId] },
            savedIds = saved.map { it.postId }.toSet(),
            likedIds = posts.filter { it.isLikedByMe }.map { it.id }.toSet(),
            collections = summaries, collectionPosts = collectionPosts,
            sheet = l.sheet, dialog = l.dialog, message = l.message,
            feedSort = l.feedSort, // NEW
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
                local.update {
                    it.copy(
                        isLoading = false,
                        savedSnapshot = repository.savedPosts.value.map { s -> s.postId }.toSet(), // NEW
                        shuffleSeed = Random.nextLong(), // NEW: refresh reshuffles
                        feedTime = System.currentTimeMillis(), // NEW
                    )
                }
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

    private var quietRefreshJob: Job? = null

    /**
     * Silent reload for when the user comes back to the Community screen (after uploading, editing or
     * deleting a post). Unlike [refresh] it keeps the current feed order (no reshuffle), shows no
     * loading state, and skips if a load is already running.
     */
    fun refreshFeed() {
        if (quietRefreshJob?.isActive == true) return
        quietRefreshJob = viewModelScope.launch {
            try {
                repository.refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Stay quiet: the user still sees the previous feed.
            }
        }
    }

    // ---- Feed, filter & sorting ----
    fun onQueryChange(value: String) = local.update { it.copy(query = value) }
    fun onSortSelected(order: SortOrder) = local.update { it.copy(sort = order) }

    // NEW: choose how the feed is ordered. Picking "Untuk Kamu" or "Acak" again reshuffles.
    fun onFeedSortSelected(sort: FeedSort) = local.update {
        val reshuffle = sort == it.feedSort && (sort == FeedSort.ForYou || sort == FeedSort.Random)
        it.copy(
            feedSort = sort,
            shuffleSeed = if (reshuffle) Random.nextLong() else it.shuffleSeed,
            savedSnapshot = if (reshuffle) repository.savedPosts.value.map { s -> s.postId }.toSet() else it.savedSnapshot,
        )
    }

    /** `null` = "Semua". Tapping the selected chip again clears it. */
    fun onTagSelected(tag: String?) = local.update {
        val same = it.selectedTag.equals(tag, ignoreCase = true) // CHANGED: case-insensitive, matches the filter
        it.copy(selectedTag = if (same) null else tag) // CHANGED: uses `same`
    }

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

    // NEW: orders the feed for the selected sort mode
    private fun orderFeed(posts: List<InspirationPost>, l: Local, demoteSaved: Boolean): List<InspirationPost> {
        val ordered = when (l.feedSort) {
            FeedSort.Newest -> posts.sortedByDescending { it.createdAt }
            FeedSort.Popular -> posts.sortedWith(
                compareByDescending<InspirationPost> { it.likeCount }.thenByDescending { it.createdAt },
            )
            FeedSort.Random -> posts.shuffled(Random(l.shuffleSeed))
            FeedSort.ForYou -> posts.sortedByDescending { forYouScore(it, l) }
        }
        // Saved posts are only pushed down in the "variety" modes, and not while searching or filtering.
        val mixed = l.feedSort == FeedSort.ForYou || l.feedSort == FeedSort.Random
        if (!demoteSaved || !mixed || l.savedSnapshot.isEmpty()) return ordered
        val head = ordered.filter { it.id !in l.savedSnapshot }.take(FEED_CLEAN_HEAD) // first N unsaved posts on top
        val headIds = head.map { it.id }.toSet()
        return head + ordered.filter { it.id !in headIds } // the rest keep their rank, saved posts included
    }

    // NEW: likes (diminishing returns) + new-post bonus that decays weekly + stable per-post jitter
    private fun forYouScore(p: InspirationPost, l: Local): Double {
        val ageDays = (l.feedTime - p.createdAt).coerceAtLeast(0L) / 86_400_000.0
        val popularity = ln(1.0 + p.likeCount)
        val freshness = 3.0 * exp(-ageDays / 7.0)
        val jitter = Random(l.shuffleSeed xor p.id.hashCode().toLong()).nextDouble() * 1.5
        return popularity + freshness + jitter
    }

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

        private const val FEED_CLEAN_HEAD = 12 // NEW: how many unsaved posts come first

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