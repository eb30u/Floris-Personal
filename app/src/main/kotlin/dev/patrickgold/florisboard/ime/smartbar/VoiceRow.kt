package dev.patrickgold.florisboard.ime.smartbar

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.patrickgold.florisboard.SpeechInput
import dev.patrickgold.florisboard.SpeechInput.Phase
import dev.patrickgold.florisboard.ime.keyboard.FlorisImeSizing
import dev.patrickgold.florisboard.ime.theme.FlorisImeTheme

@Composable
internal fun VoiceRow(controller: SpeechInput, persian: Boolean) {
    val phase = controller.phase
    val dark = FlorisImeTheme.config.isNightTheme
    val ink = if (dark) Color(0xFFECEEF1) else Color(0xFF202124)
    val bubble = if (dark) Color(0xFF46454B) else Color.White
    val height = FlorisImeSizing.smartbarHeight
    fun label(en: String, fa: String) = if (persian) fa else en
    val message = when (phase) {
        Phase.Permission -> label("Allow microphone", "اجازهٔ میکروفون")
        Phase.Recording -> label("Speak now", "حالا صحبت کنید")
        Phase.Ready -> label("Send recording?", "صدا ارسال شود؟")
        Phase.Sending -> label("Transcribing…", "در حال تبدیل صدا…")
        Phase.Error -> label("Try again", "تلاش دوباره")
        Phase.Idle -> return
    }
    val icon = when (phase) {
        Phase.Permission -> Icons.Default.Settings
        Phase.Ready -> Icons.Default.Check
        Phase.Error -> Icons.Default.Refresh
        else -> Icons.Default.Mic
    }
    Box(Modifier.fillMaxWidth().height(height)
        .background(if (dark) Color(0xFF29292C) else Color(0xFFF0F0F3))) {
        IconButton(onClick = controller::cancel, modifier = Modifier.align(Alignment.CenterStart).size(height)) {
            Icon(Icons.Default.Close, label("Cancel", "لغو"), tint = ink, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.align(Alignment.Center).padding(horizontal = height + 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = ink, fontSize = 18.sp, lineHeight = 21.sp, maxLines = 1)
            if (controller.detail.isNotBlank()) {
                val subtitle = if (phase == Phase.Recording) {
                    label("Tap mic to send", "برای ارسال میکروفون را بزنید") + " · " + controller.detail
                } else controller.detail
                Text(subtitle, color = ink.copy(alpha = .78f), fontSize = 11.sp, lineHeight = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).size(height), contentAlignment = Alignment.Center) {
            if (phase == Phase.Recording) {
                val pulse = rememberInfiniteTransition(label = "listening")
                val strength by pulse.animateFloat(0.15f, 0.65f, infiniteRepeatable(
                    tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "halo")
                Box(Modifier.fillMaxSize().background(Color(0xFF79CCFF).copy(alpha = strength), CircleShape))
            }
            if (phase == Phase.Sending) {
                CircularProgressIndicator(Modifier.size(22.dp), color = ink, strokeWidth = 2.dp)
            } else {
                Box(Modifier.fillMaxSize().clickable(onClick = controller::advance),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize(.85f).background(bubble, CircleShape))
                    Icon(icon, if (phase == Phase.Recording) label("Stop and send", "توقف و ارسال") else message,
                        tint = ink, modifier = Modifier.size(25.dp))
                }
            }
        }
    }
}
