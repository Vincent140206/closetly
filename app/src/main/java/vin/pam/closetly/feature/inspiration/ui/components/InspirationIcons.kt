package vin.pam.closetly.feature.inspiration.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Bookmark icons drawn as vectors so the feature does not depend on material-icons-extended. */
internal object InspirationIcons {
    val BookmarkFilled: ImageVector by lazy { bookmark(filled = true) }
    val BookmarkOutline: ImageVector by lazy { bookmark(filled = false) }

    private fun bookmark(filled: Boolean): ImageVector =
        ImageVector.Builder(
            name = if (filled) "BookmarkFilled" else "BookmarkOutline",
            defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).path(
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 3f)
            horizontalLineTo(18f)
            verticalLineTo(21f)
            lineTo(12f, 16.5f)
            lineTo(6f, 21f)
            close()
        }.build()

    // NEW: sliders icon for the sort button
    val Tune: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tune", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(4f, 7f); horizontalLineTo(14f)
            moveTo(18f, 7f); horizontalLineTo(20f)
            moveTo(4f, 17f); horizontalLineTo(6f)
            moveTo(10f, 17f); horizontalLineTo(20f)
            moveTo(14f, 7f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
            moveTo(6f, 17f); arcToRelative(2f, 2f, 0f, true, false, 4f, 0f); arcToRelative(2f, 2f, 0f, true, false, -4f, 0f)
        }.build()
    }

    // NEW: picture frame with sun and mountains, for "Galeri"
    val Gallery: ImageVector by lazy {
        outlineIcon("Gallery") {
            // frame
            moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(19f); horizontalLineTo(4f); close()
            // sun
            moveTo(7.5f, 9.5f)
            arcToRelative(1.5f, 1.5f, 0f, true, false, 3f, 0f)
            arcToRelative(1.5f, 1.5f, 0f, true, false, -3f, 0f)
            // mountains
            moveTo(4f, 17f); lineTo(9f, 12.5f); lineTo(13f, 16f); lineTo(16f, 13f); lineTo(20f, 17f)
        }
    }

    // NEW: camera body with lens, for "Kamera"
    val Camera: ImageVector by lazy {
        outlineIcon("Camera") {
            // body with viewfinder bump
            moveTo(3f, 8f); horizontalLineTo(7f); lineTo(9f, 5f); horizontalLineTo(15f); lineTo(17f, 8f)
            horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
            // lens
            moveTo(8.5f, 13.5f)
            arcToRelative(3.5f, 3.5f, 0f, true, false, 7f, 0f)
            arcToRelative(3.5f, 3.5f, 0f, true, false, -7f, 0f)
        }
    }

    /** Stroke-only 24dp icon. Tint it with the Icon's `tint`; the black here is just a default. */
    private fun outlineIcon(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = pathBuilder,
        ).build()
}
