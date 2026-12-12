package vin.pam.closetly.feature.wishlist.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import vin.pam.closetly.core.ui.components.ClosetlyButton
import vin.pam.closetly.core.ui.components.ClosetlyCard
import vin.pam.closetly.ui.theme.ClosetlySpacing

@Composable
fun WishlistItemCard(
    name: String,
    isPurchased: Boolean,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    imageModel: String? = null,
    priceLabel: String? = null,
    store: String? = null,
    priorityLabel: String? = null,
    onMarkPurchased: (() -> Unit)? = null,
    photoMessage: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    var failed by remember(imageModel) { mutableStateOf(false) }
    ClosetlyCard(modifier = modifier, onClick = onOpenDetail) {
        Column(verticalArrangement = Arrangement.spacedBy(ClosetlySpacing.Sm)) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (imageModel.isNullOrBlank() || failed) {
                    Text(
                        text = if (failed) "Foto belum dapat dimuat" else photoMessage ?: "Belum ada foto",
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    AsyncImage(model = imageModel, contentDescription = "Foto $name",
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                        onError = { failed = true })
                }
            }
            Text(name, style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
                minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(priceLabel ?: "Harga belum diisi", style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold))
            if (!store.isNullOrBlank()) Text(store, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!priorityLabel.isNullOrBlank()) Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Flag, null, Modifier.size(16.dp))
                Text("Prioritas ${priorityLabel.lowercase()}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(shape = RoundedCornerShape(8.dp),
                color = if (isPurchased) Color(0xFFF1F6F0) else colors.surfaceVariant,
                contentColor = colors.onSurface) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isPurchased) Icon(Icons.Outlined.Check, null, Modifier.size(14.dp))
                    Text(if (isPurchased) "Sudah Dibeli" else "Belum Dibeli",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp,
                            lineHeight = 16.sp, fontWeight = FontWeight.SemiBold))
                }
            }
            if (!isPurchased && onMarkPurchased != null) ClosetlyButton(
                text = "Tandai sudah dibeli", onClick = onMarkPurchased, modifier = Modifier.fillMaxWidth())
        }
    }
}
