package vin.pam.closetly.feature.wishlist.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WishlistPhotoFiles(context: Context) {
    private val application = context.applicationContext

    suspend fun prepareUpload(localImagePath: String): ByteArray = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(localImagePath).use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Foto tidak dapat dibaca. Pilih ulang fotonya." }
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = openStream(localImagePath).use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Foto tidak dapat dibaca.")
        try {
            val bytes = ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "Foto gagal diproses." }
                output.toByteArray()
            }
            require(bytes.size <= MAX_BYTES) { "Foto hasil pemrosesan melebihi 5 MiB. Pilih foto lain." }
            bytes
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun cachePhoto(userId: String, objectPath: String, download: suspend () -> ByteArray): String =
        withContext(Dispatchers.IO) {
            require(objectPath.startsWith("$userId/")) { "Foto bukan milik akun ini." }
            val directory = File(application.cacheDir, "wishlist/${digest(userId)}")
            check(directory.isDirectory || directory.mkdirs()) { "Cache foto tidak dapat dibuat." }
            val target = File(directory, "${digest(objectPath)}.png")
            if (!target.isFile || target.length() == 0L) {
                val bytes = download()
                require(bytes.isNotEmpty() && bytes.size <= MAX_BYTES) { "Ukuran foto tidak valid." }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                require(bounds.outWidth > 0 && bounds.outHeight > 0) { "File foto tidak dapat dibaca." }
                val temporary = File.createTempFile("photo-", ".tmp", directory)
                try {
                    temporary.writeBytes(bytes)
                    check(temporary.renameTo(target)) { "Foto belum dapat disimpan di cache." }
                } finally {
                    temporary.delete()
                }
            }
            Uri.fromFile(target).toString()
        }

    private fun openStream(path: String): InputStream {
        val uri = Uri.parse(path)
        return when (uri.scheme) {
            null -> File(path).inputStream()
            "content", "file", "android.resource" -> application.contentResolver.openInputStream(uri)
                ?: error("Foto tidak dapat dibuka. Pilih ulang fotonya.")
            else -> error("Sumber foto tidak didukung.")
        }
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}
