package vin.pam.closetly.feature.wishlist.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import vin.pam.closetly.core.ui.components.ClosetlyButton
import vin.pam.closetly.core.ui.components.ClosetlyButtonStyle
import vin.pam.closetly.core.ui.components.ClosetlyCard
import vin.pam.closetly.feature.wishlist.model.WishlistItem
import vin.pam.closetly.ui.theme.ClosetlySpacing

@Composable
internal fun WishlistCloudDetail(
    item: WishlistItem,
    imageModel: String?,
    photoError: String?,
    isSaving: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTogglePurchased: () -> Unit,
    onDelete: () -> Unit,
    onRetryPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var deleteDialog by rememberSaveable(item.id) { mutableStateOf(false) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(ClosetlySpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(ClosetlySpacing.Md)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedIconButton(onClick = onBack, enabled = !isSaving, shape = CircleShape) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali ke Wishlist")
            }
            Text("Detail barang", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            if (imageModel != null) AsyncImage(imageModel, "Foto ${item.name}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(photoError ?: if (item.imagePath == null) "Belum ada foto" else "Memuat foto...",
                style = MaterialTheme.typography.bodySmall)
        }
        if (photoError != null) TextButton(onClick = onRetryPhoto, enabled = !isSaving) { Text("Coba muat foto lagi") }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(wishlistCategoryLabel(item.category), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(8.dp), color = if (item.isPurchased) Color(0xFFF1F6F0)
            else MaterialTheme.colorScheme.surfaceVariant) {
                Text(if (item.isPurchased) "✓ Sudah Dibeli" else "Belum Dibeli",
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.name, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
            Text(formatWishlistPrice(item.estimatedPrice), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        ClosetlyCard(Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Nama toko", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.store?.takeIf { it.isNotBlank() } ?: "Belum diisi", fontWeight = FontWeight.SemiBold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Prioritas pembelian", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(wishlistPriorityLabel(item.priority), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (isSaving) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        val productUrl = item.productUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (productUrl != null) ClosetlyButton("Kunjungi Produk", {
            val normalized = if (productUrl.startsWith("https://", true) || productUrl.startsWith("http://", true)) productUrl else "https://$productUrl"
            val uri = Uri.parse(normalized)
            if ((uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) && !uri.host.isNullOrBlank()
                && normalized.none { it.isWhitespace() }) {
                try { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                catch (_: ActivityNotFoundException) { Toast.makeText(context, "Tidak ada aplikasi untuk membuka tautan.", Toast.LENGTH_SHORT).show() }
            } else Toast.makeText(context, "Tautan belum valid. Periksa melalui Edit barang.", Toast.LENGTH_SHORT).show()
        }, Modifier.fillMaxWidth(), style = ClosetlyButtonStyle.Secondary, enabled = !isSaving)
        ClosetlyButton(if (item.isPurchased) "Tandai belum dibeli" else "Tandai sudah dibeli",
            onTogglePurchased, Modifier.fillMaxWidth(), enabled = !isSaving)
        ClosetlyButton("Edit barang", onEdit, Modifier.fillMaxWidth(), style = ClosetlyButtonStyle.Secondary, enabled = !isSaving)
        TextButton(onClick = { deleteDialog = true }, enabled = !isSaving, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Hapus barang") }
    }
    if (deleteDialog) AlertDialog(
        onDismissRequest = { if (!isSaving) deleteDialog = false },
        containerColor = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp),
        title = { Text("Hapus barang ini?", fontWeight = FontWeight.Bold) },
        text = { Text("\"${item.name}\" akan dihapus dari Wishlist. Tindakan ini tidak dapat dibatalkan.") },
        confirmButton = {
            Button(onClick = { deleteDialog = false; onDelete() }, enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError)) { Text("Hapus barang") }
        },
        dismissButton = { OutlinedButton(onClick = { deleteDialog = false }, enabled = !isSaving) { Text("Batal") } },
    )
}
