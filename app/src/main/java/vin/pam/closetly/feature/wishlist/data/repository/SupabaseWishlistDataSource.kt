package vin.pam.closetly.feature.wishlist.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import vin.pam.closetly.feature.wishlist.data.dto.WishlistItemInsert
import vin.pam.closetly.feature.wishlist.data.dto.WishlistItemRecord

class SupabaseWishlistDataSource(private val supabase: SupabaseClient) {
    fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    private fun requireAccount(userId: String) {
        check(currentUserId() == userId) {
            "Sesi pengguna berubah. Masuk kembali untuk mengakses Wishlist."
        }
    }

    suspend fun listPage(userId: String, afterId: String? = null, pageSize: Int = 200): List<WishlistItemRecord> {
        require(pageSize in 1..200)
        requireAccount(userId)
        val result = withTimeout(60_000L) {
            supabase.from(TABLE).select(columns = COLUMNS) {
                filter {
                    eq("user_id", userId)
                    if (afterId != null) gt("id", afterId)
                }
                order("id", Order.ASCENDING)
                limit(pageSize.toLong())
            }.decodeList<WishlistItemRecord>()
        }
        requireAccount(userId)
        return result
    }

    suspend fun find(userId: String, id: String): WishlistItemRecord? {
        requireAccount(userId)
        val result = withTimeout(60_000L) {
            supabase.from(TABLE).select(columns = COLUMNS) {
                filter { eq("id", id); eq("user_id", userId) }
            }.decodeSingleOrNull<WishlistItemRecord>()
        }
        requireAccount(userId)
        return result
    }

    suspend fun insert(item: WishlistItemInsert): WishlistItemRecord {
        requireAccount(item.userId)
        val result = withTimeout(60_000L) {
            supabase.from(TABLE).insert(item) {
                select(columns = COLUMNS)
            }.decodeSingle<WishlistItemRecord>()
        }
        requireAccount(item.userId)
        check(result.userId == item.userId && result.id == item.id)
        return result
    }

    suspend fun update(userId: String, id: String, values: JsonObject): WishlistItemRecord {
        requireAccount(userId)
        val result = withTimeout(60_000L) {
            supabase.from(TABLE).update(values) {
                select(columns = COLUMNS)
                filter { eq("id", id); eq("user_id", userId) }
            }.decodeSingleOrNull<WishlistItemRecord>()
        }
        requireAccount(userId)
        return result ?: error("Barang tidak ditemukan. Muat ulang Wishlist.")
    }

    suspend fun delete(userId: String, id: String) {
        requireAccount(userId)
        withTimeout(60_000L) {
            supabase.from(TABLE).delete {
                filter { eq("id", id); eq("user_id", userId) }
            }
        }
        requireAccount(userId)
        check(find(userId, id) == null) { "Barang belum terhapus. Coba lagi." }
    }

    suspend fun uploadPhoto(userId: String, objectPath: String, png: ByteArray) {
        requireAccount(userId)
        require(objectPath.startsWith("$userId/wishlist/") && objectPath.endsWith(".png")) {
            "Lokasi foto tidak sesuai dengan akun."
        }
        require(png.isNotEmpty() && png.size <= 5 * 1024 * 1024) { "Foto maksimal 5 MiB." }
        withTimeout(90_000L) {
            supabase.storage.from(BUCKET).upload(objectPath, png) {
                contentType = ContentType.Image.PNG
                upsert = true
            }
        }
        requireAccount(userId)
    }

    suspend fun downloadPhoto(userId: String, objectPath: String): ByteArray {
        requireAccount(userId)
        require(objectPath.startsWith("$userId/")) { "Foto bukan milik akun ini." }
        val result = withTimeout(60_000L) {
            supabase.storage.from(BUCKET).downloadAuthenticated(objectPath)
        }
        requireAccount(userId)
        return result
    }

    private companion object {
        const val TABLE = "fashion_wishlist"
        const val BUCKET = "closetly-images"
        val COLUMNS = Columns.list(
            "id", "user_id", "name", "category", "estimated_price", "store",
            "product_url", "priority", "is_purchased", "image_path", "created_at", "updated_at",
        )
    }
}
