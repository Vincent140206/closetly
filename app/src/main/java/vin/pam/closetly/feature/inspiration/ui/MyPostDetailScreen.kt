package vin.pam.closetly.feature.inspiration.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import vin.pam.closetly.feature.inspiration.model.MyPost
import vin.pam.closetly.feature.inspiration.ui.components.EmptyState
import vin.pam.closetly.feature.inspiration.ui.components.InspirationTopBar

/** Detail of one of the user's own posts: photo with tag chips on top, info, then Edit and Delete side by side. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyPostDetailScreen(
    post: MyPost?,
    isLoading: Boolean,
    onBack: () -> Unit,
    onEditClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(InspirationPalette.OffWhite)) {
        InspirationTopBar("Postinganku", onBack)
        when {
            post == null && isLoading ->
                Box(Modifier.fillMaxSize().padding(32.dp)) { Text("Memuat post...", color = InspirationPalette.Muted, fontSize = 13.sp) }
            post == null ->
                EmptyState("Post tidak ditemukan", "Post ini mungkin sudah dihapus.", actionLabel = "Kembali", onAction = onBack)
            else -> Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(22.dp))
                        .background(InspirationPalette.Vanilla),
                ) {
                    if (post.imageUrl != null) {
                        AsyncImage(post.imageUrl, post.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    if (post.tags.isNotEmpty()) {
                        FlowRow(
                            Modifier.align(Alignment.TopStart).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            post.tags.forEach { tag ->
                                Text(
                                    tag,
                                    Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.85f))
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    color = InspirationPalette.Heading, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Text(
                    post.title, Modifier.padding(top = 4.dp),
                    color = InspirationPalette.Heading, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.FavoriteBorder, null, Modifier.size(22.dp), InspirationPalette.Muted)
                    Text(
                        "${post.likeCount} suka  ·  ${formatDate(post.createdAt)}",
                        color = InspirationPalette.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                if (post.caption.isNotBlank()) {
                    Text(post.caption, color = InspirationPalette.Body, fontSize = 14.sp, lineHeight = 21.sp)
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionButton(
                        "Ubah Post", Icons.Default.Edit,
                        background = InspirationPalette.Golden, content = InspirationPalette.Heading,
                        modifier = Modifier.weight(1f),
                    ) { onEditClick(post.id) }
                    ActionButton(
                        "Hapus Post", Icons.Default.Delete,
                        background = InspirationPalette.Danger, content = Color.White,
                        modifier = Modifier.weight(1f),
                    ) { onDeleteClick(post.id) }
                }
                Box(Modifier.padding(bottom = 24.dp))
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: ImageVector,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(background).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), content)
        Text(
            label, Modifier.padding(start = 8.dp),
            color = content, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        )
    }
}

private fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(millis))