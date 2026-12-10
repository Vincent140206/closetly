package vin.pam.closetly.feature.outfit

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import vin.pam.closetly.feature.outfit.data.WardrobeClothingSource
import vin.pam.closetly.feature.outfit.data.repository.FakeOutfitRepository
import vin.pam.closetly.feature.outfit.data.repository.OutfitDraft
import vin.pam.closetly.feature.outfit.model.ClothingCategory
import vin.pam.closetly.feature.wardrobe.data.repository.WardrobeRepository
import vin.pam.closetly.feature.wardrobe.model.ClothingDraft
import vin.pam.closetly.feature.wardrobe.model.ClothingItem
import vin.pam.closetly.feature.wardrobe.model.WardrobeCategory

class WardrobeClothingSourceTest {
    private val wardrobe = TestWardrobe(
        listOf(
            item("a", "Kemeja", WardrobeCategory.Top),
            item("b", "Tas kanvas", WardrobeCategory.Other, size = ""),
            item("c", "Celana lama", WardrobeCategory.Bottom, archived = true),
        ),
    )
    private val source = WardrobeClothingSource(wardrobe)
    private val repository =
        FakeOutfitRepository(clothing = { source.allClothing() }, initialOutfits = emptyList())

    @Test
    fun mapping_keepsOtherCategoryArchiveStatusAndBlankSize() = runBlocking {
        val byId = source.allClothing().associateBy { it.id }
        assertEquals(ClothingCategory.Other, byId.getValue("b").category)
        assertNull(byId.getValue("b").size)
        assertTrue(byId.getValue("c").isArchived)
        assertEquals(1, wardrobe.refreshCount)
    }

    @Test
    fun selectableClothing_comesFromWardrobeWithoutArchivedItems() = runBlocking {
        assertEquals(listOf("a", "b"), repository.getSelectableClothing().map { it.id })
    }

    @Test
    fun outfit_followsLatestWardrobeDataById() = runBlocking {
        val created = repository.createOutfit(OutfitDraft("Kerja", "", listOf("b", "a")))
        wardrobe.state.value =
            wardrobe.state.value.map { if (it.id == "a") it.copy(name = "Kemeja putih") else it }
        val reloaded = repository.getOutfit(created.id)
        assertEquals(listOf("b", "a"), reloaded.items.map { it.id })
        assertEquals("Kemeja putih", reloaded.items[1].name)
    }

    @Test
    fun archivedItem_rejectedForNewOutfitButKeptOnEdit() = runBlocking {
        try {
            repository.createOutfit(OutfitDraft("Baru", "", listOf("c")))
            fail("Pakaian arsip seharusnya ditolak")
        } catch (_: IllegalArgumentException) {
        }

        val created = repository.createOutfit(OutfitDraft("Lama", "", listOf("a")))
        // Pakaian diarsipkan setelah outfit dibuat, lalu outfit diedit.
        wardrobe.state.value =
            wardrobe.state.value.map { if (it.id == "a") it.copy(isArchived = true) else it }
        val updated =
            repository.updateOutfit(created.id, OutfitDraft("Lama", "baru", listOf("a", "b")))
        assertEquals(listOf("a", "b"), updated.items.map { it.id })
    }

    private fun item(
        id: String,
        name: String,
        category: WardrobeCategory,
        size: String = "M",
        archived: Boolean = false,
    ) = ClothingItem(
        id = id, name = name, category = category, color = "Putih", size = size,
        isArchived = archived, createdAt = 0L, updatedAt = 0L,
    )

    private class TestWardrobe(initial: List<ClothingItem>) : WardrobeRepository {
        val state = MutableStateFlow(initial)
        var refreshCount = 0
        override val items: StateFlow<List<ClothingItem>> = state
        override suspend fun refresh(force: Boolean) { refreshCount++ }
        override suspend fun getItem(id: String): ClothingItem = state.value.first { it.id == id }
        override suspend fun createItem(requestId: String, draft: ClothingDraft): ClothingItem = error("tidak dipakai")
        override suspend fun updateItem(id: String, draft: ClothingDraft): ClothingItem = error("tidak dipakai")
        override suspend fun setFavorite(id: String, favorite: Boolean) = Unit
        override suspend fun archiveItem(id: String) = Unit
        override suspend fun restoreItem(id: String) = Unit
    }
}