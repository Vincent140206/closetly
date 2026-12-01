@file:OptIn(ExperimentalFoundationApi::class)

package vin.pam.closetly.feature.inspiration.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.feature.inspiration.model.FeedSort
import vin.pam.closetly.feature.inspiration.model.InspirationPost
import vin.pam.closetly.feature.inspiration.model.OutfitStyle
import vin.pam.closetly.feature.inspiration.model.PlaceholderArt
import vin.pam.closetly.feature.inspiration.ui.components.EmptyState
import vin.pam.closetly.feature.inspiration.ui.components.FeedSortDropdown
import vin.pam.closetly.feature.inspiration.ui.components.InspirationIcons
import vin.pam.closetly.feature.inspiration.ui.components.TagChip
import vin.pam.closetly.feature.inspiration.ui.components.postItems

/**
 * Root screen of `InspirationRoute` (Community in the navigation contract): the public feed
 * as a masonry grid, with the "Inspirasiku" entry point to the personal bookmark board.
 */
@Composable
fun CommunityScreen(
    posts: List<InspirationPost>,
    savedIds: Set<String>,
    query: String,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onPostClick: (String) -> Unit,
    onBookmarkClick: (String) -> Unit,
    onLikeClick: (String) -> Unit,
    onMyInspirationClick: () -> Unit,
    onCreatePost: () -> Unit, // NEW: plus button -> upload form
    modifier: Modifier = Modifier,
    selectedTag: String?, // NEW: null = "Semua"
    tags: List<String>, // NEW: chips from the data
    onTagSelected: (String?) -> Unit, // NEW: null = "Semua"
    feedSort: FeedSort, // NEW
    onFeedSortSelected: (FeedSort) -> Unit, // NEW
) {
    Box(modifier.fillMaxSize().background(InspirationPalette.OffWhite)) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
        ) {
            item(key = "header", span = StaggeredGridItemSpan.FullLine) {
                Column(Modifier.padding(top = 30.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Papan Inspirasi", color = InspirationPalette.Heading, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text("Cari style inspirasimu", color = InspirationPalette.Muted, fontSize = 13.sp)
                        }
                        MyInspirationButton(onMyInspirationClick)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row( // NEW: search field + sort button on one line
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = query, onValueChange = onQueryChange,
                            placeholder = { Text("Cari dalam inspirasi...", color = InspirationPalette.Muted, fontSize = 14.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = InspirationPalette.Muted) },
                            singleLine = true, shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f), // CHANGED: was Modifier.fillMaxWidth()
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = InspirationPalette.Pressed, unfocusedBorderColor = InspirationPalette.Border,
                                focusedContainerColor = InspirationPalette.CardWhite, unfocusedContainerColor = InspirationPalette.CardWhite,
                                cursorColor = InspirationPalette.Pressed,
                            ),
                        )
                        FeedSortDropdown(feedSort, onFeedSortSelected) // NEW
                    }
                    Row( // NEW: replaces the Spacer, category chips with "Semua" first
                        Modifier.padding(vertical = 12.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TagChip("Semua", selectedTag == null) { onTagSelected(null) } // NEW
                        tags.forEach { tag -> // NEW
                            TagChip(tag, tag.equals(selectedTag, ignoreCase = true)) { onTagSelected(tag) }
                        }
                    }
                }
            }
            when {
                isLoading -> item(key = "loading", span = StaggeredGridItemSpan.FullLine) {
                    Text("Memuat inspirasi...", Modifier.padding(32.dp), color = InspirationPalette.Muted, fontSize = 13.sp)
                }
                posts.isEmpty() -> item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                    EmptyState("Tidak ada hasil", "Coba kata kunci atau kategori lain")
                }
                else -> postItems(posts, savedIds, onPostClick, onBookmarkClick, onLikeClick)
            }
        }
        FloatingActionButton(
            onClick = onCreatePost,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom =116.dp),
            containerColor = InspirationPalette.Golden, contentColor = InspirationPalette.Heading,
        ) { Icon(Icons.Default.Add, "Unggah Post") }
    }
}

@Composable
private fun MyInspirationButton(onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(InspirationPalette.Golden).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(InspirationIcons.BookmarkFilled, null, Modifier.size(13.dp), InspirationPalette.Heading)
        Text("Inspirasiku", color = InspirationPalette.Heading, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}