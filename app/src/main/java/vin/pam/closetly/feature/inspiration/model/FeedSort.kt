package vin.pam.closetly.feature.inspiration.model

/** How the Community feed is ordered. Separate from SortOrder, which sorts saved posts. */
enum class FeedSort(val label: String) {
    ForYou("Untuk Kamu"),
    Newest("Terbaru"),
    Popular("Terpopuler"),
    Random("Acak"),
}