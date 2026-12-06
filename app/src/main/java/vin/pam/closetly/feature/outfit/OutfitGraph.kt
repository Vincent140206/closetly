package vin.pam.closetly.feature.outfit

import io.github.jan.supabase.SupabaseClient
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import vin.pam.closetly.feature.outfit.data.WardrobeClothingSource
import vin.pam.closetly.feature.outfit.data.repository.FakeOutfitRepository
import vin.pam.closetly.feature.outfit.data.repository.OutfitRepository
import vin.pam.closetly.feature.outfit.data.repository.SupabaseOutfitRepository
import vin.pam.closetly.feature.outfit.data.repository.UnavailableOutfitRepository
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit
import vin.pam.closetly.feature.wardrobe.data.repository.WardrobeRepository

class OutfitGraph private constructor(
    accountId: String?,
    wardrobe: WardrobeRepository,
    supabase: SupabaseClient?,
) {
    /** Dipakai juga oleh komponen foto agar thumbnail memuat foto dari Wardrobe. */
    val clothing = WardrobeClothingSource(wardrobe)

    val repository: OutfitRepository = when {
        supabase == null -> FakeOutfitRepository(
            clothing = { clothing.allClothing() },
            initialOutfits = if (accountId == null) DevelopmentOutfits else emptyList(),
        )
        // klo dh ada supabase tp blm login
        accountId == null -> UnavailableOutfitRepository("Login untuk bisa mengaksses outfit.")

        else -> SupabaseOutfitRepository(supabase, accountId, clothing = { clothing.allClothing() })
    }

    companion object {
            private val accounts = ConcurrentHashMap<String, OutfitGraph>()

            fun forAccount(accountId: String?, wardrobe: WardrobeRepository, supabase: SupabaseClient?): OutfitGraph {
                val key = "${accountId ?: "development"}:${System.identityHashCode(wardrobe)}"
                return accounts.computeIfAbsent(key) { OutfitGraph(accountId, wardrobe, supabase) }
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