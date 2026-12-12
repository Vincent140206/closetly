package vin.pam.closetly.feature.wishlist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vin.pam.closetly.feature.wishlist.data.repository.WishlistRepository
import vin.pam.closetly.feature.wishlist.model.WishlistDraft
import vin.pam.closetly.feature.wishlist.ui.WishlistUiState

class WishlistViewModel(private val repository: WishlistRepository) : ViewModel() {
    private val state = MutableStateFlow(WishlistUiState())
    val uiState = state.asStateFlow()
    private var refreshJob: Job? = null
    private val photoJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            repository.items.collect { items ->
                state.update { current ->
                    val validIds = items.filter { next ->
                        next.imagePath != null && current.items.firstOrNull { it.id == next.id }?.imagePath == next.imagePath
                    }.map { it.id }.toSet()
                    current.copy(
                        items = items,
                        localImages = current.localImages.filterKeys { it in validIds },
                        photoErrors = current.photoErrors.filterKeys { it in validIds },
                    )
                }
            }
        }
    }

    fun refresh(force: Boolean = false) {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            state.update { it.copy(isLoading = true, errorMessage = null, photoErrors = emptyMap(),
                localImages = if (force) emptyMap() else it.localImages) }
            try {
                repository.refresh(force)
                state.update { it.copy(items = repository.items.value, hasLoaded = true) }
            } catch (error: TimeoutCancellationException) {
                state.update { it.copy(errorMessage = "Pemuatan terlalu lama. Coba lagi.") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (error: Exception) {
                Log.e("Wishlist", "Refresh gagal", error)
                state.update { it.copy(errorMessage = "Wishlist belum dapat dimuat. Periksa koneksi dan sesi akun.") }
            } finally { state.update { it.copy(isLoading = false) } }
        }
    }

    fun createItem(requestId: String, draft: WishlistDraft) = save {
        val item = repository.createItem(requestId, draft)
        state.update { it.copy(items = repository.items.value, hasLoaded = true, savedItemId = item.id, openItemId = item.id) }
    }

    fun updateItem(id: String, draft: WishlistDraft) = save {
        val item = repository.updateItem(id, draft)
        state.update { it.copy(items = repository.items.value, savedItemId = item.id) }
    }

    fun setPurchased(id: String, purchased: Boolean) = save {
        repository.setPurchased(id, purchased)
        state.update { it.copy(items = repository.items.value) }
    }

    fun deleteItem(id: String) = save {
        repository.deleteItem(id)
        state.update {
            it.copy(items = repository.items.value, deletedItemId = id,
                localImages = it.localImages - id, photoErrors = it.photoErrors - id)
        }
    }

    private fun save(operation: suspend () -> Unit) {
        if (state.value.isSaving) return
        state.update { it.copy(isSaving = true, saveErrorMessage = null, savedItemId = null, deletedItemId = null) }
        viewModelScope.launch {
            try { operation()
            } catch (error: TimeoutCancellationException) {
                state.update { it.copy(saveErrorMessage = "Proses terlalu lama. Coba lagi tanpa menutup form.") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (error: Exception) {
                Log.e("Wishlist", "Perubahan gagal disimpan", error)
                state.update { it.copy(saveErrorMessage = if (error is IllegalArgumentException) {
                    error.message ?: "Periksa kembali isian barang."
                } else { "Perubahan belum tersimpan. Periksa koneksi dan sesi akun, lalu coba lagi." }) }
            } finally { state.update { it.copy(isSaving = false) } }
        }
    }

    fun loadPhoto(id: String, force: Boolean = false) {
        val item = state.value.items.firstOrNull { it.id == id } ?: return
        val path = item.imagePath ?: return
        if (photoJobs[id]?.isActive == true) return
        if (!force && (state.value.localImages[id] != null || state.value.photoErrors[id] != null)) return
        photoJobs[id] = viewModelScope.launch {
            try {
                val local = repository.loadPhoto(id)
                if (local != null) state.update { current ->
                    if (current.items.firstOrNull { it.id == id }?.imagePath != path) current
                    else current.copy(localImages = current.localImages + (id to local), photoErrors = current.photoErrors - id)
                }
            } catch (error: TimeoutCancellationException) { photoFailed(id, path)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (error: Exception) {
                Log.e("Wishlist", "Foto gagal dimuat", error)
                photoFailed(id, path)
            } finally { photoJobs.remove(id) }
        }
    }

    private fun photoFailed(id: String, path: String) {
        state.update { current ->
            if (current.items.firstOrNull { it.id == id }?.imagePath != path) current
            else current.copy(photoErrors = current.photoErrors + (id to "Foto belum dapat dimuat"))
        }
    }

    fun clearSaveResult() {
        if (!state.value.isSaving) state.update {
            it.copy(saveErrorMessage = null, savedItemId = null, deletedItemId = null)
        }
    }

    fun consumeOpenItem() { state.update { it.copy(openItemId = null) } }

    companion object {
        fun factory(repository: WishlistRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(WishlistViewModel::class.java))
                @Suppress("UNCHECKED_CAST")
                return WishlistViewModel(repository) as T
            }
        }
    }
}
