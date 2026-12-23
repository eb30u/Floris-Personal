package dev.patrickgold.florisboard.ime.smartbar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import dev.patrickgold.florisboard.InlineTranslation
import dev.patrickgold.florisboard.ime.keyboard.FlorisImeSizing
import dev.patrickgold.florisboard.ime.theme.FlorisImeTheme

private val languages = linkedMapOf("Auto" to "خودکار", "English" to "انگلیسی", "Persian" to "فارسی",
    "Arabic" to "عربی", "Turkish" to "ترکی", "French" to "فرانسوی", "German" to "آلمانی",
    "Spanish" to "اسپانیایی", "Russian" to "روسی", "Italian" to "ایتالیایی", "Chinese" to "چینی",
    "Japanese" to "ژاپنی", "Korean" to "کره‌ای", "Hindi" to "هندی", "Urdu" to "اردو",
    "Portuguese" to "پرتغالی", "Dutch" to "هلندی", "Kurdish" to "کردی", "Pashto" to "پشتو")

@Composable
internal fun TranslationPanel(state: InlineTranslation, fa: Boolean) {
    fun tr(en: String, ir: String) = if (fa) ir else en
    val dark = FlorisImeTheme.config.isNightTheme
    val ink = if (dark) Color(0xFFE7E7EA) else Color(0xFF202124)
    val bg = if (dark) Color(0xFF29292C) else Color(0xFFF0F0F3)
    val surface = if (dark) Color(0xFF46454B) else Color.White
    val accent = if (dark) Color(0xFFB7D3FF) else Color(0xFF15549B)
    val height = FlorisImeSizing.smartbarHeight
    var picking by remember { mutableStateOf<Boolean?>(null) }
    @Composable
    fun RowScope.picker(first: Boolean) {
        val current = if (first) state.source else state.target
        Box(Modifier.weight(1f).fillMaxHeight().clickable { picking = if (picking == first) null else first }, contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(current, languages.getValue(current)), color = ink, fontSize = 14.sp, maxLines = 1)
                Icon(Icons.Default.ArrowDropDown, null, tint = ink, modifier = Modifier.size(18.dp))
            }
        }
    }
    Column(Modifier.fillMaxWidth().height(height * 3).background(bg).padding(horizontal = 6.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = state::close, modifier = Modifier.size(height)) {
                Icon(Icons.Default.Close, tr("Close", "بستن"), tint = ink)
            }
            picker(true)
            IconButton(onClick = state::swap, modifier = Modifier.size(height)) {
                Icon(Icons.Default.SwapHoriz, tr("Swap", "جابه‌جایی"), tint = accent)
            }
            picker(false)
            IconButton(onClick = state::settings, modifier = Modifier.size(height)) {
                Icon(Icons.Default.Settings, tr("API settings", "تنظیمات API"), tint = ink)
            }
        }
        val first = picking
        if (first != null) {
            Column(Modifier.fillMaxWidth().weight(2f).background(surface, RoundedCornerShape(12.dp))
                .verticalScroll(rememberScrollState())) {
                val options = languages.keys.filter { first || it != "Auto" }
                for (group in options.chunked(3)) {
                    Row(Modifier.fillMaxWidth().height(height)) {
                        for (en in group) {
                            val selected = en == if (first) state.source else state.target
                            Box(Modifier.weight(1f).fillMaxHeight().clickable {
                                picking = null
                                if (first) state.languages(en, if (en == state.target) {
                                    if (en == "English") "Persian" else "English"
                                } else state.target)
                                else state.languages(if (en == state.source) "Auto" else state.source, en)
                            }, contentAlignment = Alignment.Center) {
                                Text(tr(en, languages.getValue(en)), color = if (selected) accent else ink, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth().weight(1f).background(surface, RoundedCornerShape(12.dp)),
            verticalAlignment = Alignment.CenterVertically) {
            val scroll = rememberScrollState()
            LaunchedEffect(state.draft) { scroll.scrollTo(scroll.maxValue) }
            Text(state.draft.ifBlank { tr("Type to translate", "متن ترجمه را تایپ کنید") },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp).verticalScroll(scroll),
                color = if (state.draft.isBlank()) ink.copy(alpha = .65f) else ink, fontSize = 16.sp, lineHeight = 20.sp)
            if (state.draft.isNotEmpty()) IconButton(onClick = state::clear, modifier = Modifier.size(height)) {
                Icon(Icons.Default.Clear, tr("Clear", "پاک کردن"), tint = ink, modifier = Modifier.size(18.dp))
            }
            if (state.host.isNotEmpty()) TextButton(onClick = { state.translate() },
                enabled = !state.busy && state.draft.isNotBlank(), contentPadding = PaddingValues(horizontal = 10.dp)) {
                Text(tr("Translate", "ترجمه"), color = accent)
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            when {
                state.host.isEmpty() -> TextButton(onClick = state::settings, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Set up a translation model and API key", "تنظیم مدل ترجمه و کلید API"), color = accent)
                }
                state.result.isNotEmpty() -> {
                    Text(state.result, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        .verticalScroll(rememberScrollState()), color = ink, fontSize = 15.sp, lineHeight = 19.sp)
                    TextButton(onClick = state::insert) { Text(tr("Insert", "درج"), color = accent) }
                }
                else -> {
                    if (state.busy) CircularProgressIndicator(Modifier.padding(8.dp).size(18.dp), color = accent, strokeWidth = 2.dp)
                    Text(state.error.ifEmpty { state.host }, Modifier.weight(1f).padding(horizontal = 6.dp),
                        color = ink, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (state.live) tr("Live ✓", "خودکار ✓") else tr("Live off", "ترجمهٔ خودکار خاموش"),
                        Modifier.clickable(onClick = state::toggleLive).padding(8.dp), color = accent, fontSize = 13.sp)
                }
            }
        }
    }
}
