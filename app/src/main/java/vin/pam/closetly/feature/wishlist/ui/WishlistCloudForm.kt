package vin.pam.closetly.feature.wishlist.ui

import androidx.compose.runtime.Composable
import vin.pam.closetly.feature.wishlist.WishlistViewModel

@Composable
fun WishlistCloudForm(
    viewModel: WishlistViewModel,
    onClose: () -> Unit,
) {
    WishlistCloudEditor(viewModel = viewModel, item = null, localImage = null, onClose = onClose)
}
