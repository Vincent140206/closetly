package vin.pam.closetly.feature.outfit.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import vin.pam.closetly.feature.outfit.data.WardrobeClothingSource
import vin.pam.closetly.feature.outfit.model.ClothingOption

val LocalClothingPhotos = staticCompositionLocalOf<WardrobeClothingSource?> { null }

@Composable
internal fun rememberClothingPhotoPath(item: ClothingOption): String? {
    val source = LocalClothingPhotos.current ?: return item.imagePath
    val paths by source.photoPaths.collectAsStateWithLifecycle(initialValue = emptyMap())
    LaunchedEffect(source, item.id) {
        try {
            source.loadPhoto(item.id)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // Placeholder tetap tampil; foto dicoba lagi saat thumbnail tampil berikutnya.
        }
    }
    return paths[item.id] ?: item.imagePath
}