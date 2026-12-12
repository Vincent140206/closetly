package vin.pam.closetly.feature.wishlist.ui

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.core.ui.components.ClosetlyButton
import vin.pam.closetly.core.ui.components.ClosetlyButtonStyle
import vin.pam.closetly.ui.theme.ClosetlySpacing

@Composable
fun WishlistScreen(
    entries: List<WishlistCardData>,
    onOpenItem: (String) -> Unit,
    onAddItem: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    hasLoaded: Boolean = true,
    errorMessage: String? = null,
    onRefresh: (() -> Unit)? = null,
    onLoadPhoto: ((String) -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var categoryFilter by rememberSaveable { mutableStateOf<WishlistCategory?>(null) }
    var priorityFilter by rememberSaveable { mutableStateOf<WishlistPriority?>(null) }
    var purchaseFilter by rememberSaveable { mutableStateOf(PurchaseFilter.All) }
    val activeCount = listOf(categoryFilter != null, priorityFilter != null, purchaseFilter != PurchaseFilter.All).count { it }
    val searchTerm = query.trim()
    val searching = searchTerm.isNotEmpty() || activeCount > 0
    val visible = entries.filter { item ->
        item.name.contains(searchTerm, ignoreCase = true) &&
                (categoryFilter == null || item.category == categoryFilter) &&
                (priorityFilter == null || item.priorityLabel == priorityFilter?.label) &&
                when (purchaseFilter) {
                    PurchaseFilter.All -> true
                    PurchaseFilter.Unpurchased -> !item.isPurchased
                    PurchaseFilter.Purchased -> item.isPurchased
                }
    }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).apply {
        minimumFractionDigits = 0; maximumFractionDigits = 2
    } }
    val pending = entries.filterNot { it.isPurchased }
    val knownPrices = pending.mapNotNull { it.priceAmount }
    val totalLabel = when {
        pending.isEmpty() -> "Rp0"
        knownPrices.isEmpty() -> "—"
        else -> "Rp${formatter.format(knownPrices.fold(BigDecimal.ZERO) { sum, price -> sum.add(price) })}"
    }
    val resetFilters = {
        categoryFilter = null; priorityFilter = null; purchaseFilter = PurchaseFilter.All
    }

    Column(modifier.fillMaxSize()) {
        WishlistGrid(
            entries = visible,
            onOpenItem = onOpenItem,
            onLoadPhoto = onLoadPhoto,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(ClosetlySpacing.Sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Wishlist Saya", style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold))
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(24.dp))
                        Spacer(Modifier.weight(1f))
                        if (onRefresh != null) IconButton(onClick = onRefresh, enabled = !isLoading) {
                            Icon(Icons.Outlined.Refresh, "Muat ulang Wishlist")
                        }
                    }
                    Text("Simpan incaran, rencanakan pembelianmu.", style = MaterialTheme.typography.bodyMedium)
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (errorMessage != null) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        if (onRefresh != null) TextButton(onClick = onRefresh, enabled = !isLoading) { Text("Coba lagi") }
                    }
                    if (hasLoaded && entries.isNotEmpty()) {
                        if (!searching) Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(0.8f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${entries.size} barang", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("${entries.count { it.isPurchased }} sudah dibeli", fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                VerticalDivider(Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
                                Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Estimasi belum dibeli", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(totalLabel, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    if (knownPrices.isNotEmpty() && knownPrices.size < pending.size) Text(
                                        "${pending.size - knownPrices.size} harga belum diisi", fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = query, onValueChange = { query = it },
                                modifier = Modifier.weight(1f), singleLine = true, shape = MaterialTheme.shapes.medium,
                                placeholder = { Text("Cari nama barang") },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Outlined.Close, "Hapus pencarian")
                                    }
                                })
                            OutlinedIconButton(onClick = { showFilterSheet = true },
                                modifier = Modifier.size(56.dp), shape = MaterialTheme.shapes.medium) {
                                Icon(Icons.Outlined.Tune, "Buka filter Wishlist")
                            }
                        }
                        if (activeCount > 0) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categoryFilter?.let { value -> ActiveWishlistChip(value.label) { categoryFilter = null } }
                            priorityFilter?.let { value -> ActiveWishlistChip(value.label) { priorityFilter = null } }
                            if (purchaseFilter != PurchaseFilter.All) ActiveWishlistChip(purchaseFilter.label) { purchaseFilter = PurchaseFilter.All }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (searching) "${visible.size} barang ditemukan" else "Semua barang",
                                modifier = Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            if (activeCount > 0 && visible.isNotEmpty()) TextButton(onClick = resetFilters,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                                Text("Reset filter", fontSize = 12.sp)
                            } else if (!searching) Text("${visible.size} barang", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (searching && visible.isNotEmpty()) Text(
                            when {
                                searchTerm.isNotEmpty() && activeCount > 0 -> "Hasil untuk \"$searchTerm\" dengan $activeCount filter aktif."
                                searchTerm.isNotEmpty() -> "Hasil untuk \"$searchTerm\"."
                                else -> "Hasil dengan $activeCount filter aktif."
                            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            emptyContent = {
                if (hasLoaded && !isLoading) Column(
                    Modifier.fillMaxWidth().heightIn(min = 320.dp).padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    val empty = entries.isEmpty()
                    Surface(Modifier.size(if (empty) 96.dp else 72.dp), shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (empty) Icons.Outlined.ShoppingBag else Icons.Outlined.Search,
                                null, Modifier.size(if (empty) 36.dp else 28.dp))
                        }
                    }
                    Text(if (empty) "Belum ada barang incaran" else "Belum ada yang cocok",
                        fontSize = if (empty) 20.sp else 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(if (empty) "Ada pakaian, sepatu, atau aksesori yang kamu suka? Simpan dulu di sini, beli saat waktunya tepat."
                    else "Coba kata lain atau reset filter.", textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (empty) {
                        ClosetlyButton("+ Tambah barang pertama", onAddItem, Modifier.fillMaxWidth())
                        Text("Atur prioritasmu, tanpa perlu buru-buru beli.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    } else {
                        if (activeCount > 0) ClosetlyButton("Reset filter", resetFilters, Modifier.fillMaxWidth())
                        if (searchTerm.isNotEmpty()) ClosetlyButton("Hapus pencarian", { query = "" },
                            Modifier.fillMaxWidth(), style = ClosetlyButtonStyle.Secondary)
                        Text("${entries.size} barang di wishlist kamu tetap tersimpan.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center)
                    }
                }
            },
        )
        if (hasLoaded && entries.isNotEmpty() && visible.isNotEmpty()) ClosetlyButton(
            "Tambah barang", onAddItem,
            Modifier.fillMaxWidth().padding(start = ClosetlySpacing.Lg, end = ClosetlySpacing.Lg, bottom = ClosetlySpacing.Lg),
        )
    }
    if (showFilterSheet) WishlistFilterSheet(
        activeCategory = categoryFilter, activePriority = priorityFilter, activeStatus = purchaseFilter,
        onDismiss = { showFilterSheet = false },
        onApply = { category, priority, status ->
            categoryFilter = category; priorityFilter = priority; purchaseFilter = status; showFilterSheet = false
        },
    )
}

@Composable
private fun ActiveWishlistChip(label: String, onRemove: () -> Unit) {
    FilterChip(selected = true, onClick = onRemove, label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
        trailingIcon = { Icon(Icons.Outlined.Close, "Hapus filter $label", Modifier.size(14.dp)) },
        shape = CircleShape, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            selectedLabelColor = MaterialTheme.colorScheme.onSurface))
}
