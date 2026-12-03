package vin.pam.closetly.feature.inspiration.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.feature.inspiration.model.FeedSort
import vin.pam.closetly.feature.inspiration.ui.InspirationPalette

/** Square sliders button next to the search field. Tapping it opens the feed order menu. */
@Composable
fun FeedSortDropdown(feedSort: FeedSort, onSelect: (FeedSort) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Box( // CHANGED: icon button instead of the text label
            Modifier
                .size(56.dp) // same height as the search field
                .clip(RoundedCornerShape(14.dp))
                .background(InspirationPalette.CardWhite)
                .border(1.dp, InspirationPalette.Border, RoundedCornerShape(14.dp))
                .clickable { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(InspirationIcons.Tune, "Urutkan feed", Modifier.size(22.dp), InspirationPalette.Heading) // NEW
        }
        DropdownMenu(expanded, { expanded = false }, containerColor = InspirationPalette.CardWhite) {
            FeedSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option.label, fontSize = 13.sp, color = InspirationPalette.Heading,
                            fontWeight = if (option == feedSort) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = { expanded = false; onSelect(option) },
                )
            }
        }
    }
}