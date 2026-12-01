package app.rydd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews

@Composable
fun Confirm(
    message: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    destructive: Boolean = true,
) {
    val colors = Rydd.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .padding(20.dp),
    ) {
        Text(message, style = Rydd.type.body)
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(cancel, colors.sunken, colors.ink, onCancel, Modifier.weight(1f))
            Button(confirm, if (destructive) colors.deadline else colors.accent, colors.onAccent, onConfirm, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Button(
    label: String,
    background: Color,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Rydd.type.bodyStrong, color = ink)
    }
}

@ThemePreviews
@Composable
private fun ConfirmPreview() {
    PreviewSurface {
        Box(Modifier.padding(24.dp)) {
            Confirm(
                message = "Delete 3 to-dos for good?",
                confirm = "Delete",
                cancel = "Cancel",
                onConfirm = {},
                onCancel = {},
            )
        }
    }
}
