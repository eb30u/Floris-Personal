package dev.patrickgold.florisboard

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.florisboard.lib.compose.stringRes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.lib.compose.FlorisScreen
import dev.patrickgold.jetpref.datastore.ui.Preference
import dev.patrickgold.jetpref.datastore.ui.PreferenceGroup
import java.net.URI

@Composable
fun SpeechSettingsScreen() = FlorisScreen {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val profiles = remember(version) { runCatching { SpeechProfiles(context) }.getOrNull() }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var submit by remember { mutableIntStateOf(0) }
    var remove by remember { mutableStateOf<String?>(null) }
    var permission by remember { mutableStateOf(
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    ) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }
    val savedText = stringRes(R.string.stt_saved)
    val storageError = stringRes(R.string.stt_storage)
    fun notify(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun update(active: String, profile: SpeechProfile? = null, delete: String? = null) {
        try {
            checkNotNull(profiles).save(active, profile, delete)
            editing = null
            version++
            if (profile != null) {
                notify(savedText)
                if (!permission) request.launch(Manifest.permission.RECORD_AUDIO)
            }
        } catch (_: Exception) {
            notify(storageError)
        }
    }
    title = stringRes(when (editing) {
        null -> R.string.stt_title
        "" -> R.string.stt_add
        else -> R.string.stt_edit
    })
    previewFieldVisible = editing == null
    iconSpaceReserved = false
    if (editing != null) {
        actions {
            TextButton(onClick = { submit++ }) { Text(stringRes(R.string.action__save)) }
        }
        BackHandler { editing = null }
        navigationIcon {
            IconButton(onClick = { editing = null }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringRes(android.R.string.cancel))
            }
        }
    } else {
        actions { }
        val nav = dev.patrickgold.florisboard.app.LocalNavController.current
        navigationIcon {
            IconButton(onClick = { nav.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringRes(android.R.string.cancel))
            }
        }
    }
    content {
        if (profiles == null) {
            Text(stringRes(R.string.stt_storage), Modifier.padding(16.dp))
        } else if (editing != null) {
            key(editing) {
                ProfileForm(profiles, profiles.get(editing.orEmpty()), submit,
                    onSave = { update(it.name, it, editing?.takeIf { name -> name.isNotEmpty() }) },
                    onDelete = { remove = editing },
                    onCancel = { editing = null })
            }
        } else {
            PreferenceGroup(title = stringRes(R.string.stt_profiles)) {
                for (name in listOf("") + profiles.names) {
                    val item = profiles.get(name)
                    val active = profiles.active == name
                    val subtitle = item?.let { it.model + " · " + URI(it.url).host + " · " + it.keys.size + " API" }
                    Row(Modifier.fillMaxWidth().clickable { update(name) }.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = active, onClick = { update(name) })
                        Column(Modifier.weight(1f)) {
                            Text(item?.name ?: stringRes(R.string.stt_external), style = MaterialTheme.typography.bodyLarge)
                            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
                            if (active) Text(stringRes(R.string.stt_active), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        if (item != null) IconButton(onClick = { editing = name }) {
                            Icon(Icons.Default.Edit, stringRes(R.string.stt_edit))
                        }
                    }
                }
                Preference(icon = Icons.Default.Add, title = stringRes(R.string.stt_add),
                    summary = stringRes(R.string.stt_setup), onClick = { editing = "" })
            }
            Preference(icon = Icons.Default.Mic,
                title = stringRes(if (permission) R.string.stt_ready else R.string.stt_permission),
                summary = stringRes(R.string.stt_hint),
                onClick = { if (!permission) request.launch(Manifest.permission.RECORD_AUDIO) })
            Text(stringRes(R.string.stt_notice), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    remove?.let { name ->
        AlertDialog(onDismissRequest = { remove = null }, title = { Text(name) },
            text = { Text(stringRes(R.string.stt_delete_question)) },
            confirmButton = {
                TextButton(onClick = {
                    remove = null
                    update(profiles?.active?.takeUnless { it == name }.orEmpty(), delete = name)
                }) { Text(stringRes(R.string.stt_delete)) }
            },
            dismissButton = { TextButton(onClick = { remove = null }) { Text(stringRes(android.R.string.cancel)) } })
    }
}

@Composable
private fun ProfileForm(profiles: SpeechProfiles, old: SpeechProfile?, submit: Int, onSave: (SpeechProfile) -> Unit,
                        onDelete: () -> Unit, onCancel: () -> Unit) {
    val window = (LocalContext.current as Activity).window
    DisposableEffect(window) {
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        val wasSecure = (window.attributes.flags and flag) != 0
        window.addFlags(flag)
        onDispose { if (!wasSecure) window.clearFlags(flag) }
    }
    val fa = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "fa"
    fun tr(en: String, ir: String) = if (fa) ir else en
    var google by rememberSaveable { mutableStateOf(old?.gemini ?: true) }
    var name by rememberSaveable { mutableStateOf(old?.name ?: if ("Google Gemini" in profiles.names) "" else "Google Gemini") }
    var url by rememberSaveable { mutableStateOf(old?.url ?: GOOGLE_BASE) }
    var model by rememberSaveable { mutableStateOf(old?.model ?: TRANSCRIBE) }
    var translate by rememberSaveable { mutableStateOf(old?.translation ?: FLASH) }
    val saved = old != null && old.url == url.trim() && old.gemini == google
    // Only store references to saved slots in UI state. New secrets never enter savedInstanceState.
    val slots = remember(url.trim(), google) {
        mutableStateListOf<Pair<Int?, String>>().apply {
            if (saved) old!!.keys.indices.forEach { add(it to "") } else add(null to "")
        }
    }
    val keys = slots.map { (index, value) ->
        value.trim().ifEmpty { if (saved && index != null) old!!.keys[index] else "" }
    }
    var submitted by remember { mutableStateOf(false) }
    val profile = SpeechProfile(name.trim(), url.trim(), model.trim(), keys.joinToString("\n"), google, translate.trim())
    val duplicate = profile.name != old?.name && profile.name in profiles.names
    val goodUrl = runCatching { SpeechProfile("x", profile.url, "x", "x").endpoint() }.isSuccess
    val valid = !duplicate && keys.distinct().size == keys.size && keys.all { it.isNotBlank() } &&
        runCatching { profile.endpoint(); if (translate.isNotBlank()) profile.endpoint(true) }.isSuccess
    var lastSubmit by remember { mutableIntStateOf(submit) }
    LaunchedEffect(submit) {
        if (submit != lastSubmit) {
            lastSubmit = submit
            submitted = true
            if (valid) onSave(profile)
        }
    }
    @Composable
    fun field(label: String, value: String, hint: String, type: KeyboardType, error: Int?, change: (String) -> Unit) {
        val hidden = type == KeyboardType.Password
        OutlinedTextField(value, change, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(label) },
            textStyle = TextStyle(textDirection = if (type == KeyboardType.Text) TextDirection.Content else TextDirection.Ltr),
            keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false),
            visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
            isError = submitted && error != null,
            supportingText = { Text(if (submitted && error != null) stringRes(error) else hint) })
    }
    Column(Modifier.fillMaxWidth().padding(16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringRes(R.string.stt_setup), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (preset in listOf(true, false)) {
                FilterChip(selected = google == preset, onClick = {
                    if (google != preset) {
                        google = preset
                        url = if (preset) GOOGLE_BASE else ""
                        model = if (preset) TRANSCRIBE else "whisper-1"
                        translate = if (preset) FLASH else ""
                        if (old == null && (name == "Google Gemini" || name.isBlank())) {
                            name = if (preset) "Google Gemini" else ""
                        }
                        submitted = false
                    }
                }, label = { Text(if (preset) "Google Gemini" else tr("OpenAI compatible", "سازگار با OpenAI")) })
            }
        }
        field(stringRes(R.string.stt_name), name, stringRes(R.string.stt_name_hint), KeyboardType.Text,
            when { duplicate -> R.string.stt_duplicate; name.isBlank() -> R.string.stt_required; else -> null }) { name = it }
        field(if (google) "Base URL" else stringRes(R.string.stt_url), url,
            if (google) GOOGLE_BASE else "https://example.com/v1", KeyboardType.Uri,
            if (goodUrl) null else R.string.stt_url_error) { url = it }
        if (google) {
            var menu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Choose speech model", "انتخاب مدل گفتار"))
                    Icon(Icons.Default.ArrowDropDown, null)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    for ((id, label) in listOf(TRANSCRIBE to "Gemini Transcribe 1", FLASH to "Gemini 3.6 Flash",
                        FLASH35 to "Gemini 3.5 Flash → 3.6")) {
                        DropdownMenuItem(text = { Text(label) }, onClick = { model = id; menu = false })
                    }
                }
            }
        }
        field(tr("Speech model", "مدل گفتار"), model, stringRes(R.string.stt_model_hint), KeyboardType.Ascii,
            if (model.isBlank()) R.string.stt_required else null) { model = it }
        field(tr("Translation model", "مدل ترجمه"), translate,
            tr("Optional · same server and keys", "اختیاری · از همین سرور و کلیدها استفاده می‌کند"),
            KeyboardType.Ascii, null) { translate = it }
        Text(tr("API keys · round robin · up to 20", "کلیدهای API · استفادهٔ چرخشی تا ۲۰ کلید"),
            style = MaterialTheme.typography.titleMedium)
        Text(tr("On HTTP 429 the next key is tried. Changing server clears unsaved keys.",
            "در خطای ۴۲۹ کلید بعدی امتحان می‌شود. با تغییر سرور کلیدهای ذخیره‌نشده پاک می‌شوند."),
            style = MaterialTheme.typography.bodySmall)
        slots.forEachIndexed { i, slot ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    field(stringRes(R.string.stt_key) + " " + (i+1), slot.second,
                        if (slot.first != null) stringRes(R.string.stt_saved_key) else "",
                        KeyboardType.Password, if (keys[i].isBlank()) R.string.stt_required else null) {
                            slots[i] = slot.first to it
                        }
                }
                if (slots.size > 1) IconButton(onClick = { slots.removeAt(i) }) {
                    Icon(Icons.Default.RemoveCircleOutline, tr("Remove key", "حذف کلید"))
                }
            }
        }
        if (slots.size < 20) OutlinedButton(onClick = { slots.add(null to "") }) {
            Icon(Icons.Default.Add, null)
            Text(tr("Add API key", "افزودن کلید API"))
        }
        if (submitted && keys.distinct().size < keys.size) {
            Text(tr("Duplicate key", "کلید تکراری است"), color = MaterialTheme.colorScheme.error)
        }
        if (submitted && !valid) Text(stringRes(R.string.stt_invalid), color = MaterialTheme.colorScheme.error)
        Button(onClick = { submitted = true; if (valid) onSave(profile) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringRes(R.string.stt_save))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text(stringRes(android.R.string.cancel)) }
            if (old != null) TextButton(onClick = onDelete) {
                Text(stringRes(R.string.stt_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
