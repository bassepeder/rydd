package app.rydd.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun Icon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Rydd.colors.ink,
    size: Dp = 22.dp,
) {
    Image(
        painter = rememberVectorPainter(icon),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

object RyddIcons {
    val Inbox by lazy {
        icon(
            "M4 13.5L6.2 5.6A1.5 1.5 0 0 1 7.6 4.5H16.4A1.5 1.5 0 0 1 17.8 5.6L20 13.5V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18Z",
            "M4 13.5H8.5L9.8 15.8H14.2L15.5 13.5H20",
        )
    }
    val Today by lazy {
        icon(
            "M12 2.8V4.6M12 19.4V21.2M2.8 12H4.6M19.4 12H21.2M5.5 5.5L6.8 6.8M17.2 17.2L18.5 18.5M5.5 18.5L6.8 17.2M17.2 6.8L18.5 5.5",
            fills = listOf("M16.2 12A4.2 4.2 0 1 1 7.8 12A4.2 4.2 0 1 1 16.2 12Z"),
        )
    }
    val Evening by lazy {
        icon(fills = listOf("M20 14.6A8.2 8.2 0 1 1 9.4 4A6.6 6.6 0 0 0 20 14.6Z"))
    }
    val Upcoming by lazy {
        icon(
            "M5 7A2 2 0 0 1 7 5H17A2 2 0 0 1 19 7V18A2 2 0 0 1 17 20H7A2 2 0 0 1 5 18Z",
            "M5 9.5H19M8.5 3.5V6.5M15.5 3.5V6.5",
            fills = listOf("M9.4 13.4A1.1 1.1 0 1 1 7.2 13.4A1.1 1.1 0 1 1 9.4 13.4Z"),
        )
    }
    val Anytime by lazy {
        icon(
            "M12 3.5L20 7.5L12 11.5L4 7.5Z",
            "M4 12L12 16L20 12",
            "M4 16.5L12 20.5L20 16.5",
        )
    }
    val Someday by lazy {
        icon(
            "M4 5.5H20V9H4Z",
            "M5.5 9V18.5A1.5 1.5 0 0 0 7 20H17A1.5 1.5 0 0 0 18.5 18.5V9",
            "M10 12.5H14",
        )
    }
    val Logbook by lazy {
        icon(
            "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 1 1 20.5 12Z",
            "M8.2 12.3L10.8 14.9L15.9 9.6",
        )
    }
    val Trash by lazy {
        icon(
            "M4.5 6.5H19.5",
            "M9.5 6.5V4.8A0.8 0.8 0 0 1 10.3 4H13.7A0.8 0.8 0 0 1 14.5 4.8V6.5",
            "M6.5 6.5L7.3 18.6A1.5 1.5 0 0 0 8.8 20H15.2A1.5 1.5 0 0 0 16.7 18.6L17.5 6.5",
            "M10.25 10V16.5M13.75 10V16.5",
        )
    }
    val Area by lazy {
        icon(
            "M12 3.5L19.5 7.5V16.5L12 20.5L4.5 16.5V7.5Z",
            "M4.5 7.5L12 11.5L19.5 7.5M12 11.5V20.5",
        )
    }
    val Project by lazy {
        icon(
            "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 1 1 20.5 12Z",
            fills = listOf("M12 6.5A5.5 5.5 0 0 1 17.5 12H12Z"),
        )
    }
    val Tag by lazy {
        icon(
            "M3.9 11.1L11.1 3.9A1.4 1.4 0 0 1 12.1 3.5H19A1.5 1.5 0 0 1 20.5 5V11.9A1.4 1.4 0 0 1 20.1 12.9L12.9 20.1A1.5 1.5 0 0 1 10.8 20.1L3.9 13.2A1.5 1.5 0 0 1 3.9 11.1Z",
            fills = listOf("M17.7 7.5A1.2 1.2 0 1 1 15.3 7.5A1.2 1.2 0 1 1 17.7 7.5Z"),
        )
    }
    val Checklist by lazy {
        icon(
            "M10.5 7H20M10.5 12H20M10.5 17H20",
            "M3.8 7L5 8.2L7.2 5.8M3.8 12L5 13.2L7.2 10.8M3.8 17L5 18.2L7.2 15.8",
        )
    }
    val Notes by lazy { icon("M5 6.5H19M5 10.5H19M5 14.5H19M5 18.5H13") }
    val Deadline by lazy { icon("M6 21V4", "M6 4.5H17.2L15 8.25L17.2 12H6") }
    val DeadlineFilled by lazy {
        icon("M6 21V4", fills = listOf("M6 4H17.6Q18.4 4 18 4.7L15.9 8.25L18 11.8Q18.4 12.5 17.6 12.5H6Z"))
    }
    val Reminder by lazy {
        icon(
            "M5 17.5L6.5 16V11A5.5 5.5 0 0 1 17.5 11V16L19 17.5Z",
            "M10 20.3A2.2 2.2 0 0 0 14 20.3",
        )
    }
    val Repeat by lazy {
        icon(
            "M16.5 3.5L19.5 6.5L16.5 9.5",
            "M19.5 6.5H8.5A4.5 4.5 0 0 0 4 11V11.5",
            "M7.5 20.5L4.5 17.5L7.5 14.5",
            "M4.5 17.5H15.5A4.5 4.5 0 0 0 20 13V12.5",
        )
    }
    val Search by lazy { icon("M17 10.5A6.5 6.5 0 1 1 4 10.5A6.5 6.5 0 1 1 17 10.5Z", "M15.3 15.3L20 20") }
    val Settings by lazy {
        icon(
            "M4 8H12.5M16.5 8H20M4 16H7.5M11.5 16H20",
            "M16.5 8A2 2 0 1 1 12.5 8A2 2 0 1 1 16.5 8Z",
            "M11.5 16A2 2 0 1 1 7.5 16A2 2 0 1 1 11.5 16Z",
        )
    }
    val Plus by lazy { icon("M12 5V19M5 12H19") }
    val Close by lazy { icon("M6.5 6.5L17.5 17.5M17.5 6.5L6.5 17.5") }
    val More by lazy {
        icon(
            fills = listOf(
                "M7.6 12A1.6 1.6 0 1 1 4.4 12A1.6 1.6 0 1 1 7.6 12Z",
                "M13.6 12A1.6 1.6 0 1 1 10.4 12A1.6 1.6 0 1 1 13.6 12Z",
                "M19.6 12A1.6 1.6 0 1 1 16.4 12A1.6 1.6 0 1 1 19.6 12Z",
            ),
        )
    }
    val Move by lazy { icon("M4 12H15M11 8L15 12L11 16", "M19.5 5V19") }
    val Back by lazy { icon("M15 5L8 12L15 19") }
    val Chevron by lazy { icon("M9.5 6L15.5 12L9.5 18") }
    val Check by lazy { icon("M5 12.5L10 17.5L19 7") }
    val Heading by lazy { icon("M4.5 7H19.5", "M4.5 12H14M4.5 17H17") }
    val Duplicate by lazy {
        icon(
            "M9 10.5A1.5 1.5 0 0 1 10.5 9H18.5A1.5 1.5 0 0 1 20 10.5V18.5A1.5 1.5 0 0 1 18.5 20H10.5A1.5 1.5 0 0 1 9 18.5Z",
            "M15 9V5.5A1.5 1.5 0 0 0 13.5 4H5.5A1.5 1.5 0 0 0 4 5.5V13.5A1.5 1.5 0 0 0 5.5 15H9",
        )
    }
    val Share by lazy {
        icon("M12 4V15M8 8L12 4L16 8", "M6 12V18.5A1.5 1.5 0 0 0 7.5 20H16.5A1.5 1.5 0 0 0 18 18.5V12")
    }
    val Undo by lazy { icon("M9 6.5L5 10.5L9 14.5", "M5 10.5H14A5 5 0 0 1 14 20.5H11") }
}

private fun icon(vararg strokes: String, fills: List<String> = emptyList()): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            for (path in fills) {
                addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
            }
            for (path in strokes) {
                addPath(
                    pathData = addPathNodes(path),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }
        .build()

@ThemePreviews
@Composable
private fun ListIconsPreview() {
    PreviewSurface {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(RyddIcons.Inbox, tint = Rydd.colors.accent)
            Icon(RyddIcons.Today, tint = Rydd.colors.today)
            Icon(RyddIcons.Evening, tint = Rydd.colors.evening)
            Icon(RyddIcons.Upcoming, tint = Rydd.colors.upcoming)
            Icon(RyddIcons.Anytime, tint = Rydd.colors.anytime)
            Icon(RyddIcons.Someday, tint = Rydd.colors.someday)
            Icon(RyddIcons.Logbook, tint = Rydd.colors.logbook)
            Icon(RyddIcons.Trash, tint = Rydd.colors.trash)
        }
    }
}
