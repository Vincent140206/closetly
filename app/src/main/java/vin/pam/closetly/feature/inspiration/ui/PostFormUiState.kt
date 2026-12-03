package vin.pam.closetly.feature.inspiration.ui

const val MAX_POST_TAGS = 3
const val MAX_TITLE = 120
const val MAX_CAPTION = 2000
const val MAX_TAG_LENGTH = 20

/** Trim, drop a leading "#", lowercase, cap the length. "  #OOTD " -> "ootd". */
fun normalizeTag(raw: String): String = raw.trim().removePrefix("#").trim().lowercase().take(MAX_TAG_LENGTH)

data class PostFormUiState(
    val isEditing: Boolean = false,
    val isLoadingPost: Boolean = false,
    val title: String = "",
    val caption: String = "",
    val tags: List<String> = emptyList(),
    val tagQuery: String = "",
    /** Tags already used in the Community; powers the search suggestions. */
    val knownTags: List<String> = emptyList(),
    /** Freshly picked photo, already compressed to JPEG. */
    val newImage: ByteArray? = null,
    /** Current photo when editing. */
    val existingImageUrl: String? = null,
    val isSubmitting: Boolean = false,
    val showErrors: Boolean = false,
    val message: String? = null,
    val done: Boolean = false,
) {
    val hasImage: Boolean get() = newImage != null || existingImageUrl != null
    val canSubmit: Boolean get() = title.isNotBlank() && hasImage && !isSubmitting

    /** Existing tags matching what the user typed, minus the ones already chosen. */
    val suggestions: List<String>
        get() {
            val q = normalizeTag(tagQuery)
            return knownTags
                .filter { known -> tags.none { it.equals(known, ignoreCase = true) } }
                .filter { q.isEmpty() || it.lowercase().contains(q) }
                .take(8)
        }

    /** A brand-new tag the user may create, or null when the text matches an existing/selected tag. */
    val createCandidate: String?
        get() {
            val n = normalizeTag(tagQuery)
            return if (n.isNotEmpty() && (knownTags + tags).none { it.equals(n, ignoreCase = true) }) n else null
        }
}