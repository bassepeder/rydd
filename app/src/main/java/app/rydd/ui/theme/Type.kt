package app.rydd.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.rydd.R
import kotlin.math.exp

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val centered = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

// Inter's dynamic metrics (rsms.me/inter/dynmetrics): a little tighter the bigger the text.
private fun tracking(size: Float) = -0.0223 + 0.185 * exp(-0.1745 * size)

private fun style(size: Float, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = Inter,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking(size).em,
    lineHeightStyle = centered,
)

@Immutable
data class RyddType(
    val largeTitle: TextStyle = style(27f, 34, FontWeight.Bold),
    val title: TextStyle = style(16.5f, 22, FontWeight.Medium),
    val body: TextStyle = style(15.5f, 22, FontWeight.Normal),
    val bodyStrong: TextStyle = style(15.5f, 22, FontWeight.Medium),
    val section: TextStyle = style(14.5f, 20, FontWeight.Bold),
    val notes: TextStyle = style(14.5f, 21, FontWeight.Normal),
    val secondary: TextStyle = style(12.5f, 18, FontWeight.Normal),
    val caption: TextStyle = style(11.5f, 16, FontWeight.Medium),
    val dayNumber: TextStyle = style(25f, 30, FontWeight.Bold),
)
