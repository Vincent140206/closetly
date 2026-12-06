package vin.pam.closetly.feature.outfit.data.repository

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit
import java.time.LocalDate
import java.util.UUID

/**
 * Outfit masih in-memory (hilang saat aplikasi ditutup), tetapi pakaian dibaca dari [clothing].
 * Di aplikasi, [clothing] = Digital Wardrobe (lihat OutfitGraph); di unit test = [SampleWardrobe].
 *
 * Outfit hanya menyimpan ID pakaian, persis seperti `outfit_items.clothing_item_id`.
 * Detail pakaian di-resolve ulang setiap kali dibaca, jadi nama/foto/status arsip selalu
 * mengikuti Wardrobe. Ganti dengan SupabaseOutfitRepository setelah schema diverifikasi.
 */
class FakeOutfitRepository(
    private val clothing: suspend () -> List<ClothingOption> = { SampleWardrobe },
    initialOutfits: List<Outfit> = SampleOutfits,
) : OutfitRepository {

    private data class StoredOutfit(
        val id: String,
        val name: String,
        val description: String,
        val itemIds: List<String>,
        val createdAt: LocalDate,
    )

    private val mutex = Mutex()
    private var outfits: List<StoredOutfit> = initialOutfits.map { outfit ->
        StoredOutfit(outfit.id, outfit.name, outfit.description, outfit.items.map { it.id }, outfit.createdAt)
    }

    override suspend fun getOutfits(): List<Outfit> {
        val stored = outfits
        if (stored.isEmpty()) return emptyList()
        val byId = clothingById()
        return stored.map { it.resolve(byId) }
    }

    override suspend fun getOutfit(outfitId: String): Outfit =
        findStored(outfitId).resolve(clothingById())

    override suspend fun getSelectableClothing(): List<ClothingOption> =
        clothing().filterNot { it.isArchived }

    override suspend fun createOutfit(draft: OutfitDraft): Outfit {
        val byId = clothingById()
        val stored = draft.validated(byId, previousItemIds = emptyList())
            .toStored(id = UUID.randomUUID().toString(), createdAt = LocalDate.now())
        mutex.withLock { outfits = listOf(stored) + outfits }
        return stored.resolve(byId)
    }

    override suspend fun updateOutfit(outfitId: String, draft: OutfitDraft): Outfit {
        val existing = findStored(outfitId)
        val byId = clothingById()
        val stored = draft.validated(byId, previousItemIds = existing.itemIds)
            .toStored(id = outfitId, createdAt = existing.createdAt)
        mutex.withLock { outfits = outfits.map { if (it.id == outfitId) stored else it } }
        return stored.resolve(byId)
    }

    override suspend fun deleteOutfit(outfitId: String) {
        findStored(outfitId)
        mutex.withLock { outfits = outfits.filterNot { it.id == outfitId } }
    }

    private suspend fun clothingById(): Map<String, ClothingOption> = clothing().associateBy { it.id }

    private fun findStored(outfitId: String): StoredOutfit =
        outfits.firstOrNull { it.id == outfitId } ?: throw NoSuchElementException("Outfit tidak ditemukan.")

    /** ID pakaian yang tidak lagi ada di lemari dilewati agar layar tetap bisa dibuka. */
    private fun StoredOutfit.resolve(byId: Map<String, ClothingOption>): Outfit = Outfit(
        id = id,
        name = name,
        description = description,
        items = itemIds.mapNotNull { byId[it] },
        createdAt = createdAt,
    )

    private fun OutfitDraft.validated(
        byId: Map<String, ClothingOption>,
        previousItemIds: List<String>,
    ): OutfitDraft {
        require(name.isNotBlank()) { "Nama outfit wajib diisi." }
        require(clothingItemIds.isNotEmpty()) { "Pilih minimal satu pakaian." }
        val items = clothingItemIds.map { itemId ->
            byId[itemId] ?: throw IllegalArgumentException("Pakaian tidak ditemukan di lemari.")
        }
        // Item arsip tidak boleh baru dipilih; pada edit, item lama yang kini
        // diarsipkan dibiarkan agar outfit lama tidak rusak.
        require(items.none { it.isArchived && it.id !in previousItemIds }) {
            "Pakaian yang diarsipkan tidak dapat dipilih."
        }
        return this
    }

    private fun OutfitDraft.toStored(id: String, createdAt: LocalDate) = StoredOutfit(
        id = id,
        name = name.trim(),
        description = description.trim(),
        itemIds = clothingItemIds,
        createdAt = createdAt,
    )

    companion object {
        val SampleWardrobe = listOf(
            ClothingOption("w1", "White Oversized Shirt", ClothingCategory.Top, "Putih", "L", null),
            ClothingOption("w2", "Cropped Tee", ClothingCategory.Top, "Hitam", "M", null),
            ClothingOption("w3", "Linen Blouse", ClothingCategory.Top, "Beige", "M", null),
            ClothingOption("w4", "Striped Shirt", ClothingCategory.Top, "Biru", "L", null),
            ClothingOption("w5", "Dark Blue Jeans", ClothingCategory.Bottom, "Biru Tua", "30", null),
            ClothingOption("w6", "Pleated Skirt", ClothingCategory.Bottom, "Terakota", "M", null),
            ClothingOption("w7", "Chino Pants", ClothingCategory.Bottom, "Krem", "30", null, isArchived = true),
            ClothingOption("w8", "White Sneakers", ClothingCategory.Shoes, "Putih", "40", null),
            ClothingOption("w9", "Loafers", ClothingCategory.Shoes, "Cokelat", "40", null),
            ClothingOption("w10", "Gold Necklace", ClothingCategory.Accessory, "Emas", null, null),
            ClothingOption("w11", "Leather Belt", ClothingCategory.Accessory, "Cokelat", "M", null, isArchived = true),
        )

        private fun sample(vararg ids: String) = ids.map { id -> SampleWardrobe.first { it.id == id } }

        val SampleOutfits = listOf(
            Outfit("o1", "Casual Weekend", "Tampilan santai namun tetap terlihat rapi untuk sabtu pagi.", sample("w1", "w5", "w8")),
            Outfit("o2", "Office Minimalist", "Profesional tapi tetap nyaman seharian.", sample("w3", "w5", "w9", "w10")),
            Outfit("o3", "Coffee Date", "Vibe hangat cafe estetik", sample("w4", "w6")),
            Outfit("o4", "Night Out", "Gaya edgy yang berani.", sample("w2", "w5", "w8")),
        )
    }
}
