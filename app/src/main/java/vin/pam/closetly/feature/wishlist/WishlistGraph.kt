package vin.pam.closetly.feature.wishlist

import android.content.Context
import io.github.jan.supabase.SupabaseClient
import java.util.concurrent.ConcurrentHashMap
import vin.pam.closetly.feature.wishlist.data.repository.SupabaseWishlistDataSource
import vin.pam.closetly.feature.wishlist.data.repository.SupabaseWishlistRepository
import vin.pam.closetly.feature.wishlist.data.repository.UnavailableWishlistRepository
import vin.pam.closetly.feature.wishlist.data.repository.WishlistRepository
import vin.pam.closetly.feature.wishlist.photo.WishlistPhotoFiles

class WishlistGraph(context: Context, accountId: String?, supabase: SupabaseClient?) {
    private val application = context.applicationContext
    private val key = "${application.filesDir.absolutePath}:${accountId ?: "signed-out"}:${System.identityHashCode(supabase)}"

    // Instance repository tetap sama saat Activity dibuat ulang; akun berbeda mendapat instance berbeda.
    val repository: WishlistRepository = repositories.computeIfAbsent(key) {
        when {
            accountId.isNullOrBlank() -> UnavailableWishlistRepository("Masuk ke akun untuk mengakses Wishlist.")
            supabase == null -> UnavailableWishlistRepository("Konfigurasi Supabase belum tersedia untuk Wishlist.")
            else -> SupabaseWishlistRepository(
                remote = SupabaseWishlistDataSource(supabase), userId = accountId,
                photos = WishlistPhotoFiles(application),
            )
        }
    }

    private companion object {
        val repositories = ConcurrentHashMap<String, WishlistRepository>()
    }
}
