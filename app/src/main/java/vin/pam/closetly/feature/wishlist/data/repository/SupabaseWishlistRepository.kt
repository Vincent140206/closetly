package vin.pam.closetly.feature.wishlist.data.repository

import java.math.BigDecimal
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import vin.pam.closetly.feature.wishlist.data.dto.WishlistItemInsert
import vin.pam.closetly.feature.wishlist.data.dto.WishlistItemRecord
import vin.pam.closetly.feature.wishlist.model.WishlistDraft
import vin.pam.closetly.feature.wishlist.model.WishlistItem
import vin.pam.closetly.feature.wishlist.photo.WishlistPhotoFiles

class SupabaseWishlistRepository(
    private val remote: SupabaseWishlistDataSource,
    private val userId: String,
    private val photos: WishlistPhotoFiles,
) : WishlistRepository {
    private val mutex = Mutex()
    private val photoMutex = Mutex()
    private val state = MutableStateFlow<List<WishlistItem>>(emptyList())
    override val items = state.asStateFlow()
    private var refreshedAt: Long? = null

    override suspend fun refresh(force: Boolean) {
        operation {
            val last = refreshedAt
            if (!force && last != null && elapsedMillis() - last in 0 until 60_000L) return@operation
            refreshedAt = null
            val loaded = mutableListOf<WishlistItem>()
            var after: String? = null
            do {
                val page = remote.listPage(userId, after, 200)
                page.forEach { record -> loaded.add(toItem(record)) }
                val lastId = page.lastOrNull()?.id
                check(page.isEmpty() || lastId != after) { "Daftar Wishlist tidak dapat dimuat." }
                after = lastId
            } while (page.size == 200)
            requireSession()
            state.value = loaded.sortedByDescending { it.createdAt }
            refreshedAt = elapsedMillis()
        }
    }

    override suspend fun createItem(requestId: String, draft: WishlistDraft): WishlistItem = operation {
        UUID.fromString(requestId)
        val valid = validate(draft)
        val existing = remote.find(userId, requestId)
        if (existing != null) return@operation publish(toItem(existing))
        val path = uploadPhoto(requestId, valid.localImagePath)
        val insert = WishlistItemInsert(
            id = requestId, userId = userId, name = valid.name, category = valid.category,
            estimatedPrice = valid.estimatedPrice?.let { JsonPrimitive(it) },
            store = valid.store, productUrl = valid.productUrl, priority = valid.priority, imagePath = path,
        )
        val record = try {
            remote.insert(insert)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            val committed = try {
                remote.find(userId, requestId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) { null }
            committed ?: throw error
        }
        publish(toItem(record))
    }

    override suspend fun updateItem(id: String, draft: WishlistDraft): WishlistItem = operation {
        val valid = validate(draft)
        val existing = remote.find(userId, id) ?: error("Barang tidak ditemukan. Muat ulang Wishlist.")
        val path = if (valid.replacePhoto) uploadPhoto(id, valid.localImagePath) else existing.imagePath
        val values = buildJsonObject {
            put("name", valid.name)
            put("category", valid.category)
            put("estimated_price", valid.estimatedPrice?.let { JsonPrimitive(it) } ?: JsonNull)
            put("store", valid.store?.let { JsonPrimitive(it) } ?: JsonNull)
            put("product_url", valid.productUrl?.let { JsonPrimitive(it) } ?: JsonNull)
            put("priority", valid.priority)
            put("image_path", path?.let { JsonPrimitive(it) } ?: JsonNull)
            put("updated_at", Instant.now().toString())
        }
        publish(toItem(remote.update(userId, id, values)))
    }

    override suspend fun setPurchased(id: String, purchased: Boolean): WishlistItem = operation {
        val values = buildJsonObject {
            put("is_purchased", purchased)
            put("updated_at", Instant.now().toString())
        }
        publish(toItem(remote.update(userId, id, values)))
    }

    override suspend fun deleteItem(id: String) {
        operation {
            remote.delete(userId, id)
            requireSession()
            state.value = state.value.filterNot { it.id == id }
            refreshedAt = null
            // Object foto tidak otomatis dihapus: kegagalan respons dapat bersifat ambigu.
        }
    }

    override suspend fun loadPhoto(id: String): String? = withContext(Dispatchers.IO) {
        photoMutex.withLock {
            requireSession()
            val path = state.value.firstOrNull { it.id == id }?.imagePath ?: return@withLock null
            val local = photos.cachePhoto(userId, path) { remote.downloadPhoto(userId, path) }
            requireSession()
            local
        }
    }

    private suspend fun uploadPhoto(id: String, localPath: String?): String? {
        if (localPath.isNullOrBlank()) return null
        val bytes = photos.prepareUpload(localPath)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val path = "$userId/wishlist/$id/$digest.png"
        requireSession()
        remote.uploadPhoto(userId, path, bytes)
        return path
    }

    private fun validate(draft: WishlistDraft): WishlistDraft {
        val result = draft.copy(
            name = draft.name.trim(), category = draft.category.trim(), priority = draft.priority.trim(),
            store = draft.store?.trim()?.takeIf { it.isNotEmpty() },
            productUrl = draft.productUrl?.trim()?.takeIf { it.isNotEmpty() },
        )
        require(result.name.codePointCount(0, result.name.length) in 1..120) { "Nama barang harus 1–120 karakter." }
        require(result.category.codePointCount(0, result.category.length) in 1..60) { "Kategori harus 1–60 karakter." }
        require(result.priority in setOf("low", "medium", "high")) { "Prioritas pembelian tidak valid." }
        result.estimatedPrice?.let { price ->
            require(price >= BigDecimal.ZERO && price <= BigDecimal("9999999999.99")) {
                "Harga harus antara Rp0 dan Rp9.999.999.999,99."
            }
            require(price.stripTrailingZeros().scale() <= 2) { "Harga maksimal dua angka desimal." }
        }
        return result
    }

    private fun toItem(record: WishlistItemRecord): WishlistItem {
        requireSession()
        check(record.userId == userId) { "Data Wishlist tidak sesuai dengan akun." }
        return record.toDomain()
    }

    private fun publish(item: WishlistItem): WishlistItem {
        requireSession()
        check(item.userId == userId)
        state.value = (state.value.filterNot { it.id == item.id } + item).sortedByDescending { it.createdAt }
        refreshedAt = null
        return item
    }

    private fun requireSession() {
        if (remote.currentUserId() != userId) {
            state.value = emptyList()
            refreshedAt = null
            error("Sesi pengguna berubah. Masuk kembali untuk mengakses Wishlist.")
        }
    }

    private suspend fun <T> operation(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            requireSession()
            try {
                block().also { requireSession() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                requireSession()
                throw error
            }
        }
    }

    private fun elapsedMillis(): Long = System.nanoTime() / 1_000_000L
}
