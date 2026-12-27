package com.udyneos.airftp.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun strokeIcon(
    name: String,
    strokeWidth: Float = 1.85f,
    block: PathBuilder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )
}.build()

private fun multiStrokeIcon(
    name: String,
    build: ImageVector.Builder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply(build).build()

private fun ImageVector.Builder.sPath(
    strokeWidth: Float = 1.85f,
    block: PathBuilder.() -> Unit
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )
}

object AppIcons {
    val WifiAir: ImageVector by lazy {
        strokeIcon("WifiAir") {
            moveTo(2.5f, 9f); curveTo(7.8f, 4.2f, 16.2f, 4.2f, 21.5f, 9f)
            moveTo(6f, 12.8f); curveTo(9.4f, 9.7f, 14.6f, 9.7f, 18f, 12.8f)
            moveTo(9.4f, 16.4f); curveTo(10.9f, 15.1f, 13.1f, 15.1f, 14.6f, 16.4f)
            moveTo(12f, 19.6f); lineTo(12.01f, 19.6f)
        }
    }

    val Power: ImageVector by lazy {
        strokeIcon("Power") {
            moveTo(12f, 3.5f); lineTo(12f, 11.5f)
            moveTo(17.2f, 6.8f)
            curveTo(19.9f, 9.1f, 20.4f, 13.2f, 18.4f, 16.3f)
            curveTo(16.4f, 19.4f, 12.4f, 20.6f, 8.9f, 19.3f)
            curveTo(5.4f, 18f, 3.4f, 14.2f, 4.3f, 10.6f)
            curveTo(4.7f, 9f, 5.6f, 7.7f, 6.8f, 6.8f)
        }
    }

    val Copy: ImageVector by lazy {
        multiStrokeIcon("Copy") {
            sPath {
                moveTo(9f, 9f); lineTo(18f, 9f)
                curveTo(19.1f, 9f, 20f, 9.9f, 20f, 11f)
                lineTo(20f, 19f)
                curveTo(20f, 20.1f, 19.1f, 21f, 18f, 21f)
                lineTo(9f, 21f)
                curveTo(7.9f, 21f, 7f, 20.1f, 7f, 19f)
                lineTo(7f, 11f)
                curveTo(7f, 9.9f, 7.9f, 9f, 9f, 9f); close()
            }
            sPath {
                moveTo(15f, 9f); lineTo(15f, 5f)
                curveTo(15f, 3.9f, 14.1f, 3f, 13f, 3f)
                lineTo(6f, 3f)
                curveTo(4.9f, 3f, 4f, 3.9f, 4f, 5f)
                lineTo(4f, 14f)
                curveTo(4f, 15.1f, 4.9f, 16f, 6f, 16f)
                lineTo(7f, 16f)
            }
        }
    }

    val QrCode: ImageVector by lazy {
        strokeIcon("QrCode") {
            moveTo(4f, 4f); lineTo(9f, 4f); lineTo(9f, 9f); lineTo(4f, 9f); close()
            moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f); lineTo(15f, 9f); close()
            moveTo(4f, 15f); lineTo(9f, 15f); lineTo(9f, 20f); lineTo(4f, 20f); close()
            moveTo(15f, 15f); lineTo(17.5f, 15f); lineTo(17.5f, 17.5f)
            moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f)
            moveTo(12f, 4f); lineTo(12f, 7f)
            moveTo(12f, 10f); lineTo(12f, 13f)
            moveTo(4f, 12f); lineTo(8f, 12f)
            moveTo(15f, 12f); lineTo(20f, 12f)
        }
    }

    val Scan: ImageVector by lazy {
        strokeIcon("Scan") {
            moveTo(4f, 8f); lineTo(4f, 5.5f); curveTo(4f, 4.7f, 4.7f, 4f, 5.5f, 4f); lineTo(8f, 4f)
            moveTo(16f, 4f); lineTo(18.5f, 4f); curveTo(19.3f, 4f, 20f, 4.7f, 20f, 5.5f); lineTo(20f, 8f)
            moveTo(20f, 16f); lineTo(20f, 18.5f); curveTo(20f, 19.3f, 19.3f, 20f, 18.5f, 20f); lineTo(16f, 20f)
            moveTo(8f, 20f); lineTo(5.5f, 20f); curveTo(4.7f, 20f, 4f, 19.3f, 4f, 18.5f); lineTo(4f, 16f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            moveTo(20f, 11.5f)
            curveTo(19.7f, 7.2f, 16.2f, 4f, 12f, 4f)
            curveTo(8.5f, 4f, 5.5f, 6.2f, 4.5f, 9.4f)
            moveTo(4f, 5f); lineTo(4.4f, 9.5f); lineTo(8.8f, 8.9f)
            moveTo(4f, 12.5f)
            curveTo(4.3f, 16.8f, 7.8f, 20f, 12f, 20f)
            curveTo(15.5f, 20f, 18.5f, 17.8f, 19.5f, 14.6f)
            moveTo(20f, 19f); lineTo(19.6f, 14.5f); lineTo(15.2f, 15.1f)
        }
    }

    val Folder: ImageVector by lazy {
        strokeIcon("Folder") {
            moveTo(3.5f, 7.5f)
            curveTo(3.5f, 6.4f, 4.4f, 5.5f, 5.5f, 5.5f)
            lineTo(9.4f, 5.5f)
            lineTo(11.3f, 7.8f)
            lineTo(18.5f, 7.8f)
            curveTo(19.6f, 7.8f, 20.5f, 8.7f, 20.5f, 9.8f)
            lineTo(20.5f, 17f)
            curveTo(20.5f, 18.1f, 19.6f, 19f, 18.5f, 19f)
            lineTo(5.5f, 19f)
            curveTo(4.4f, 19f, 3.5f, 18.1f, 3.5f, 17f)
            close()
        }
    }

    val FolderPlus: ImageVector by lazy {
        multiStrokeIcon("FolderPlus") {
            sPath {
                moveTo(3.5f, 7.5f)
                curveTo(3.5f, 6.4f, 4.4f, 5.5f, 5.5f, 5.5f)
                lineTo(9.4f, 5.5f); lineTo(11.3f, 7.8f); lineTo(18.5f, 7.8f)
                curveTo(19.6f, 7.8f, 20.5f, 8.7f, 20.5f, 9.8f)
                lineTo(20.5f, 17f)
                curveTo(20.5f, 18.1f, 19.6f, 19f, 18.5f, 19f)
                lineTo(5.5f, 19f)
                curveTo(4.4f, 19f, 3.5f, 18.1f, 3.5f, 17f); close()
            }
            sPath {
                moveTo(12f, 11f); lineTo(12f, 15.8f)
                moveTo(9.6f, 13.4f); lineTo(14.4f, 13.4f)
            }
        }
    }

    val FileGeneric: ImageVector by lazy {
        multiStrokeIcon("FileGeneric") {
            sPath {
                moveTo(7f, 3.5f); lineTo(13.5f, 3.5f); lineTo(18.5f, 8.5f); lineTo(18.5f, 18.8f)
                curveTo(18.5f, 19.7f, 17.7f, 20.5f, 16.8f, 20.5f)
                lineTo(7f, 20.5f)
                curveTo(6.1f, 20.5f, 5.3f, 19.7f, 5.3f, 18.8f)
                lineTo(5.3f, 5.2f)
                curveTo(5.3f, 4.3f, 6.1f, 3.5f, 7f, 3.5f); close()
            }
            sPath {
                moveTo(13.2f, 3.8f); lineTo(13.2f, 8.8f); lineTo(18.2f, 8.8f)
            }
        }
    }

    val FileApk: ImageVector by lazy {
        multiStrokeIcon("FileApk") {
            sPath {
                moveTo(7f, 7.5f); lineTo(17f, 7.5f)
                curveTo(18.1f, 7.5f, 19f, 8.4f, 19f, 9.5f)
                lineTo(19f, 18.2f)
                curveTo(19f, 19.3f, 18.1f, 20.2f, 17f, 20.2f)
                lineTo(7f, 20.2f)
                curveTo(5.9f, 20.2f, 5f, 19.3f, 5f, 18.2f)
                lineTo(5f, 9.5f)
                curveTo(5f, 8.4f, 5.9f, 7.5f, 7f, 7.5f); close()
            }
            sPath {
                moveTo(8.2f, 7.2f); curveTo(8.8f, 4.8f, 15.2f, 4.8f, 15.8f, 7.2f)
                moveTo(9.2f, 5f); lineTo(8f, 3.4f)
                moveTo(14.8f, 5f); lineTo(16f, 3.4f)
                moveTo(12f, 11.4f); lineTo(12f, 16.4f)
                moveTo(9.8f, 14.3f); lineTo(12f, 16.6f); lineTo(14.2f, 14.3f)
            }
        }
    }

    val FileZip: ImageVector by lazy {
        multiStrokeIcon("FileZip") {
            sPath {
                moveTo(7f, 3.5f); lineTo(17f, 3.5f)
                curveTo(18.1f, 3.5f, 19f, 4.4f, 19f, 5.5f)
                lineTo(19f, 18.5f)
                curveTo(19f, 19.6f, 18.1f, 20.5f, 17f, 20.5f)
                lineTo(7f, 20.5f)
                curveTo(5.9f, 20.5f, 5f, 19.6f, 5f, 18.5f)
                lineTo(5f, 5.5f)
                curveTo(5f, 4.4f, 5.9f, 3.5f, 7f, 3.5f); close()
            }
            sPath {
                moveTo(11f, 6.2f); lineTo(13f, 6.2f)
                moveTo(11f, 8.8f); lineTo(13f, 8.8f)
                moveTo(11f, 11.4f); lineTo(13f, 11.4f)
                moveTo(10.5f, 14.2f); lineTo(13.5f, 14.2f); lineTo(13.5f, 17.5f); lineTo(10.5f, 17.5f); close()
            }
        }
    }

    val FileMedia: ImageVector by lazy {
        multiStrokeIcon("FileMedia") {
            sPath {
                moveTo(5.5f, 4.5f); lineTo(18.5f, 4.5f)
                curveTo(19.6f, 4.5f, 20.5f, 5.4f, 20.5f, 6.5f)
                lineTo(20.5f, 17.5f)
                curveTo(20.5f, 18.6f, 19.6f, 19.5f, 18.5f, 19.5f)
                lineTo(5.5f, 19.5f)
                curveTo(4.4f, 19.5f, 3.5f, 18.6f, 3.5f, 17.5f)
                lineTo(3.5f, 6.5f)
                curveTo(3.5f, 5.4f, 4.4f, 4.5f, 5.5f, 4.5f); close()
            }
            sPath {
                moveTo(4f, 16.5f); lineTo(9f, 11.5f); lineTo(13.5f, 16f); lineTo(16.2f, 13.3f); lineTo(20f, 17f)
                moveTo(15.5f, 8.7f); lineTo(15.51f, 8.7f)
            }
        }
    }

    val FileDoc: ImageVector by lazy {
        multiStrokeIcon("FileDoc") {
            sPath {
                moveTo(7f, 3.5f); lineTo(13.5f, 3.5f); lineTo(18.5f, 8.5f); lineTo(18.5f, 18.8f)
                curveTo(18.5f, 19.7f, 17.7f, 20.5f, 16.8f, 20.5f)
                lineTo(7f, 20.5f)
                curveTo(6.1f, 20.5f, 5.3f, 19.7f, 5.3f, 18.8f)
                lineTo(5.3f, 5.2f)
                curveTo(5.3f, 4.3f, 6.1f, 3.5f, 7f, 3.5f); close()
            }
            sPath {
                moveTo(8.8f, 12.2f); lineTo(15f, 12.2f)
                moveTo(8.8f, 15.6f); lineTo(13.2f, 15.6f)
            }
        }
    }

    val FileCode: ImageVector by lazy {
        strokeIcon("FileCode") {
            moveTo(8.5f, 8f); lineTo(4.2f, 12f); lineTo(8.5f, 16f)
            moveTo(15.5f, 8f); lineTo(19.8f, 12f); lineTo(15.5f, 16f)
            moveTo(13.2f, 6f); lineTo(10.8f, 18f)
        }
    }

    val Upload: ImageVector by lazy {
        strokeIcon("Upload") {
            moveTo(12f, 16f); lineTo(12f, 5f)
            moveTo(7.5f, 9.5f); lineTo(12f, 5f); lineTo(16.5f, 9.5f)
            moveTo(4.5f, 18.8f); lineTo(19.5f, 18.8f)
        }
    }

    val Download: ImageVector by lazy {
        strokeIcon("Download") {
            moveTo(12f, 4.5f); lineTo(12f, 15.5f)
            moveTo(7.5f, 11f); lineTo(12f, 15.5f); lineTo(16.5f, 11f)
            moveTo(4.5f, 18.8f); lineTo(19.5f, 18.8f)
        }
    }

    val TransferQueue: ImageVector by lazy {
        strokeIcon("TransferQueue") {
            moveTo(4f, 8f); lineTo(19f, 8f)
            moveTo(15.5f, 4.8f); lineTo(19f, 8f); lineTo(15.5f, 11.2f)
            moveTo(20f, 16f); lineTo(5f, 16f)
            moveTo(8.5f, 12.8f); lineTo(5f, 16f); lineTo(8.5f, 19.2f)
        }
    }

    val Devices: ImageVector by lazy {
        multiStrokeIcon("Devices") {
            sPath {
                moveTo(3.5f, 6f); lineTo(15.5f, 6f)
                curveTo(16.3f, 6f, 17f, 6.7f, 17f, 7.5f)
                lineTo(17f, 16f)
                curveTo(17f, 16.8f, 16.3f, 17.5f, 15.5f, 17.5f)
                lineTo(3.5f, 17.5f)
                curveTo(2.7f, 17.5f, 2f, 16.8f, 2f, 16f)
                lineTo(2f, 7.5f)
                curveTo(2f, 6.7f, 2.7f, 6f, 3.5f, 6f); close()
            }
            sPath {
                moveTo(6.5f, 20f); lineTo(12.5f, 20f)
                moveTo(9.5f, 17.5f); lineTo(9.5f, 20f)
                moveTo(18f, 10.5f); lineTo(20.5f, 10.5f)
                curveTo(21.3f, 10.5f, 22f, 11.2f, 22f, 12f)
                lineTo(22f, 18.5f)
                curveTo(22f, 19.3f, 21.3f, 20f, 20.5f, 20f)
                lineTo(18f, 20f)
                curveTo(17.2f, 20f, 16.5f, 19.3f, 16.5f, 18.5f)
                lineTo(16.5f, 12f)
                curveTo(16.5f, 11.2f, 17.2f, 10.5f, 18f, 10.5f); close()
            }
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            moveTo(12f, 3.2f)
            lineTo(19f, 6.2f)
            lineTo(19f, 11.6f)
            curveTo(19f, 16.1f, 16f, 19.3f, 12f, 20.8f)
            curveTo(8f, 19.3f, 5f, 16.1f, 5f, 11.6f)
            lineTo(5f, 6.2f)
            close()
            moveTo(9.2f, 12.1f); lineTo(11.2f, 14.1f); lineTo(15f, 10.2f)
        }
    }

    val Settings: ImageVector by lazy {
        multiStrokeIcon("Settings") {
            sPath {
                moveTo(12f, 8.8f)
                curveTo(13.8f, 8.8f, 15.2f, 10.2f, 15.2f, 12f)
                curveTo(15.2f, 13.8f, 13.8f, 15.2f, 12f, 15.2f)
                curveTo(10.2f, 15.2f, 8.8f, 13.8f, 8.8f, 12f)
                curveTo(8.8f, 10.2f, 10.2f, 8.8f, 12f, 8.8f); close()
            }
            sPath {
                moveTo(12f, 3.2f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 20.8f)
                moveTo(3.2f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(20.8f, 12f)
                moveTo(5.8f, 5.8f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.2f, 18.2f)
                moveTo(18.2f, 5.8f); lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f); lineTo(5.8f, 18.2f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(10.8f, 4.5f)
            curveTo(14.3f, 4.5f, 17.1f, 7.3f, 17.1f, 10.8f)
            curveTo(17.1f, 14.3f, 14.3f, 17.1f, 10.8f, 17.1f)
            curveTo(7.3f, 17.1f, 4.5f, 14.3f, 4.5f, 10.8f)
            curveTo(4.5f, 7.3f, 7.3f, 4.5f, 10.8f, 4.5f); close()
            moveTo(15.5f, 15.5f); lineTo(19.8f, 19.8f)
        }
    }

    val Trash: ImageVector by lazy {
        strokeIcon("Trash") {
            moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            moveTo(9.2f, 7f); lineTo(9.2f, 4.6f); lineTo(14.8f, 4.6f); lineTo(14.8f, 7f)
            moveTo(6.8f, 7f); lineTo(7.6f, 18.8f)
            curveTo(7.7f, 19.7f, 8.4f, 20.4f, 9.3f, 20.4f)
            lineTo(14.7f, 20.4f)
            curveTo(15.6f, 20.4f, 16.3f, 19.7f, 16.4f, 18.8f)
            lineTo(17.2f, 7f)
            moveTo(10.3f, 11f); lineTo(10.5f, 16.5f)
            moveTo(13.7f, 11f); lineTo(13.5f, 16.5f)
        }
    }

    val Edit: ImageVector by lazy {
        strokeIcon("Edit") {
            moveTo(4f, 20f); lineTo(8f, 19.1f); lineTo(18.7f, 8.4f)
            curveTo(19.4f, 7.7f, 19.4f, 6.6f, 18.7f, 5.9f)
            lineTo(18.1f, 5.3f)
            curveTo(17.4f, 4.6f, 16.3f, 4.6f, 15.6f, 5.3f)
            lineTo(4.9f, 16f); close()
            moveTo(14.2f, 6.8f); lineTo(17.2f, 9.8f)
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            moveTo(17.5f, 4f); curveTo(19f, 4f, 20f, 5f, 20f, 6.5f); curveTo(20f, 8f, 19f, 9f, 17.5f, 9f); curveTo(16f, 9f, 15f, 8f, 15f, 6.5f); curveTo(15f, 5f, 16f, 4f, 17.5f, 4f); close()
            moveTo(6.5f, 9.5f); curveTo(8f, 9.5f, 9f, 10.5f, 9f, 12f); curveTo(9f, 13.5f, 8f, 14.5f, 6.5f, 14.5f); curveTo(5f, 14.5f, 4f, 13.5f, 4f, 12f); curveTo(4f, 10.5f, 5f, 9.5f, 6.5f, 9.5f); close()
            moveTo(17.5f, 15f); curveTo(19f, 15f, 20f, 16f, 20f, 17.5f); curveTo(20f, 19f, 19f, 20f, 17.5f, 20f); curveTo(16f, 20f, 15f, 19f, 15f, 17.5f); curveTo(15f, 16f, 16f, 15f, 17.5f, 15f); close()
            moveTo(8.8f, 10.8f); lineTo(15.2f, 7.6f)
            moveTo(8.8f, 13.2f); lineTo(15.2f, 16.4f)
        }
    }

    val Bookmark: ImageVector by lazy {
        strokeIcon("Bookmark") {
            moveTo(6.5f, 4.2f); lineTo(17.5f, 4.2f)
            curveTo(18.3f, 4.2f, 19f, 4.9f, 19f, 5.7f)
            lineTo(19f, 20f); lineTo(12f, 15.8f); lineTo(5f, 20f)
            lineTo(5f, 5.7f)
            curveTo(5f, 4.9f, 5.7f, 4.2f, 6.5f, 4.2f); close()
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp") {
            moveTo(12f, 18.5f); lineTo(12f, 5.5f)
            moveTo(6.5f, 11f); lineTo(12f, 5.5f); lineTo(17.5f, 11f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(5f, 12.5f); lineTo(9.8f, 17.3f); lineTo(19f, 7.2f)
        }
    }

    val Sort: ImageVector by lazy {
        strokeIcon("Sort") {
            moveTo(5f, 7f); lineTo(15f, 7f)
            moveTo(5f, 12f); lineTo(12f, 12f)
            moveTo(5f, 17f); lineTo(9f, 17f)
            moveTo(17.5f, 10f); lineTo(17.5f, 18f)
            moveTo(15f, 15.5f); lineTo(17.5f, 18f); lineTo(20f, 15.5f)
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("Eye") {
            moveTo(2.8f, 12f)
            curveTo(5.2f, 7.4f, 8.4f, 5.5f, 12f, 5.5f)
            curveTo(15.6f, 5.5f, 18.8f, 7.4f, 21.2f, 12f)
            curveTo(18.8f, 16.6f, 15.6f, 18.5f, 12f, 18.5f)
            curveTo(8.4f, 18.5f, 5.2f, 16.6f, 2.8f, 12f); close()
            moveTo(12f, 9.5f)
            curveTo(13.4f, 9.5f, 14.5f, 10.6f, 14.5f, 12f)
            curveTo(14.5f, 13.4f, 13.4f, 14.5f, 12f, 14.5f)
            curveTo(10.6f, 14.5f, 9.5f, 13.4f, 9.5f, 12f)
            curveTo(9.5f, 10.6f, 10.6f, 9.5f, 12f, 9.5f); close()
        }
    }

    val Plus: ImageVector by lazy {
        strokeIcon("Plus") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Warning: ImageVector by lazy {
        strokeIcon("Warning") {
            moveTo(12f, 4f); lineTo(20.5f, 19f); lineTo(3.5f, 19f); close()
            moveTo(12f, 10f); lineTo(12f, 14f)
            moveTo(12f, 16.6f); lineTo(12.01f, 16.6f)
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("Info") {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f); close()
            moveTo(12f, 11f); lineTo(12f, 16f)
            moveTo(12f, 8.2f); lineTo(12.01f, 8.2f)
        }
    }

    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            moveTo(19f, 12f); lineTo(5f, 12f)
            moveTo(10.5f, 6.5f); lineTo(5f, 12f); lineTo(10.5f, 17.5f)
        }
    }

    val MoreVert: ImageVector by lazy {
        strokeIcon("MoreVert", strokeWidth = 2.4f) {
            moveTo(12f, 6f); lineTo(12.01f, 6f)
            moveTo(12f, 12f); lineTo(12.01f, 12f)
            moveTo(12f, 18f); lineTo(12.01f, 18f)
        }
    }

    val Paste: ImageVector by lazy {
        multiStrokeIcon("Paste") {
            sPath {
                moveTo(9f, 4.5f); lineTo(15f, 4.5f)
                curveTo(15.6f, 4.5f, 16f, 4.9f, 16f, 5.5f)
                lineTo(16f, 7f); lineTo(8f, 7f); lineTo(8f, 5.5f)
                curveTo(8f, 4.9f, 8.4f, 4.5f, 9f, 4.5f); close()
            }
            sPath {
                moveTo(8f, 5.8f); lineTo(6.5f, 5.8f)
                curveTo(5.4f, 5.8f, 4.5f, 6.7f, 4.5f, 7.8f)
                lineTo(4.5f, 18.5f)
                curveTo(4.5f, 19.6f, 5.4f, 20.5f, 6.5f, 20.5f)
                lineTo(17.5f, 20.5f)
                curveTo(18.6f, 20.5f, 19.5f, 19.6f, 19.5f, 18.5f)
                lineTo(19.5f, 7.8f)
                curveTo(19.5f, 6.7f, 18.6f, 5.8f, 17.5f, 5.8f)
                lineTo(16f, 5.8f)
            }
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("Link") {
            moveTo(10f, 13.8f)
            curveTo(11.3f, 15.1f, 13.5f, 15.1f, 14.8f, 13.8f)
            lineTo(18.2f, 10.4f)
            curveTo(19.5f, 9.1f, 19.5f, 6.9f, 18.2f, 5.6f)
            curveTo(16.9f, 4.3f, 14.7f, 4.3f, 13.4f, 5.6f)
            lineTo(11.8f, 7.2f)
            moveTo(14f, 10.2f)
            curveTo(12.7f, 8.9f, 10.5f, 8.9f, 9.2f, 10.2f)
            lineTo(5.8f, 13.6f)
            curveTo(4.5f, 14.9f, 4.5f, 17.1f, 5.8f, 18.4f)
            curveTo(7.1f, 19.7f, 9.3f, 19.7f, 10.6f, 18.4f)
            lineTo(12.2f, 16.8f)
        }
    }

    val Sun: ImageVector by lazy {
        multiStrokeIcon("Sun") {
            sPath {
                moveTo(12f, 8.2f)
                curveTo(14.1f, 8.2f, 15.8f, 9.9f, 15.8f, 12f)
                curveTo(15.8f, 14.1f, 14.1f, 15.8f, 12f, 15.8f)
                curveTo(9.9f, 15.8f, 8.2f, 14.1f, 8.2f, 12f)
                curveTo(8.2f, 9.9f, 9.9f, 8.2f, 12f, 8.2f); close()
            }
            sPath {
                moveTo(12f, 3f); lineTo(12f, 5.2f)
                moveTo(12f, 18.8f); lineTo(12f, 21f)
                moveTo(3f, 12f); lineTo(5.2f, 12f)
                moveTo(18.8f, 12f); lineTo(21f, 12f)
                moveTo(5.6f, 5.6f); lineTo(7.2f, 7.2f)
                moveTo(16.8f, 16.8f); lineTo(18.4f, 18.4f)
                moveTo(18.4f, 5.6f); lineTo(16.8f, 7.2f)
                moveTo(7.2f, 16.8f); lineTo(5.6f, 18.4f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            moveTo(19.6f, 14.8f)
            curveTo(18.5f, 15.3f, 17.3f, 15.6f, 16f, 15.6f)
            curveTo(11.8f, 15.6f, 8.4f, 12.2f, 8.4f, 8f)
            curveTo(8.4f, 6.7f, 8.7f, 5.5f, 9.2f, 4.4f)
            curveTo(6.1f, 5.6f, 4f, 8.7f, 4f, 12.3f)
            curveTo(4f, 16.9f, 7.7f, 20.6f, 12.3f, 20.6f)
            curveTo(15.9f, 20.6f, 18.9f, 18.2f, 19.6f, 14.8f)
            close()
        }
    }
}
