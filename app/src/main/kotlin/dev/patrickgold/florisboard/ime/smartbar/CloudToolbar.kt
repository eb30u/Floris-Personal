package dev.patrickgold.florisboard.ime.smartbar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import dev.patrickgold.florisboard.ime.theme.FlorisImeTheme
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.FlorisImeService
import dev.patrickgold.florisboard.ime.keyboard.FlorisImeSizing

@Composable
internal fun CloudToolbar(modifier: Modifier, onMenu: () -> Unit, onClipboard: () -> Unit) {
    val dark = FlorisImeTheme.config.isNightTheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun label(en: String, fa: String) = if (rtl) fa else en
    val ink = if (dark) Color(0xFFE7E7EA) else Color(0xFF202124)
    val height = FlorisImeSizing.smartbarHeight
    val button = Modifier.size(height)
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMenu, modifier = button) {
            Canvas(Modifier.size(20.dp).semantics { contentDescription = label("Tools", "ابزارها") }) {
                val w = size.width
                for (x in 0..1) for (y in 0..1) {
                    drawRoundRect(ink, Offset(x*w*.56f, y*w*.56f), Size(w*.44f, w*.44f), CornerRadius(w*.11f))
                }
            }
        }
        IconButton(onClick = onClipboard, modifier = button) {
            Icon(Icons.Outlined.ContentPaste, label("Clipboard", "حافظهٔ موقت"), Modifier.size(23.dp), ink)
        }
        IconButton(onClick = { FlorisImeService.translator()?.open() }, modifier = button) {
            Icon(Icons.Default.Translate, label("Translate", "ترجمه"), Modifier.size(23.dp), ink)
        }
        IconButton(onClick = { FlorisImeService.launchSettings() }, modifier = button) {
            Icon(Icons.Default.Settings, label("Settings", "تنظیمات"), Modifier.size(23.dp), ink)
        }
        IconButton(onClick = { FlorisImeService.switchToVoiceInputMethod() }, modifier = button) {
            Box(Modifier.size(35.dp).background(if (dark) Color(0xFF46454B) else Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Mic, label("Voice typing", "تایپ صوتی"), Modifier.size(25.dp), ink)
            }
        }
    }
}
