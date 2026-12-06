package vin.pam.closetly.feature.outfit.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.wardrobe.data.repository.WardrobeRepository
import vin.pam.closetly.feature.wardrobe.model.ClothingItem
import vin.pam.closetly.feature.wardrobe.model.WardrobeCategory

/**
 * data ambil dr sini
 */
class WardrobeClothingSource(
    private val wardrobe: WardrobeRepository,
) {
    /**
     * Refresh biasa memakai cache 60 detik milik Wardrobe
     */
    suspend fun allClothing(forceRefresh: Boolean = false): List<ClothingOption> {
        wardrobe.refresh(force = forceRefresh)
        return wardrobe.items.value.map { it.toClothingOption() }
    }

    /** Path foto lokal terbaru per ID pakaian; berubah setelah [loadPhoto] selesai */
    val photoPaths: Flow<Map<String, String?>> = wardrobe.items
        .map { items -> items.associate { it.id to it.imagePath } }
        .distinctUntilChanged()

    /** Mengunduh foto satu pakaian saat thumbnail-nya tampil (ga semua sekaligus). */
    suspend fun loadPhoto(clothingId: String) = wardrobe.loadPhoto(clothingId)
}

internal fun ClothingItem.toClothingOption(): ClothingOption = ClothingOption(
    id = id,
    name = name,
    category = category.toOutfitCategory(),
    color = color,
    size = size.ifBlank { null },
    imagePath = imagePath,
    isArchived = isArchived,
)

internal fun WardrobeCategory.toOutfitCategory(): ClothingCategory = when (this) {
    WardrobeCategory.Top -> ClothingCategory.Top
    WardrobeCategory.Bottom -> ClothingCategory.Bottom
    WardrobeCategory.Shoes -> ClothingCategory.Shoes
    WardrobeCategory.Accessory -> ClothingCategory.Accessory
    WardrobeCategory.Other -> ClothingCategory.Other
}