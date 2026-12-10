@file:OptIn(ExperimentalLayoutApi::class)

package vin.pam.closetly.feature.inspiration.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.feature.inspiration.ui.InspirationPalette

@Composable
internal fun inspirationFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = InspirationPalette.Pressed, unfocusedBorderColor = InspirationPalette.Border,
    focusedContainerColor = InspirationPalette.CardWhite, unfocusedContainerColor = InspirationPalette.CardWhite,
    cursorColor = InspirationPalette.Pressed,
)

/**
 * Tag picker that works like a search box: typing filters the tags already used in the Community,
 * and tapping one adds it, so the same tag is never created twice. Text that matches nothing can be
 * created as a new tag. Selected tags show as removable chips.
 */
@Composable
fun TagInput(
    tags: List<String>,
    query: String,
    suggestions: List<String>,
    createCandidate: String?,
    maxTags: Int,
    onQueryChange: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val full = tags.size >= maxTags
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (tags.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    Row(
                        Modifier.clip(CircleShape).background(InspirationPalette.Golden)
                            .clickable { onRemove(tag) }.padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(tag, color = InspirationPalette.Heading, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Close, "Hapus tag $tag", Modifier.size(14.dp), InspirationPalette.Heading)
                    }
                }
            }
        }
        OutlinedTextField(
            value = query, onValueChange = onQueryChange, enabled = !full,
            placeholder = {
                Text(if (full) "Maksimal $maxTags tag" else "Cari atau buat tag", color = InspirationPalette.Muted)
            },
            supportingText = { Text("${tags.size}/$maxTags tag", color = InspirationPalette.Muted, fontSize = 11.sp) },
            singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                // Prefer the exact existing tag, otherwise create the typed one.
                val typed = query.trim().removePrefix("#").trim()
                val pick = suggestions.firstOrNull { it.equals(typed, ignoreCase = true) } ?: createCandidate
                if (pick != null) onAdd(pick)
            }),
            colors = inspirationFieldColors(),
        )
        if (!full && (suggestions.isNotEmpty() || createCandidate != null)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { tag -> TagChip(tag, selected = false) { onAdd(tag) } }
                createCandidate?.let { TagChip("+ Buat “$it”", selected = false) { onAdd(it) } }
            }
        }
    }
}
