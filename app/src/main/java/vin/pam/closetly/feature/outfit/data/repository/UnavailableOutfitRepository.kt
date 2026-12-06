package vin.pam.closetly.feature.outfit.data.repository

import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit

/** Dipakai bila Supabase terkonfigurasi tetapi belum ada akun yang login. */
class UnavailableOutfitRepository(private val message: String) : OutfitRepository {
    override suspend fun getOutfits(): List<Outfit> = error(message)
    override suspend fun getOutfit(outfitId: String): Outfit = error(message)
    override suspend fun getSelectableClothing(): List<ClothingOption> = error(message)
    override suspend fun createOutfit(draft: OutfitDraft): Outfit = error(message)
    override suspend fun updateOutfit(outfitId: String, draft: OutfitDraft): Outfit = error(message)
    override suspend fun deleteOutfit(outfitId: String): Unit = error(message)
}