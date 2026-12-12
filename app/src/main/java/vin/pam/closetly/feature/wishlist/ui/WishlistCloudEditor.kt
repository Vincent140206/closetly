package vin.pam.closetly.feature.wishlist.ui

import java.math.BigDecimal
import java.util.UUID
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import vin.pam.closetly.core.ui.components.ClosetlyButton
import vin.pam.closetly.core.ui.components.ClosetlyButtonStyle
import vin.pam.closetly.feature.wishlist.WishlistViewModel
import vin.pam.closetly.feature.wishlist.model.WishlistDraft
import vin.pam.closetly.feature.wishlist.model.WishlistItem
import vin.pam.closetly.ui.theme.ClosetlySpacing

@Composable
internal fun WishlistCloudEditor(
    viewModel: WishlistViewModel,
    item: WishlistItem?,
    localImage: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val requestId = rememberSaveable(item?.id) { UUID.randomUUID().toString() }
    var name by rememberSaveable(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    var category by rememberSaveable(item?.id) { mutableStateOf(item?.category.orEmpty()) }
    var priceInput by rememberSaveable(item?.id) { mutableStateOf(item?.estimatedPrice?.stripTrailingZeros()?.toPlainString().orEmpty()) }
    var store by rememberSaveable(item?.id) { mutableStateOf(item?.store.orEmpty()) }
    var productUrl by rememberSaveable(item?.id) { mutableStateOf(item?.productUrl.orEmpty()) }
    var priority by rememberSaveable(item?.id) { mutableStateOf(item?.priority ?: "medium") }
    var photo by rememberSaveable(item?.id) { mutableStateOf<String?>(null) }
    var photoChanged by rememberSaveable(item?.id) { mutableStateOf(false) }
    var menu by rememberSaveable(item?.id) { mutableStateOf(false) }
    val enabled = !state.isSaving
    val close = { if (!state.isSaving) { viewModel.clearSaveResult(); onClose() } }

    BackHandler { close() }
    LaunchedEffect(state.savedItemId) {
        if (state.savedItemId != null && state.savedItemId == (item?.id ?: requestId)) {
            viewModel.clearSaveResult(); onClose()
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { photo = uri.toString(); photoChanged = true }
    }
    val choosePhoto = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val trimmed = priceInput.trim()
    val price = trimmed.replace(',', '.').toBigDecimalOrNull()
    val priceInvalid = trimmed.isNotEmpty() && (
            !Regex("[0-9]+([.,][0-9]{1,2})?").matches(trimmed) || price == null ||
                    price < BigDecimal.ZERO || price > BigDecimal("9999999999.99")
            )
    val nameInvalid = name.isNotBlank() && name.trim().codePointCount(0, name.trim().length) > 120
    val canSave = enabled && name.isNotBlank() && !nameInvalid && category.isNotBlank() && !priceInvalid
    val displayPhoto = if (photoChanged) photo else localImage
    val hasPhoto = if (photoChanged) photo != null else item?.imagePath != null || localImage != null

    Column(modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(ClosetlySpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(ClosetlySpacing.Md)) {
        Text(if (item == null) "Closet › Wishlist" else "Wishlist / Edit barang",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedIconButton(onClick = close, enabled = enabled, shape = CircleShape) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali")
            }
            Text(if (item == null) "Tambah barang" else "Edit barang", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Text(if (item == null) "Catat incaran baru untuk Wishlist-mu." else "Perbarui detail dan prioritas incaranmu di Wishlist.",
            style = MaterialTheme.typography.bodyMedium)
        Text("* Wajib diisi. Informasi lain bisa ditambahkan nanti.", style = MaterialTheme.typography.bodySmall)
        EditorLabel("Foto barang · Opsional")
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasPhoto) {
                    if (displayPhoto != null) AsyncImage(model = displayPhoto, contentDescription = "Foto barang",
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                    else Text("Foto sudah tersimpan", style = MaterialTheme.typography.bodySmall)
                    ClosetlyButton("Ganti foto", choosePhoto, Modifier.fillMaxWidth(),
                        style = ClosetlyButtonStyle.Secondary, enabled = enabled)
                    TextButton(onClick = { photo = null; photoChanged = true }, enabled = enabled,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text("Hapus foto") }
                } else {
                    Icon(Icons.Outlined.AddPhotoAlternate, null)
                    Text("Simpan foto sebagai referensi barangmu.", style = MaterialTheme.typography.bodySmall)
                    ClosetlyButton("Pilih dari galeri", choosePhoto, Modifier.fillMaxWidth(),
                        style = ClosetlyButtonStyle.Secondary, enabled = enabled)
                }
            }
        }
        EditorField("Nama barang *", name, { name = it }, enabled, "Contoh: Jaket denim biru",
            invalid = nameInvalid, help = if (nameInvalid) "Nama maksimal 120 karakter." else null)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorLabel("Kategori *")
            Box {
                OutlinedButton(onClick = { menu = true }, enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text(if (category.isBlank()) "Pilih kategori" else wishlistCategoryLabel(category), Modifier.weight(1f))
                    Icon(Icons.Outlined.KeyboardArrowDown, null)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val options = listOf("pakaian", "sepatu", "aksesori")
                    val choices = if (category.isNotBlank() && category !in options) options + category else options
                    choices.forEach { value -> DropdownMenuItem(
                        text = { Text(wishlistCategoryLabel(value)) }, enabled = enabled,
                        onClick = { category = value; menu = false }) }
                }
            }
        }
        EditorField("Perkiraan harga · Opsional", priceInput, { priceInput = it }, enabled, "Contoh: 499000",
            keyboardType = KeyboardType.Decimal, prefix = "Rp ", invalid = priceInvalid,
            help = if (priceInvalid) "Harga 0–9.999.999.999,99. Maksimal dua desimal; tanpa pemisah ribuan." else null)
        EditorField("Nama toko · Opsional", store, { store = it }, enabled, "Contoh: Erigo")
        EditorField("Tautan produk · Opsional", productUrl, { productUrl = it }, enabled, "https://", keyboardType = KeyboardType.Uri)
        EditorLabel("Prioritas pembelian *")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("high", "medium", "low").forEach { value ->
                FilterChip(selected = priority == value, onClick = { priority = value }, enabled = enabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (priority == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant),
                    label = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(wishlistPriorityLabel(value)) } })
            }
        }
        state.saveErrorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        ClosetlyButton(
            text = if (state.isSaving) "Menyimpan..." else if (item == null) "Simpan ke Wishlist" else "Simpan perubahan",
            enabled = canSave, modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (canSave) {
                    val draft = WishlistDraft(name.trim(), category, price, store, productUrl, priority,
                        localImagePath = if (photoChanged) photo else null, replacePhoto = photoChanged)
                    if (item == null) viewModel.createItem(requestId, draft) else viewModel.updateItem(item.id, draft)
                }
            },
        )
        TextButton(onClick = close, enabled = enabled, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
            Text(if (item == null) "Batal, kembali ke Wishlist" else "Batal, kembali ke detail")
        }
    }
}

@Composable
private fun EditorLabel(text: String) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }

@Composable
private fun EditorField(
    label: String, value: String, onChange: (String) -> Unit, enabled: Boolean, placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text, prefix: String? = null, invalid: Boolean = false, help: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EditorLabel(label)
        OutlinedTextField(value = value, onValueChange = onChange, enabled = enabled,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), singleLine = true,
            placeholder = { Text(placeholder) }, keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            prefix = if (prefix == null) null else { { Text(prefix) } }, isError = invalid,
            supportingText = if (help == null) null else { { Text(help) } })
    }
}
