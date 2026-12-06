package vin.pam.closetly.feature.outfit.data.repository

import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import kotlin.time.Duration.Companion.milliseconds

/** Error jaringan/database yang sudah diterjemahkan; [postgresCode] dipakai untuk kasus khusus (FK). */
internal class OutfitRemoteException(
    message: String,
    cause: Throwable,
    val postgresCode: String? = null,
) : IllegalStateException(message, cause)

internal const val FOREIGN_KEY_VIOLATION = "23503"

internal fun isForeignKeyViolation(code: String?, message: String?): Boolean =
    code == FOREIGN_KEY_VIOLATION || message?.contains("foreign key", ignoreCase = true) == true

internal suspend fun <T> outfitRequest(timeoutMillis: Long = 30_000, block: suspend () -> T): T = try {
    withTimeout(timeoutMillis.milliseconds) { block() }
} catch (error: TimeoutCancellationException) {
    currentCoroutineContext().ensureActive()
    throw OutfitRemoteException("Koneksi terlalu lama merespons. Periksa internet lalu coba lagi.", error)
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (error: Exception) {
    val code = (error as? PostgrestRestException)?.code
    val fkCode = if (isForeignKeyViolation(code, error.message)) FOREIGN_KEY_VIOLATION else code
    val message = when (error) {
        is RestException -> outfitHttpErrorMessage(error.statusCode)
        is SerializationException -> "Data outfit belum dapat dibaca. Perbarui aplikasi atau hubungi pengelola."
        is SocketTimeoutException, is HttpRequestTimeoutException -> "Koneksi terlalu lama merespons. Periksa internet lalu coba lagi."
        is IOException -> "Tidak dapat terhubung. Periksa koneksi internet lalu coba lagi."
        else -> "Permintaan outfit belum berhasil. Coba lagi."
    }
    throw OutfitRemoteException(message, error, postgresCode = fkCode)
}

internal fun outfitHttpErrorMessage(status: Int): String = when (status) {
    401 -> "Sesi login tidak berlaku. Masuk kembali untuk mengakses outfit."
    403 -> "Akun ini belum memiliki akses ke outfit. Hubungi pengelola jika masalah berlanjut."
    404 -> "Outfit tidak ditemukan. Muat ulang koleksi."
    409 -> "Outfit tidak dapat disimpan karena konflik data. Muat ulang lalu coba lagi."
    429 -> "Terlalu banyak permintaan. Tunggu sebentar lalu coba lagi."
    400, 422 -> "Data outfit ditolak. Periksa isian lalu coba lagi."
    in 500..599 -> "Layanan outfit sedang bermasalah. Coba lagi beberapa saat."
    else -> "Permintaan outfit belum berhasil. Coba lagi."
}