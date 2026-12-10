package vin.pam.closetly.feature.outfit

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vin.pam.closetly.feature.outfit.data.dto.OutfitItemRecord
import vin.pam.closetly.feature.outfit.data.dto.OutfitRecord
import vin.pam.closetly.feature.outfit.data.dto.orderedItemIds
import vin.pam.closetly.feature.outfit.data.dto.toItemInserts
import vin.pam.closetly.feature.outfit.data.dto.toOutfit
import vin.pam.closetly.feature.outfit.data.repository.OutfitDraft
import vin.pam.closetly.feature.outfit.data.repository.isForeignKeyViolation
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.outfit.model.ClothingOption

class OutfitSupabaseMappingTest {
    private val shirt = ClothingOption("a", "Kemeja", ClothingCategory.Top, "Putih", "M", null)

    @Test
    fun orderedItemIds_followsPositionNotResponseOrder() {
        val record = OutfitRecord(
            "o", "u", "Kerja", null, null,
            listOf(OutfitItemRecord("b", 1), OutfitItemRecord("a", 0)),
        )
        assertEquals(listOf("a", "b"), record.orderedItemIds())
    }

    @Test
    fun toOutfit_mapsNullDescriptionSkipsMissingClothingAndUsesLocalDate() {
        val record = OutfitRecord(
            "o", "u", "Kerja", null, "2026-12-05T20:30:00.123456+00:00",
            listOf(OutfitItemRecord("a", 0), OutfitItemRecord("hilang", 1)),
        )
        val outfit = record.toOutfit(mapOf("a" to shirt), ZoneId.of("Asia/Jakarta"))
        assertEquals("", outfit.description)
        assertEquals(listOf("a"), outfit.items.map { it.id })
        // 20.30 UTC tanggal 5 = 03.30 WIB tanggal 6
        assertEquals(LocalDate.of(2026, 12, 6), outfit.createdAt)
    }

    @Test
    fun toItemInserts_keepsSelectedOrderAsPosition() {
        var counter = 0
        val rows = OutfitDraft("Kerja", "", listOf("b", "a"))
            .toItemInserts(outfitId = "o", userId = "u") { "id${counter++}" }
        assertEquals(listOf("b" to 0, "a" to 1), rows.map { it.clothingItemId to it.position })
        assertTrue(rows.all { it.outfitId == "o" && it.userId == "u" })
    }

    @Test
    fun foreignKeyViolation_isDetectedByCodeOrMessage() {
        assertTrue(isForeignKeyViolation("23503", null))
        assertTrue(isForeignKeyViolation(null, "update or delete on table \"outfits\" violates foreign key constraint"))
        assertFalse(isForeignKeyViolation("23505", "duplicate key value violates unique constraint"))
    }
}