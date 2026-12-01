@file:OptIn(ExperimentalFoundationApi::class)

package vin.pam.closetly.feature.inspiration.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import vin.pam.closetly.feature.inspiration.model.MyPost
import vin.pam.closetly.feature.inspiration.ui.InspirationPalette

/** Content of the "Postinganku" tab: loading, error, empty state, or the user's own posts. */
fun LazyStaggeredGridScope.myPostItems(
    posts: List<MyPost>,
    isLoading: Boolean,
    error: String?,
    onPostClick: (String) -> Unit,
    onCreatePost: () -> Unit,
    onRetry: () -> Unit,
) {
    when {
        isLoading -> item(key = "my-loading", span = StaggeredGridItemSpan.FullLine) {
            Text("Memuat postinganmu...", Modifier.padding(32.dp), color = InspirationPalette.Muted, fontSize = 13.sp)
        }
        error != null -> item(key = "my-error", span = StaggeredGridItemSpan.FullLine) {
            EmptyState("Gagal memuat", error, actionLabel = "Coba lagi", onAction = onRetry)
        }
        posts.isEmpty() -> item(key = "my-empty", span = StaggeredGridItemSpan.FullLine) {
            EmptyState(
                "Belum ada postingan", "Bagikan outfit favoritmu ke komunitas.",
                actionLabel = "Unggah Post", onAction = onCreatePost,
            )
        }
        else -> items(posts, key = { "my-${it.id}" }) { post -> MyPostTile(post) { onPostClick(post.id) } }
    }
}

@Composable
private fun MyPostTile(post: MyPost, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(16.dp))
            .background(InspirationPalette.Vanilla).clickable(onClick = onClick),
    ) {
        if (post.imageUrl != null) {
            AsyncImage(post.imageUrl, post.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = 28.dp),
        ) {
            Text(
                post.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("♥ ${post.likeCount}", color = Color.White, fontSize = 11.sp)
        }
    }
}
