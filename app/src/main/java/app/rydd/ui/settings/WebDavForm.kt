package app.rydd.ui.settings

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.rydd.R
import app.rydd.sync.SyncError
import app.rydd.ui.components.Text
import app.rydd.ui.theme.PreviewSurface
import app.rydd.ui.theme.Rydd
import app.rydd.ui.theme.ThemePreviews
import kotlinx.coroutines.launch

@Composable
fun WebDavForm(onConnect: suspend (url: String, user: String, password: String) -> SyncError?, onCancel: () -> Unit) {
    val colors = Rydd.colors
    val shape = RoundedCornerShape(18.dp)
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<SyncError?>(null) }
    val ready = url.isNotBlank() && user.isNotBlank() && password.isNotEmpty() && !busy

    Column(
        Modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.webdav_title), style = Rydd.type.bodyStrong)
        Field(url, { url = it }, stringResource(R.string.webdav_url), KeyboardType.Uri)
        Field(user, { user = it }, stringResource(R.string.webdav_user), KeyboardType.Email)
        Field(password, { password = it }, stringResource(R.string.webdav_password), KeyboardType.Password, secret = true)
        Text(stringResource(R.string.webdav_hint), style = Rydd.type.secondary, color = colors.inkTertiary)
        error?.let { Text(stringResource(syncErrorText(it)), style = Rydd.type.secondary, color = colors.deadline) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(stringResource(R.string.action_cancel), colors.sunken, colors.ink, enabled = true, onCancel, Modifier.weight(1f))
            Button(
                stringResource(if (busy) R.string.webdav_connecting else R.string.webdav_connect),
                colors.accent,
                colors.onAccent,
                enabled = ready,
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        error = onConnect(url.trim(), user.trim(), password)
                        busy = false
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

fun syncErrorText(error: SyncError) = when (error) {
    SyncError.FOLDER -> R.string.sync_error_folder
    SyncError.NETWORK -> R.string.sync_error_network
    SyncError.LOGIN -> R.string.sync_error_login
    SyncError.SERVER -> R.string.sync_error_server
    SyncError.FILE -> R.string.sync_error_file
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String, type: KeyboardType, secret: Boolean = false) {
    val colors = Rydd.colors
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = Rydd.type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(colors.sunken).padding(horizontal = 12.dp, vertical = 11.dp)) {
                if (value.isEmpty()) Text(placeholder, color = colors.inkTertiary)
                inner()
            }
        },
    )
}

@Composable
private fun Button(label: String, background: Color, ink: Color, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) background else Rydd.colors.sunken)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = Rydd.type.bodyStrong, color = if (enabled) ink else Rydd.colors.inkTertiary)
    }
}

@ThemePreviews
@Composable
private fun WebDavFormPreview() {
    PreviewSurface {
        Box(Modifier.padding(24.dp)) {
            WebDavForm(onConnect = { _, _, _ -> null }, onCancel = {})
        }
    }
}
