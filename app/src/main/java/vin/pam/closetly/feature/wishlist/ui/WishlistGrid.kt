package vin.pam.closetly.feature.wishlist.ui

import java.math.BigDecimal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import vin.pam.closetly.feature.wishlist.ui.components.WishlistItemCard
import vin.pam.closetly.ui.theme.ClosetlySpacing

data class WishlistCardData(
    val id: String,
    val name: String,
    val isPurchased: Boolean = false,
    val priceLabel: String? = null,
    val store: String? = null,
    val priorityLabel: String? = null,
    val imageModel: String? = null,
    val category: WishlistCategory? = null,
    val estimatedPrice: Long? = null,
    val productUrl: String? = null,
    val estimatedPriceDecimal: BigDecimal? = null,
    val remoteImagePath: String? = null,
    val photoError: String? = null,
) {
    val priceAmount: BigDecimal?
        get() = estimatedPriceDecimal ?: estimatedPrice?.let { BigDecimal.valueOf(it) }
}

@Composable
fun WishlistGrid(
    entries: List<WishlistCardData>,
    onOpenItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    onMarkPurchased: ((String) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    emptyContent: (@Composable () -> Unit)? = null,
    onLoadPhoto: ((String) -> Unit)? = null,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(ClosetlySpacing.Lg),
        horizontalArrangement = Arrangement.spacedBy(ClosetlySpacing.Md),
        verticalArrangement = Arrangement.spacedBy(ClosetlySpacing.Md),
    ) {
        if (header != null) item(key = "header", span = { GridItemSpan(maxLineSpan) }) { header() }
        if (entries.isEmpty() && emptyContent != null) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { emptyContent() }
        }
        items(entries, key = { it.id }) { entry ->
            LaunchedEffect(entry.id, entry.remoteImagePath, entry.imageModel, entry.photoError) {
                if (entry.remoteImagePath != null) onLoadPhoto?.invoke(entry.id)
            }
            WishlistItemCard(
                name = entry.name,
                isPurchased = entry.isPurchased,
                onOpenDetail = { onOpenItem(entry.id) },
                modifier = Modifier.fillMaxWidth(),
                imageModel = entry.imageModel,
                priceLabel = entry.priceLabel,
                store = entry.store,
                priorityLabel = entry.priorityLabel,
                photoMessage = entry.photoError ?: if (entry.remoteImagePath != null && entry.imageModel == null) "Memuat foto..." else null,
                onMarkPurchased = onMarkPurchased?.let { action -> { action(entry.id) } },
            )
        }
    }
}
