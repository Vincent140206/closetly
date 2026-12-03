package vin.pam.closetly.feature.inspiration.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import vin.pam.closetly.feature.inspiration.ui.components.InspirationIcons
import vin.pam.closetly.feature.inspiration.ui.components.InspirationTopBar
import vin.pam.closetly.feature.inspiration.ui.components.PrimaryButton
import vin.pam.closetly.feature.inspiration.ui.components.TagInput
import vin.pam.closetly.feature.inspiration.ui.components.inspirationFieldColors

/** Upload form (new post) and edit form (existing post). Stateless: everything comes from [state]. */
@Composable
fun PostFormScreen(
    state: PostFormUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCaptionChange: (String) -> Unit,
    onTagQueryChange: (String) -> Unit,
    onTagAdd: (String) -> Unit,
    onTagRemove: (String) -> Unit,
    onPickGallery: () -> Unit,
    onPickCamera: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().background(InspirationPalette.OffWhite).imePadding()) {
        InspirationTopBar(if (state.isEditing) "Ubah Post" else "Unggah Post", onBack)
        if (state.isLoadingPost) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Memuat post...", color = InspirationPalette.Muted, fontSize = 13.sp)
            }
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("* Wajib diisi. Foto otomatis dikecilkan sebelum diunggah.", color = InspirationPalette.Muted, fontSize = 11.sp)

            SectionLabel("Foto post *")
            PhotoCard(state, onPickGallery)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PickPill("Galeri", InspirationIcons.Gallery, onPickGallery)
                PickPill("Kamera", InspirationIcons.Camera, onPickCamera)
            }

            OutlinedTextField(
                value = state.title, onValueChange = onTitleChange,
                label = { Text("Judul *") },
                supportingText = { Text("${state.title.length}/$MAX_TITLE") },
                isError = state.showErrors && state.title.isBlank(),
                singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                colors = inspirationFieldColors(),
            )
            OutlinedTextField(
                value = state.caption, onValueChange = onCaptionChange,
                label = { Text("Caption") },
                supportingText = { Text("${state.caption.length}/$MAX_CAPTION") },
                minLines = 3, maxLines = 6, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                colors = inspirationFieldColors(),
            )

            SectionLabel("Tag (maks. $MAX_POST_TAGS)")
            TagInput(
                tags = state.tags, query = state.tagQuery,
                suggestions = state.suggestions, createCandidate = state.createCandidate,
                maxTags = MAX_POST_TAGS,
                onQueryChange = onTagQueryChange, onAdd = onTagAdd, onRemove = onTagRemove,
            )
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.fillMaxWidth().padding(16.dp)) {
            PrimaryButton(
                text = when {
                    state.isSubmitting -> if (state.isEditing) "Menyimpan..." else "Mengunggah..."
                    state.isEditing -> "Simpan Perubahan"
                    else -> "Unggah"
                },
                onClick = onSubmit, modifier = Modifier.fillMaxWidth(), enabled = !state.isSubmitting,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = InspirationPalette.Heading, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun PhotoCard(state: PostFormUiState, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val missing = state.showErrors && !state.hasImage
    // Decode the picked JPEG directly so the preview does not depend on the image loader.
    val picked: ImageBitmap? = remember(state.newImage) {
        state.newImage?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.fillMaxWidth().height(220.dp).clip(shape).background(InspirationPalette.CardWhite)
                .border(1.dp, if (missing) InspirationPalette.Danger else InspirationPalette.Border, shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            when {
                picked != null -> Image(picked, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                state.existingImageUrl != null ->
                    AsyncImage(state.existingImageUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(InspirationIcons.Camera, null, Modifier.size(28.dp), InspirationPalette.Heading)
                    Text("Tambahkan foto outfitmu", color = InspirationPalette.Heading, fontSize = 13.sp)
                }
            }
        }
        if (missing) Text("Foto wajib diisi", color = InspirationPalette.Danger, fontSize = 11.sp)
    }
}

@Composable
private fun PickPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(InspirationPalette.CardWhite)
            .border(1.dp, InspirationPalette.Border, CircleShape).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, Modifier.size(18.dp), InspirationPalette.Heading)
        Text(label, color = InspirationPalette.Heading, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
