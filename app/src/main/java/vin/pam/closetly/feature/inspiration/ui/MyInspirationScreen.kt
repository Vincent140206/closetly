@file:OptIn(ExperimentalFoundationApi::class)

package vin.pam.closetly.feature.inspiration.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.feature.inspiration.model.CollectionSummary
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.SortOrder
import vin.pam.closetly.feature.inspiration.ui.components.AddCollectionCard
import vin.pam.closetly.feature.inspiration.ui.components.CollectionCard
import vin.pam.closetly.feature.inspiration.ui.components.EmptyState
import vin.pam.closetly.feature.inspiration.ui.components.InspirationTopBar
import vin.pam.closetly.feature.inspiration.ui.components.PostsTabRow
import vin.pam.closetly.feature.inspiration.ui.components.myPostItems
import vin.pam.closetly.feature.inspiration.ui.components.SortDropdown
import vin.pam.closetly.feature.inspiration.ui.components.postItems

/**
 * Inspirasiku with a Tersimpan | Postinganku switch. Tersimpan: Koleksi row + saved masonry grid + sort.
 * Postinganku: the user's own community posts, with a plus button to upload a new one.
 */
@Composable
fun MyInspirationScreen(
    collections: List<CollectionSummary>,
    savedPosts: List<InspirationPost>,
    savedIds: Set<String>,
    sortOrder: SortOrder,
    onBack: () -> Unit,
    onManageClick: () -> Unit,
    onSortSelected: (SortOrder) -> Unit,
    onCollectionClick: (String) -> Unit,
    onAddCollectionClick: () -> Unit,
    onPostClick: (String) -> Unit,
    onBookmarkClick: (String) -> Unit,
    onLikeClick: (String) -> Unit,
    myPosts: MyPostsUiState,
    onMyPostClick: (String) -> Unit,
    onCreatePost: () -> Unit,
    onRetryMyPosts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) } // 0 = Tersimpan, 1 = Postinganku
    // One scroll state per tab, so switching back keeps your place.
    val savedState = rememberLazyStaggeredGridState()
    val postsState = rememberLazyStaggeredGridState()

    Column(modifier.fillMaxSize().background(InspirationPalette.OffWhite)) {
        InspirationTopBar("Inspirasiku", onBack, onManageClick = onManageClick)
        PostsTabRow(
            selected = tab, onSelect = { tab = it },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    // Slide toward the tab you picked: right tab enters from the right, left tab from the left.
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(300)) { dir * it / 5 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(300)) { -dir * it / 5 } + fadeOut(tween(160)))
                },
                label = "inspirasiku-tab-content",
            ) { current ->
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    state = if (current == 0) savedState else postsState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalItemSpacing = 10.dp,
                ) {
                    if (current == 1) {
                        myPostItems(
                            posts = myPosts.posts, isLoading = myPosts.isLoading, error = myPosts.error,
                            onPostClick = onMyPostClick, onCreatePost = onCreatePost, onRetry = onRetryMyPosts,
                        )
                    } else {
                        item(key = "collections-title", span = StaggeredGridItemSpan.FullLine) {
                            Text("Koleksi", color = InspirationPalette.Heading, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        item(key = "collections-row", span = StaggeredGridItemSpan.FullLine) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                item(key = "add") { AddCollectionCard(onAddCollectionClick) }
                                items(collections, key = { it.collection.id }) { summary ->
                                    CollectionCard(summary) { onCollectionClick(summary.collection.id) }
                                }
                            }
                        }
                        item(key = "saved-header", span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text("Tersimpan", color = InspirationPalette.Heading, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text("${savedPosts.size} saved styles", color = InspirationPalette.Muted, fontSize = 12.sp)
                                }
                                SortDropdown(sortOrder, onSortSelected)
                            }
                        }
                        if (savedPosts.isEmpty()) {
                            item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                                EmptyState(
                                    "Belum Ada Inspirasi?",
                                    "Simpan outfit favoritmu dari komunitas untuk melihatnya di sini.",
                                    actionLabel = "Mulai Jelajahi", onAction = onBack,
                                )
                            }
                        } else {
                            postItems(savedPosts, savedIds, onPostClick, onBookmarkClick, onLikeClick)
                        }
                    }
                }
            }
            // The plus button pops in and out instead of appearing abruptly.
            Column(
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                AnimatedVisibility(
                    visible = tab == 1,
                    enter = scaleIn(tween(220)) + fadeIn(tween(220)),
                    exit = scaleOut(tween(160)) + fadeOut(tween(160)),
                ) {
                    FloatingActionButton(
                        onClick = onCreatePost,
                        modifier = Modifier.padding(16.dp),
                        containerColor = InspirationPalette.Golden,
                        contentColor = InspirationPalette.Heading,
                    ) {
                        Icon(Icons.Default.Add, "Unggah Post")
                    }
                }
            }
        }
    }
}