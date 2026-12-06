package vin.pam.closetly.feature.outfit.data.repository

import vin.pam.closetly.feature.outfit.model.ClothingOption

/**
 * Aturan draft outfit:
 * nama wajib, minimal 1 pakaian, pakaian harus ada di lemari, dan pakaian arsip
 * tidak boleh baru dipilih (item arsip lama boleh tetap ada saat edit).
 */
internal fun OutfitDraft.validated(
    clothingById: Map<String, ClothingOption>,
    previousItemIds: List<String>,
): OutfitDraft {
    require(name.isNotBlank()) { "Nama outfit wajib diisi." }
    require(clothingItemIds.isNotEmpty()) { "Pilih minimal satu pakaian." }
    val items = clothingItemIds.map { itemId ->
        clothingById[itemId] ?: throw IllegalArgumentException("Pakaian tidak ditemukan di lemari.")
    }
    require(items.none { it.isArchived && it.id !in previousItemIds }) {
        "Pakaian yang diarsipkan tidak dapat dipilih."
    }
    return this
}