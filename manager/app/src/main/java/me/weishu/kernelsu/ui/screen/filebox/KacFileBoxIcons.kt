package me.weishu.kernelsu.ui.screen.filebox

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Cohesive minimalist line-art icon set for FileBox menus & dialogs.
 * Uniform 24x24 viewport, 1.65dp stroke weight, rounded caps & joins so every action
 * feels native to KernelAC's glass/HUD visual system rather than mismatched stock stickers.
 */
object KacFileBoxIcons {

    private fun lineIcon(
        name: String,
        strokeWidth: Float = 1.65f,
        block: PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()

    // Overlapping crisp rounded sheets
    val Copy: ImageVector by lazy {
        lineIcon("KacCopy") {
            // Front sheet (9,9 -> 19,19)
            moveTo(11f, 9f); lineTo(17.5f, 9f)
            quadTo(19.5f, 9f, 19.5f, 11f)
            lineTo(19.5f, 17.5f)
            quadTo(19.5f, 19.5f, 17.5f, 19.5f)
            lineTo(11f, 19.5f)
            quadTo(9f, 19.5f, 9f, 17.5f)
            lineTo(9f, 11f)
            quadTo(9f, 9f, 11f, 9f)
            close()
            // Back sheet L-contour
            moveTo(6.5f, 15f)
            quadTo(4.5f, 15f, 4.5f, 13f)
            lineTo(4.5f, 6.5f)
            quadTo(4.5f, 4.5f, 6.5f, 4.5f)
            lineTo(13f, 4.5f)
            quadTo(15f, 4.5f, 15f, 6.5f)
        }
    }

    // Sleek transfer arrow pointing right (left pane -> right pane)
    val MoveRight: ImageVector by lazy {
        lineIcon("KacMoveRight") {
            // Left tray bracket
            moveTo(10.5f, 4.5f); lineTo(6.5f, 4.5f)
            quadTo(4.5f, 4.5f, 4.5f, 6.5f)
            lineTo(4.5f, 17.5f)
            quadTo(4.5f, 19.5f, 6.5f, 19.5f)
            lineTo(10.5f, 19.5f)
            // Horizontal arrow ->
            moveTo(9.5f, 12f); lineTo(19.5f, 12f)
            moveTo(15.5f, 8f); lineTo(19.5f, 12f); lineTo(15.5f, 16f)
        }
    }

    // Sleek transfer arrow pointing left (right pane -> left pane)
    val MoveLeft: ImageVector by lazy {
        lineIcon("KacMoveLeft") {
            // Right tray bracket
            moveTo(13.5f, 4.5f); lineTo(17.5f, 4.5f)
            quadTo(19.5f, 4.5f, 19.5f, 6.5f)
            lineTo(19.5f, 17.5f)
            quadTo(19.5f, 19.5f, 17.5f, 19.5f)
            lineTo(13.5f, 19.5f)
            // Horizontal arrow <-
            moveTo(14.5f, 12f); lineTo(4.5f, 12f)
            moveTo(8.5f, 8f); lineTo(4.5f, 12f); lineTo(8.5f, 16f)
        }
    }

    // Refined slim trash vessel
    val Delete: ImageVector by lazy {
        lineIcon("KacDelete") {
            // Top bar
            moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            // Handle
            moveTo(9.5f, 7f); lineTo(9.5f, 5.2f)
            quadTo(9.5f, 4f, 10.7f, 4f); lineTo(13.3f, 4f)
            quadTo(14.5f, 4f, 14.5f, 5.2f); lineTo(14.5f, 7f)
            // Tapered body
            moveTo(6.5f, 7f); lineTo(7.4f, 18f)
            quadTo(7.6f, 19.8f, 9.4f, 19.8f); lineTo(14.6f, 19.8f)
            quadTo(16.4f, 19.8f, 16.6f, 18f); lineTo(17.5f, 7f)
            // Inner ribs
            moveTo(10.2f, 10.8f); lineTo(10.5f, 16.2f)
            moveTo(13.8f, 10.8f); lineTo(13.5f, 16.2f)
        }
    }

    // Minimalist stylus nib + baseline
    val Rename: ImageVector by lazy {
        lineIcon("KacRename") {
            moveTo(15.2f, 4.8f); lineTo(19.2f, 8.8f)
            lineTo(9.8f, 18.2f); lineTo(5f, 19f); lineTo(5.8f, 14.2f)
            close()
            moveTo(12.8f, 7.2f); lineTo(16.8f, 11.2f)
            moveTo(13.5f, 19.5f); lineTo(19.5f, 19.5f)
        }
    }

    // Clean archive package box with centered seam
    val Archive: ImageVector by lazy {
        lineIcon("KacArchive") {
            // Top lid bar
            moveTo(4f, 6.2f)
            quadTo(4f, 4.5f, 5.8f, 4.5f); lineTo(18.2f, 4.5f)
            quadTo(20f, 4.5f, 20f, 6.2f); lineTo(20f, 8f)
            quadTo(20f, 9f, 19f, 9f); lineTo(5f, 9f)
            quadTo(4f, 9f, 4f, 8f)
            close()
            // Lower box
            moveTo(5.5f, 9f); lineTo(5.5f, 17.5f)
            quadTo(5.5f, 19.5f, 7.5f, 19.5f); lineTo(16.5f, 19.5f)
            quadTo(18.5f, 19.5f, 18.5f, 17.5f); lineTo(18.5f, 9f)
            // Center pull tab
            moveTo(10f, 13f); lineTo(14f, 13f)
        }
    }

    // Sleek security shield with keyhole dot (permissions)
    val ShieldPerm: ImageVector by lazy {
        lineIcon("KacShieldPerm") {
            moveTo(12f, 3.8f)
            lineTo(18.8f, 6.5f)
            lineTo(18.8f, 11.8f)
            quadTo(18.8f, 17.2f, 12f, 20.2f)
            quadTo(5.2f, 17.2f, 5.2f, 11.8f)
            lineTo(5.2f, 6.5f)
            close()
            // Center precision lock/key line
            moveTo(12f, 10.2f); lineTo(12f, 14.2f)
            moveTo(10.4f, 12.2f); lineTo(13.6f, 12.2f)
        }
    }

    // Minimalist path / link glyph (`/` slash inside subtle brackets)
    val CopyPath: ImageVector by lazy {
        lineIcon("KacCopyPath") {
            moveTo(8.5f, 6.5f); lineTo(4.5f, 12f); lineTo(8.5f, 17.5f)
            moveTo(15.5f, 6.5f); lineTo(19.5f, 12f); lineTo(15.5f, 17.5f)
            moveTo(13.5f, 5.5f); lineTo(10.5f, 18.5f)
        }
    }

    // Crisp hash / integrity verification (#)
    val VerifyHash: ImageVector by lazy {
        lineIcon("KacVerifyHash") {
            moveTo(9.5f, 4.5f); lineTo(7.5f, 19.5f)
            moveTo(16.5f, 4.5f); lineTo(14.5f, 19.5f)
            moveTo(4.5f, 9.5f); lineTo(19.5f, 9.5f)
            moveTo(4.5f, 14.5f); lineTo(19.5f, 14.5f)
        }
    }

    // Open-with external launch box + diagonal arrow
    val OpenAs: ImageVector by lazy {
        lineIcon("KacOpenAs") {
            moveTo(14.5f, 4.5f); lineTo(19.5f, 4.5f); lineTo(19.5f, 9.5f)
            moveTo(19.5f, 4.5f); lineTo(11f, 13f)
            moveTo(18.5f, 13.5f); lineTo(18.5f, 17.5f)
            quadTo(18.5f, 19.5f, 16.5f, 19.5f); lineTo(6.5f, 19.5f)
            quadTo(4.5f, 19.5f, 4.5f, 17.5f); lineTo(4.5f, 7.5f)
            quadTo(4.5f, 5.5f, 6.5f, 5.5f); lineTo(10.5f, 5.5f)
        }
    }

    // Extract out of archive (tray + upward arrow)
    val Extract: ImageVector by lazy {
        lineIcon("KacExtract") {
            moveTo(12f, 14.5f); lineTo(12f, 4.5f)
            moveTo(8.2f, 8.3f); lineTo(12f, 4.5f); lineTo(15.8f, 8.3f)
            moveTo(4.5f, 14.5f); lineTo(4.5f, 17.5f)
            quadTo(4.5f, 19.5f, 6.5f, 19.5f); lineTo(17.5f, 19.5f)
            quadTo(19.5f, 19.5f, 19.5f, 17.5f); lineTo(19.5f, 14.5f)
        }
    }

    // Browse inside folder/zip
    val BrowseZip: ImageVector by lazy {
        lineIcon("KacBrowseZip") {
            moveTo(4.5f, 7.2f)
            quadTo(4.5f, 5.5f, 6.2f, 5.5f); lineTo(9.8f, 5.5f)
            lineTo(11.6f, 7.8f); lineTo(17.8f, 7.8f)
            quadTo(19.5f, 7.8f, 19.5f, 9.5f); lineTo(19.5f, 17.2f)
            quadTo(19.5f, 18.8f, 17.8f, 18.8f); lineTo(6.2f, 18.8f)
            quadTo(4.5f, 18.8f, 4.5f, 17.2f)
            close()
            moveTo(8.5f, 13.3f); lineTo(15.5f, 13.3f)
        }
    }

    // Text editor document with lines
    val TextDoc: ImageVector by lazy {
        lineIcon("KacTextDoc") {
            moveTo(6.5f, 4.5f); lineTo(14f, 4.5f); lineTo(18.5f, 9f)
            lineTo(18.5f, 17.8f); quadTo(18.5f, 19.5f, 16.8f, 19.5f)
            lineTo(6.5f, 19.5f); quadTo(5f, 19.5f, 5f, 17.8f)
            lineTo(5f, 6.2f); quadTo(5f, 4.5f, 6.5f, 4.5f)
            close()
            moveTo(13.8f, 4.8f); lineTo(13.8f, 9.2f); lineTo(18.2f, 9.2f)
            moveTo(8.5f, 12.8f); lineTo(15f, 12.8f)
            moveTo(8.5f, 16f); lineTo(13f, 16f)
        }
    }

    // Hex / Binary grid
    val HexView: ImageVector by lazy {
        lineIcon("KacHexView") {
            moveTo(6.2f, 4.5f); lineTo(17.8f, 4.5f)
            quadTo(19.5f, 4.5f, 19.5f, 6.2f); lineTo(19.5f, 17.8f)
            quadTo(19.5f, 19.5f, 17.8f, 19.5f); lineTo(6.2f, 19.5f)
            quadTo(4.5f, 19.5f, 4.5f, 17.8f); lineTo(4.5f, 6.2f)
            quadTo(4.5f, 4.5f, 6.2f, 4.5f)
            close()
            moveTo(8.5f, 9.5f); lineTo(10.5f, 9.5f); lineTo(10.5f, 14.5f); lineTo(8.5f, 14.5f); close()
            moveTo(14.5f, 9.5f); lineTo(14.5f, 14.5f)
        }
    }

    // Terminal prompt (>_)
    val TerminalRun: ImageVector by lazy {
        lineIcon("KacTerminalRun") {
            moveTo(5.8f, 5f); lineTo(18.2f, 5f)
            quadTo(20f, 5f, 20f, 6.8f); lineTo(20f, 17.2f)
            quadTo(20f, 19f, 18.2f, 19f); lineTo(5.8f, 19f)
            quadTo(4f, 19f, 4f, 17.2f); lineTo(4f, 6.8f)
            quadTo(4f, 5f, 5.8f, 5f)
            close()
            moveTo(8f, 9.8f); lineTo(10.8f, 12.2f); lineTo(8f, 14.6f)
            moveTo(12.5f, 14.6f); lineTo(16f, 14.6f)
        }
    }

    // APK package diamond/cube
    val ApkPackage: ImageVector by lazy {
        lineIcon("KacApkPackage") {
            moveTo(12f, 3.8f); lineTo(19.2f, 7.8f); lineTo(19.2f, 16.2f)
            lineTo(12f, 20.2f); lineTo(4.8f, 16.2f); lineTo(4.8f, 7.8f)
            close()
            moveTo(4.8f, 7.8f); lineTo(12f, 11.8f); lineTo(19.2f, 7.8f)
            moveTo(12f, 11.8f); lineTo(12f, 20.2f)
        }
    }

    // SQLite cylinder database
    val Database: ImageVector by lazy {
        lineIcon("KacDatabase") {
            moveTo(5.5f, 7.2f)
            quadTo(5.5f, 4.8f, 12f, 4.8f); quadTo(18.5f, 4.8f, 18.5f, 7.2f)
            quadTo(18.5f, 9.6f, 12f, 9.6f); quadTo(5.5f, 9.6f, 5.5f, 7.2f)
            close()
            moveTo(5.5f, 7.2f); lineTo(5.5f, 16.8f)
            quadTo(5.5f, 19.2f, 12f, 19.2f); quadTo(18.5f, 19.2f, 18.5f, 16.8f)
            lineTo(18.5f, 7.2f)
            moveTo(5.5f, 12f); quadTo(5.5f, 14.4f, 12f, 14.4f); quadTo(18.5f, 14.4f, 18.5f, 12f)
        }
    }

    // Flash module lightning bolt
    val FlashBolt: ImageVector by lazy {
        lineIcon("KacFlashBolt") {
            moveTo(13.2f, 3.8f); lineTo(6.2f, 13.2f); lineTo(11.6f, 13.2f)
            lineTo(10.8f, 20.2f); lineTo(17.8f, 10.8f); lineTo(12.4f, 10.8f)
            close()
        }
    }

    // Unified rounded folder contour
    val Folder: ImageVector by lazy {
        lineIcon("KacFolder") {
            moveTo(3.8f, 7.2f)
            quadTo(3.8f, 5.2f, 5.8f, 5.2f)
            lineTo(9.6f, 5.2f)
            lineTo(11.6f, 7.5f)
            lineTo(18.2f, 7.5f)
            quadTo(20.2f, 7.5f, 20.2f, 9.5f)
            lineTo(20.2f, 16.8f)
            quadTo(20.2f, 18.8f, 18.2f, 18.8f)
            lineTo(5.8f, 18.8f)
            quadTo(3.8f, 18.8f, 3.8f, 16.8f)
            close()
        }
    }

    // Image frame with mountain curve & sun dot
    val ImageFile: ImageVector by lazy {
        lineIcon("KacImageFile") {
            moveTo(6.2f, 4.8f); lineTo(17.8f, 4.8f)
            quadTo(19.5f, 4.8f, 19.5f, 6.5f); lineTo(19.5f, 17.5f)
            quadTo(19.5f, 19.2f, 17.8f, 19.2f); lineTo(6.2f, 19.2f)
            quadTo(4.5f, 19.2f, 4.5f, 17.5f); lineTo(4.5f, 6.5f)
            quadTo(4.5f, 4.8f, 6.2f, 4.8f)
            close()
            moveTo(4.8f, 15.8f); lineTo(9.2f, 11.6f); lineTo(13.2f, 15.2f); lineTo(16.0f, 12.8f); lineTo(19.2f, 15.8f)
            moveTo(15.2f, 8.6f); lineTo(15.3f, 8.6f)
        }
    }

    // Code / Config document (< />)
    val CodeDoc: ImageVector by lazy {
        lineIcon("KacCodeDoc") {
            moveTo(9.2f, 8.2f); lineTo(5.2f, 12f); lineTo(9.2f, 15.8f)
            moveTo(14.8f, 8.2f); lineTo(18.8f, 12f); lineTo(14.8f, 15.8f)
            moveTo(13.2f, 7.2f); lineTo(10.8f, 16.8f)
        }
    }

    // Dual opposite horizontal arrows for pane sync (⇄)
    val SyncDual: ImageVector by lazy {
        lineIcon("KacSyncDual") {
            moveTo(5f, 8.5f); lineTo(19f, 8.5f)
            moveTo(15.5f, 5.2f); lineTo(19f, 8.5f); lineTo(15.5f, 11.8f)
            moveTo(19f, 15.5f); lineTo(5f, 15.5f)
            moveTo(8.5f, 12.2f); lineTo(5f, 15.5f); lineTo(8.5f, 18.8f)
        }
    }

    // Bookmark ribbon
    val Bookmark: ImageVector by lazy {
        lineIcon("KacBookmark") {
            moveTo(6.8f, 4.5f); lineTo(17.2f, 4.5f)
            quadTo(18.8f, 4.5f, 18.8f, 6.2f)
            lineTo(18.8f, 19.5f)
            lineTo(12f, 15.2f)
            lineTo(5.2f, 19.5f)
            lineTo(5.2f, 6.2f)
            quadTo(5.2f, 4.5f, 6.8f, 4.5f)
            close()
        }
    }

    // Plus inside soft rounded square (New item)
    val NewAdd: ImageVector by lazy {
        lineIcon("KacNewAdd") {
            moveTo(6.8f, 4.5f); lineTo(17.2f, 4.5f)
            quadTo(19.5f, 4.5f, 19.5f, 6.8f); lineTo(19.5f, 17.2f)
            quadTo(19.5f, 19.5f, 17.2f, 19.5f); lineTo(6.8f, 19.5f)
            quadTo(4.5f, 19.5f, 4.5f, 17.2f); lineTo(4.5f, 6.8f)
            quadTo(4.5f, 4.5f, 6.8f, 4.5f)
            close()
            moveTo(12f, 8.5f); lineTo(12f, 15.5f)
            moveTo(8.5f, 12f); lineTo(15.5f, 12f)
        }
    }

    // Batch check square (Multi-select / Select All)
    val SelectAll: ImageVector by lazy {
        lineIcon("KacSelectAll") {
            moveTo(6.8f, 4.8f); lineTo(17.2f, 4.8f)
            quadTo(19.2f, 4.8f, 19.2f, 6.8f); lineTo(19.2f, 17.2f)
            quadTo(19.2f, 19.2f, 17.2f, 19.2f); lineTo(6.8f, 19.2f)
            quadTo(4.8f, 19.2f, 4.8f, 17.2f); lineTo(4.8f, 6.8f)
            quadTo(4.8f, 4.8f, 6.8f, 4.8f)
            close()
            moveTo(8.6f, 12.2f); lineTo(11.1f, 14.7f); lineTo(15.6f, 9.6f)
        }
    }

    // Invert selection (split circle with diagonal)
    val InvertSelect: ImageVector by lazy {
        lineIcon("KacInvertSelect") {
            moveTo(12f, 4.5f)
            quadTo(19.5f, 4.5f, 19.5f, 12f)
            quadTo(19.5f, 19.5f, 12f, 19.5f)
            quadTo(4.5f, 19.5f, 4.5f, 12f)
            quadTo(4.5f, 4.5f, 12f, 4.5f)
            close()
            moveTo(6.8f, 17.2f); lineTo(17.2f, 6.8f)
        }
    }

    // Info / Properties circle (i)
    val InfoProps: ImageVector by lazy {
        lineIcon("KacInfoProps") {
            moveTo(12f, 4.5f)
            quadTo(19.5f, 4.5f, 19.5f, 12f)
            quadTo(19.5f, 19.5f, 12f, 19.5f)
            quadTo(4.5f, 19.5f, 4.5f, 12f)
            quadTo(4.5f, 4.5f, 12f, 4.5f)
            close()
            moveTo(12f, 11.2f); lineTo(12f, 15.8f)
            moveTo(12f, 8.2f); lineTo(12.05f, 8.2f)
        }
    }

    // Share tray + upward arrow
    val Share: ImageVector by lazy {
        lineIcon("KacShare") {
            moveTo(12f, 14.2f); lineTo(12f, 4.5f)
            moveTo(8.5f, 8f); lineTo(12f, 4.5f); lineTo(15.5f, 8f)
            moveTo(7.5f, 11.2f); lineTo(6.2f, 11.2f)
            quadTo(4.8f, 11.2f, 4.8f, 12.6f); lineTo(4.8f, 17.8f)
            quadTo(4.8f, 19.2f, 6.2f, 19.2f); lineTo(17.8f, 19.2f)
            quadTo(19.2f, 19.2f, 19.2f, 17.8f); lineTo(19.2f, 12.6f)
            quadTo(19.2f, 11.2f, 17.8f, 11.2f); lineTo(16.5f, 11.2f)
        }
    }
}
