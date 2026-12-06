package vin.pam.closetly.feature.outfit.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import vin.pam.closetly.feature.outfit.data.dto.OutfitIdRecord
import vin.pam.closetly.feature.outfit.data.dto.OutfitInsert
import vin.pam.closetly.feature.outfit.data.dto.OutfitRecord
import vin.pam.closetly.feature.outfit.data.dto.createdDate
import vin.pam.closetly.feature.outfit.data.dto.orderedItemIds
import vin.pam.closetly.feature.outfit.data.dto.toItemInserts
import vin.pam.closetly.feature.outfit.data.dto.toOutfit
import vin.pam.closetly.feature.outfit.model.ClothingOption
import vin.pam.closetly.feature.outfit.model.Outfit

/**
 * Outfit di tabel `outfits` + `outfit_items` (lihat docs/DATABASE_CONTRACT.md).
 * Data pakaian tidak di-JOIN; diambil dari Digital Wardrobe lewat [clothing].
 *
 * Batasan: tanpa RPC, simpan outfit terdiri dari beberapa request. Bila request
 * kedua gagal, repository mencoba memulihkan (kompensasi), tetapi itu belum
 * seatomik transaksi database. Lihat usulan RPC `save_outfit`.
 */
class SupabaseOutfitRepository(
    private val supabase: SupabaseClient,
    private val userId: String,
    private val clothing: suspend () -> List<ClothingOption>,
) : OutfitRepository {
    private val mutex = Mutex()

    override suspend fun getOutfits(): List<Outfit> = withContext(Dispatchers.IO) {
        requireSession()
        val records = outfitRequest {
            supabase.from(OUTFITS).select(columns = Columns.raw(OutfitRecord.SELECT)) {
                filter { eq("user_id", userId) }
                order("created_at", Order.DESCENDING)
            }.decodeList<OutfitRecord>()
        }
        if (records.isEmpty()) return@withContext emptyList()
        val byId = clothingById()
        records.map { it.toOutfit(byId) }
    }

    override suspend fun getOutfit(outfitId: String): Outfit = withContext(Dispatchers.IO) {
        val record = findRecord(outfitId) ?: throw NoSuchElementException("Outfit tidak ditemukan.")
        record.toOutfit(clothingById())
    }

    override suspend fun getSelectableClothing(): List<ClothingOption> =
        clothing().filterNot { it.isArchived }

    override suspend fun createOutfit(draft: OutfitDraft): Outfit = write {
        val byId = clothingById()
        draft.validated(byId, previousItemIds = emptyList())
        val outfitId = UUID.randomUUID().toString()
        val name = draft.name.trim()
        val description = draft.description.trim()

        outfitRequest {
            supabase.from(OUTFITS).insert(
                OutfitInsert(outfitId, userId, name, description.ifBlank { null }),
            )
        }
        try {
            insertItems(outfitId, draft)
        } catch (error: Throwable) {
            // Kompensasi: jangan tinggalkan outfit tanpa pakaian.
            withContext(NonCancellable) { runCatching { deleteOutfitRow(outfitId) } }
            throw error
        }
        Outfit(
            id = outfitId,
            name = name,
            description = description,
            items = draft.clothingItemIds.mapNotNull { byId[it] },
            createdAt = LocalDate.now(),
        )
    }

    override suspend fun updateOutfit(outfitId: String, draft: OutfitDraft): Outfit = write {
        val existing = findRecord(outfitId) ?: throw NoSuchElementException("Outfit tidak ditemukan.")
        val oldItemIds = existing.orderedItemIds()
        val byId = clothingById()
        draft.validated(byId, previousItemIds = oldItemIds)
        val name = draft.name.trim()
        val description = draft.description.trim()

        replaceItems(outfitId, newDraft = draft, oldItemIds = oldItemIds)
        outfitRequest {
            supabase.from(OUTFITS).update(
                update = {
                    set("name", name)
                    set("description", description.ifBlank { null })
                    set("updated_at", Instant.now().toString())
                },
                request = {
                    filter {
                        eq("id", outfitId)
                        eq("user_id", userId)
                    }
                },
            )
        }
        Outfit(
            id = outfitId,
            name = name,
            description = description,
            items = draft.clothingItemIds.mapNotNull { byId[it] },
            createdAt = existing.createdDate(),
        )
    }

    override suspend fun deleteOutfit(outfitId: String) = write {
        val deleted = try {
            deleteOutfitRow(outfitId)
        } catch (error: OutfitRemoteException) {
            // FK ON DELETE RESTRICT dari outfit_plans / wear_history.
            if (error.postgresCode == FOREIGN_KEY_VIOLATION) throw OutfitInUseException()
            throw error
        }
        if (deleted.isEmpty()) throw NoSuchElementException("Outfit tidak ditemukan.")
    }

    // ---------- bantuan internal ----------

    private suspend fun findRecord(outfitId: String): OutfitRecord? {
        requireSession()
        return outfitRequest {
            supabase.from(OUTFITS).select(columns = Columns.raw(OutfitRecord.SELECT)) {
                filter {
                    eq("id", outfitId)
                    eq("user_id", userId)
                }
            }.decodeSingleOrNull<OutfitRecord>()
        }
    }

    private suspend fun insertItems(outfitId: String, draft: OutfitDraft) {
        outfitRequest { supabase.from(OUTFIT_ITEMS).insert(draft.toItemInserts(outfitId, userId)) }
    }

    /** Ganti seluruh item; bila insert baru gagal, item lama dipasang kembali. */
    private suspend fun replaceItems(outfitId: String, newDraft: OutfitDraft, oldItemIds: List<String>) {
        outfitRequest {
            supabase.from(OUTFIT_ITEMS).delete {
                filter {
                    eq("outfit_id", outfitId)
                    eq("user_id", userId)
                }
            }
        }
        try {
            insertItems(outfitId, newDraft)
        } catch (error: Throwable) {
            withContext(NonCancellable) {
                runCatching { insertItems(outfitId, newDraft.copy(clothingItemIds = oldItemIds)) }
            }
            throw error
        }
    }

    private suspend fun deleteOutfitRow(outfitId: String): List<OutfitIdRecord> = outfitRequest {
        supabase.from(OUTFITS).delete {
            select(columns = Columns.raw("id"))
            filter {
                eq("id", outfitId)
                eq("user_id", userId)
            }
        }.decodeList<OutfitIdRecord>()
    }

    private suspend fun clothingById(): Map<String, ClothingOption> = clothing().associateBy { it.id }

    private fun requireSession() {
        check(supabase.auth.currentUserOrNull()?.id == userId) {
            "Sesi pengguna berubah. Masuk kembali untuk mengakses outfit."
        }
    }

    /** Operasi tulis dijalankan satu per satu dan di thread IO. */
    private suspend fun <T> write(block: suspend () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            requireSession()
            block()
        }
    }

    companion object {
        private const val OUTFITS = "outfits"
        private const val OUTFIT_ITEMS = "outfit_items"
    }
}