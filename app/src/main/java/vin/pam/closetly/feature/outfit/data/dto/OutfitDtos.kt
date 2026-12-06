package vin.pam.closetly.feature.outfit.data.dto

import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import vin.pam.closetly.feature.outfit.data.repository.OutfitDraft
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit

/** Satu baris `outfits` beserta item-nya (embed PostgREST lewat FK outfit_items.outfit_id). */
@Serializable
data class OutfitRecord(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val description: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("outfit_items") val items: List<OutfitItemRecord> = emptyList(),
) {
    companion object {
        const val SELECT = "id,user_id,name,description,created_at,outfit_items(clothing_item_id,position)"
    }
}

@Serializable
data class OutfitItemRecord(
    @SerialName("clothing_item_id") val clothingItemId: String,
    val position: Int,
)

@Serializable
data class OutfitInsert(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val description: String?,
)

@Serializable
data class OutfitItemInsert(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("outfit_id") val outfitId: String,
    @SerialName("clothing_item_id") val clothingItemId: String,
    val position: Int,
)

/** Hanya untuk membaca hasil delete (baris yang benar-benar terhapus). */
@Serializable
data class OutfitIdRecord(val id: String)

/** ID pakaian terurut berdasarkan `position`, bukan urutan respons server. */
fun OutfitRecord.orderedItemIds(): List<String> =
    items.sortedBy { it.position }.map { it.clothingItemId }

/** `created_at` (timestamptz, UTC) → tanggal lokal pengguna. */
fun OutfitRecord.createdDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    createdAt
        ?.let { runCatching { OffsetDateTime.parse(it).atZoneSameInstant(zone).toLocalDate() }.getOrNull() }
        ?: LocalDate.now(zone)

/** Gabungkan baris outfit dengan data pakaian terbaru dari Wardrobe. */
fun OutfitRecord.toOutfit(
    clothingById: Map<String, ClothingOption>,
    zone: ZoneId = ZoneId.systemDefault(),
): Outfit = Outfit(
    id = id,
    name = name,
    description = description.orEmpty(),
    items = orderedItemIds().mapNotNull { clothingById[it] },
    createdAt = createdDate(zone),
)

/** Urutan pilihan di form menjadi kolom `position` (0, 1, 2, ...). */
fun OutfitDraft.toItemInserts(
    outfitId: String,
    userId: String,
    newId: () -> String = { UUID.randomUUID().toString() },
): List<OutfitItemInsert> = clothingItemIds.mapIndexed { index, clothingId ->
    OutfitItemInsert(newId(), userId, outfitId, clothingId, position = index)
}