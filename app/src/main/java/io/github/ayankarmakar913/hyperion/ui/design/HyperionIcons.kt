package io.github.ayankarmakar913.hyperion.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Modern SF-Symbol-inspired smooth rounded icon pairs for bottom navigation tabs:
 * outlined rounded strokes when unselected, matching solid rounded silhouettes when selected.
 */
object HyperionIcons {

    val HomeOutlined: ImageVector by lazy {
        ImageVector.Builder("HyperionHomeOutlined", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 10.6f)
                lineTo(10.8f, 4.35f)
                quadTo(12f, 3.35f, 13.2f, 4.35f)
                lineTo(20.5f, 10.6f)
                moveTo(5.8f, 9.2f)
                lineTo(5.8f, 18.2f)
                quadTo(5.8f, 20.2f, 7.8f, 20.2f)
                lineTo(16.2f, 20.2f)
                quadTo(18.2f, 20.2f, 18.2f, 18.2f)
                lineTo(18.2f, 9.2f)
                moveTo(9.8f, 20.2f)
                lineTo(9.8f, 15.2f)
                quadTo(9.8f, 13.6f, 11.4f, 13.6f)
                lineTo(12.6f, 13.6f)
                quadTo(14.2f, 13.6f, 14.2f, 15.2f)
                lineTo(14.2f, 20.2f)
            }
        }.build()
    }

    val HomeFilled: ImageVector by lazy {
        ImageVector.Builder("HyperionHomeFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(10.8f, 3.8f)
                quadTo(12f, 2.75f, 13.2f, 3.8f)
                lineTo(20.6f, 10.1f)
                quadTo(21.45f, 10.85f, 20.9f, 11.75f)
                quadTo(20.4f, 12.55f, 19.45f, 12.2f)
                lineTo(19f, 11.9f)
                lineTo(19f, 18.1f)
                quadTo(19f, 20.8f, 16.3f, 20.8f)
                lineTo(7.7f, 20.8f)
                quadTo(5f, 20.8f, 5f, 18.1f)
                lineTo(5f, 11.9f)
                lineTo(4.55f, 12.2f)
                quadTo(3.6f, 12.55f, 3.1f, 11.75f)
                quadTo(2.55f, 10.85f, 3.4f, 10.1f)
                close()
                // Smooth rounded doorway cutout
                moveTo(10.0f, 19.2f)
                lineTo(10.0f, 15.3f)
                quadTo(10.0f, 13.7f, 11.6f, 13.7f)
                lineTo(12.4f, 13.7f)
                quadTo(14.0f, 13.7f, 14.0f, 15.3f)
                lineTo(14.0f, 19.2f)
                quadTo(14.0f, 19.8f, 13.4f, 19.8f)
                lineTo(10.6f, 19.8f)
                quadTo(10.0f, 19.8f, 10.0f, 19.2f)
                close()
            }
        }.build()
    }

    val DrivesOutlined: ImageVector by lazy {
        ImageVector.Builder("HyperionDrivesOutlined", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top drive bay
                moveTo(6.2f, 4.4f)
                lineTo(17.8f, 4.4f)
                quadTo(20.2f, 4.4f, 20.2f, 6.8f)
                lineTo(20.2f, 8.2f)
                quadTo(20.2f, 10.6f, 17.8f, 10.6f)
                lineTo(6.2f, 10.6f)
                quadTo(3.8f, 10.6f, 3.8f, 8.2f)
                lineTo(3.8f, 6.8f)
                quadTo(3.8f, 4.4f, 6.2f, 4.4f)
                close()
                // Bottom drive bay
                moveTo(6.2f, 13.4f)
                lineTo(17.8f, 13.4f)
                quadTo(20.2f, 13.4f, 20.2f, 15.8f)
                lineTo(20.2f, 17.2f)
                quadTo(20.2f, 19.6f, 17.8f, 19.6f)
                lineTo(6.2f, 19.6f)
                quadTo(3.8f, 19.6f, 3.8f, 17.2f)
                lineTo(3.8f, 15.8f)
                quadTo(3.8f, 13.4f, 6.2f, 13.4f)
                close()
                // LED indicators
                moveTo(7.5f, 7.5f)
                lineTo(7.6f, 7.5f)
                moveTo(7.5f, 16.5f)
                lineTo(7.6f, 16.5f)
            }
        }.build()
    }

    val DrivesFilled: ImageVector by lazy {
        ImageVector.Builder("HyperionDrivesFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Top filled tray
                moveTo(6.2f, 3.9f)
                lineTo(17.8f, 3.9f)
                quadTo(20.7f, 3.9f, 20.7f, 6.8f)
                lineTo(20.7f, 8.2f)
                quadTo(20.7f, 11.1f, 17.8f, 11.1f)
                lineTo(6.2f, 11.1f)
                quadTo(3.3f, 11.1f, 3.3f, 8.2f)
                lineTo(3.3f, 6.8f)
                quadTo(3.3f, 3.9f, 6.2f, 3.9f)
                close()
                // Top LED cutout
                moveTo(6.4f, 7.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 8.8f, 7.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 6.4f, 7.5f)
                close()
                // Bottom filled tray
                moveTo(6.2f, 12.9f)
                lineTo(17.8f, 12.9f)
                quadTo(20.7f, 12.9f, 20.7f, 15.8f)
                lineTo(20.7f, 17.2f)
                quadTo(20.7f, 20.1f, 17.8f, 20.1f)
                lineTo(6.2f, 20.1f)
                quadTo(3.3f, 20.1f, 3.3f, 17.2f)
                lineTo(3.3f, 15.8f)
                quadTo(3.3f, 12.9f, 6.2f, 12.9f)
                close()
                // Bottom LED cutout
                moveTo(6.4f, 16.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 8.8f, 16.5f)
                arcTo(1.2f, 1.2f, 0f, true, true, 6.4f, 16.5f)
                close()
            }
        }.build()
    }

    val UsbOutlined: ImageVector by lazy {
        ImageVector.Builder("HyperionUsbOutlined", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Rounded USB plug housing
                moveTo(8.5f, 9.2f)
                lineTo(15.5f, 9.2f)
                quadTo(17.5f, 9.2f, 17.5f, 11.2f)
                lineTo(17.5f, 13.8f)
                quadTo(17.5f, 17.4f, 13.9f, 17.4f)
                lineTo(10.1f, 17.4f)
                quadTo(6.5f, 17.4f, 6.5f, 13.8f)
                lineTo(6.5f, 11.2f)
                quadTo(6.5f, 9.2f, 8.5f, 9.2f)
                close()
                // Rounded metal tip
                moveTo(9.2f, 9.2f)
                lineTo(9.2f, 5.4f)
                quadTo(9.2f, 4.0f, 10.6f, 4.0f)
                lineTo(13.4f, 4.0f)
                quadTo(14.8f, 4.0f, 14.8f, 5.4f)
                lineTo(14.8f, 9.2f)
                // Cable tail
                moveTo(12f, 17.4f)
                lineTo(12f, 20.4f)
            }
        }.build()
    }

    val UsbFilled: ImageVector by lazy {
        ImageVector.Builder("HyperionUsbFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Rounded tip
                moveTo(10.6f, 3.6f)
                lineTo(13.4f, 3.6f)
                quadTo(15.3f, 3.6f, 15.3f, 5.5f)
                lineTo(15.3f, 9.0f)
                lineTo(15.8f, 9.0f)
                quadTo(18.0f, 9.0f, 18.0f, 11.2f)
                lineTo(18.0f, 13.8f)
                quadTo(18.0f, 17.6f, 14.2f, 17.9f)
                lineTo(13.1f, 17.9f)
                lineTo(13.1f, 20.1f)
                quadTo(13.1f, 21.1f, 12.0f, 21.1f)
                quadTo(10.9f, 21.1f, 10.9f, 20.1f)
                lineTo(10.9f, 17.9f)
                lineTo(9.8f, 17.9f)
                quadTo(6.0f, 17.6f, 6.0f, 13.8f)
                lineTo(6.0f, 11.2f)
                quadTo(6.0f, 9.0f, 8.2f, 9.0f)
                lineTo(8.7f, 9.0f)
                lineTo(8.7f, 5.5f)
                quadTo(8.7f, 3.6f, 10.6f, 3.6f)
                close()
                // Tip slot cutouts
                moveTo(10.5f, 5.6f)
                lineTo(13.5f, 5.6f)
                lineTo(13.5f, 8.9f)
                lineTo(10.5f, 8.9f)
                close()
                // Accent pill bar inside body
                moveTo(10.1f, 12.8f)
                lineTo(13.9f, 12.8f)
                quadTo(14.7f, 12.8f, 14.7f, 13.6f)
                quadTo(14.7f, 14.4f, 13.9f, 14.4f)
                lineTo(10.1f, 14.4f)
                quadTo(9.3f, 14.4f, 9.3f, 13.6f)
                quadTo(9.3f, 12.8f, 10.1f, 12.8f)
                close()
            }
        }.build()
    }

    val DiagnosticsOutlined: ImageVector by lazy {
        ImageVector.Builder("HyperionDiagnosticsOutlined", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 3.8f)
                lineTo(17.5f, 3.8f)
                quadTo(20.2f, 3.8f, 20.2f, 6.5f)
                lineTo(20.2f, 17.5f)
                quadTo(20.2f, 20.2f, 17.5f, 20.2f)
                lineTo(6.5f, 20.2f)
                quadTo(3.8f, 20.2f, 3.8f, 17.5f)
                lineTo(3.8f, 6.5f)
                quadTo(3.8f, 3.8f, 6.5f, 3.8f)
                close()
                // 3 rounded bar-chart strokes
                moveTo(8.3f, 16.0f)
                lineTo(8.3f, 12.4f)
                moveTo(12.0f, 16.0f)
                lineTo(12.0f, 8.2f)
                moveTo(15.7f, 16.0f)
                lineTo(15.7f, 11.2f)
            }
        }.build()
    }

    val DiagnosticsFilled: ImageVector by lazy {
        ImageVector.Builder("HyperionDiagnosticsFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(6.5f, 3.4f)
                lineTo(17.5f, 3.4f)
                quadTo(20.6f, 3.4f, 20.6f, 6.5f)
                lineTo(20.6f, 17.5f)
                quadTo(20.6f, 20.6f, 17.5f, 20.6f)
                lineTo(6.5f, 20.6f)
                quadTo(3.4f, 20.6f, 3.4f, 17.5f)
                lineTo(3.4f, 6.5f)
                quadTo(3.4f, 3.4f, 6.5f, 3.4f)
                close()
                // Left bar cutout
                moveTo(7.3f, 12.4f)
                quadTo(7.3f, 11.4f, 8.3f, 11.4f)
                quadTo(9.3f, 11.4f, 9.3f, 12.4f)
                lineTo(9.3f, 16.0f)
                quadTo(9.3f, 17.0f, 8.3f, 17.0f)
                quadTo(7.3f, 17.0f, 7.3f, 16.0f)
                close()
                // Middle bar cutout
                moveTo(11.0f, 8.2f)
                quadTo(11.0f, 7.2f, 12.0f, 7.2f)
                quadTo(13.0f, 7.2f, 13.0f, 8.2f)
                lineTo(13.0f, 16.0f)
                quadTo(13.0f, 17.0f, 12.0f, 17.0f)
                quadTo(11.0f, 17.0f, 11.0f, 16.0f)
                close()
                // Right bar cutout
                moveTo(14.7f, 11.0f)
                quadTo(14.7f, 10.0f, 15.7f, 10.0f)
                quadTo(16.7f, 10.0f, 16.7f, 11.0f)
                lineTo(16.7f, 16.0f)
                quadTo(16.7f, 17.0f, 15.7f, 17.0f)
                quadTo(14.7f, 17.0f, 14.7f, 16.0f)
                close()
            }
        }.build()
    }
}
