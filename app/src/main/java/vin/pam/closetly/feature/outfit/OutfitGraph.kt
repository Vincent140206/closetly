package vin.pam.closetly.feature.outfit

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import vin.pam.closetly.feature.outfit.data.WardrobeClothingSource
import vin.pam.closetly.feature.outfit.data.repository.FakeOutfitRepository
import vin.pam.closetly.feature.outfit.data.repository.OutfitRepository
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit
import vin.pam.closetly.feature.wardrobe.data.repository.WardrobeRepository

/**
 * Factory lokal fitur, satu graph per akun (mengikuti pola WardrobeGraph.forAccount).
 * Jangan didaftarkan ke AppContainer sebelum benar-benar jadi dependency lintas fitur.
 *
 * Saat Supabase siap, cukup ganti isi [repository]:
 *   SupabaseOutfitRepository(client, accountId, clothing)  // fallback Unavailable bila null
 */
class OutfitGraph private constructor(
    accountId: String?,
    wardrobe: WardrobeRepository,
    isDevelopment: Boolean,
) {
    /** Dipakai juga oleh komponen foto agar thumbnail memuat foto dari Wardrobe. */
    val clothing = WardrobeClothingSource(wardrobe)

    val repository: OutfitRepository = FakeOutfitRepository(
        clothing = { clothing.allClothing() },
        // Akun sungguhan mulai kosong: ID sample tidak ada di lemari Supabase.
        initialOutfits = if (accountId == null && isDevelopment) DevelopmentOutfits else emptyList(),
    )

    companion object {
        private val accounts = ConcurrentHashMap<String, OutfitGraph>()

        /**
         * [wardrobe] wajib instance dari `WardrobeGraph.forAccount(...)` untuk akun yang sama.
         * [isDevelopment] = Supabase belum dikonfigurasi (mode demo lokal tanpa akun).
         */
        fun forAccount(accountId: String?, wardrobe: WardrobeRepository, isDevelopment: Boolean): OutfitGraph {
            val key = "${accountId ?: "development"}:${System.identityHashCode(wardrobe)}"
            return accounts.computeIfAbsent(key) { OutfitGraph(accountId, wardrobe, isDevelopment) }
        }

        /**
         * Repository data contoh tanpa Wardrobe. Hanya dipertahankan untuk test lama
         * (mis. PlannerFlowTest yang membaca nama outfit pertama); aplikasi memakai [forAccount].
         */
        val repository: OutfitRepository by lazy { FakeOutfitRepository() }

        /**
         * Outfit demo untuk mode pengembangan. ID mengikuti pakaian demo di
         * WardrobeGraph.developmentItems ("wardrobe-demo-<key>"). Nama sama dengan
         * FakeOutfitRepository.SampleOutfits agar test Planner tetap cocok.
         * Detail item di sini hanya placeholder: yang dipakai cuma ID-nya.
         */
        private val DevelopmentOutfits: List<Outfit> by lazy {
            fun demo(key: String) = ClothingOption(
                id = UUID.nameUUIDFromBytes("wardrobe-demo-$key".toByteArray()).toString(),
                name = "", category = ClothingCategory.Other, color = "", size = null, imagePath = null,
            )
            FakeOutfitRepository.SampleOutfits.zip(
                listOf(
                    listOf("denim", "skirt", "sneakers"),
                    listOf("sweater", "skirt", "sneakers"),
                    listOf("sweater", "skirt"),
                    listOf("denim", "sneakers"),
                ),
            ) { sample, keys -> sample.copy(items = keys.map(::demo)) }
        }
    }
}