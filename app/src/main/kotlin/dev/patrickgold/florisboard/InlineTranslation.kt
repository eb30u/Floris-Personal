package dev.patrickgold.florisboard

import android.view.inputmethod.InputConnection
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import dev.patrickgold.florisboard.ime.keyboard.KeyData
import dev.patrickgold.florisboard.ime.text.key.KeyCode
import dev.patrickgold.florisboard.ime.text.key.KeyType
import kotlinx.coroutines.*
import java.net.URI

internal class InlineTranslation(private val ime: FlorisImeService, private val voice: SpeechInput) {
    var visible by mutableStateOf(false)
        private set
    var draft by mutableStateOf("")
        private set
    var result by mutableStateOf("")
        private set
    var source by mutableStateOf("Auto")
        private set
    var target by mutableStateOf("English")
        private set
    var error by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var live by mutableStateOf(false)
        private set
    private var editor: InputConnection? = null
    private var account: SpeechProfile? = null
    val host get() = account?.let { URI(it.url).host }.orEmpty()
    private var request: SpeechRequest? = null
    private var job: Job? = null

    fun open() {
        if (voice.blocked()) {
            Toast.makeText(ime, R.string.stt_blocked, Toast.LENGTH_SHORT).show()
            return
        }
        close()
        editor = ime.currentInputConnection ?: return
        editor?.finishComposingText()
        val selection = editor?.getSelectedText(0)?.toString().orEmpty()
        draft = selection.takeIf { it.length <= 4000 }.orEmpty()
        source = "Auto"
        target = if (ime.speechLocale.startsWith("fa")) "English" else "Persian"
        account = runCatching { SpeechProfiles(ime).run { get(active) } }.getOrNull()
            ?.takeIf { it.translation.isNotBlank() }
        visible = true
    }

    private fun stop() {
        job?.cancel()
        job = null
        request?.let { client -> ime.lifecycleScope.launch(Dispatchers.IO) { client.cancel() } }
        request = null
        busy = false
        error = ""
        result = ""
    }

    fun close() {
        visible = false
        stop()
        editor = null
        account = null
        draft = ""
        live = false
    }

    fun settings() {
        close()
        voice.settings()
    }

    fun languages(from: String, to: String) {
        if (from == to) return
        source = from
        target = to
        changed()
    }

    fun swap() = languages(target, if (source != "Auto") source else
        if (target == "Persian") "English" else "Persian")

    fun toggleLive() {
        live = !live
        if (live) changed() else if (busy) stop()
    }

    fun clear() {
        draft = ""
        stop()
    }

    fun append(text: String) {
        if (draft.length + text.length > 4000) return
        draft += text
        changed()
    }

    private fun changed() {
        stop()
        if (live && draft.isNotBlank()) translate(true)
    }

    fun consume(data: KeyData): Boolean {
        if (!visible) return false
        when (data.code) {
            KeyCode.ENTER -> if (result.isNotEmpty()) insert() else translate()
            KeyCode.DELETE, KeyCode.DELETE_WORD -> {
                if (draft.isNotEmpty()) {
                    draft = if (data.code == KeyCode.DELETE_WORD) draft.trimEnd().substringBeforeLast(' ', "")
                        else draft.substring(0, draft.offsetByCodePoints(draft.length, -1))
                    changed()
                }
            }
            KeyCode.SPACE, KeyCode.CJK_SPACE -> append(" ")
            KeyCode.SHIFT, KeyCode.CAPS_LOCK, KeyCode.LANGUAGE_SWITCH, KeyCode.VIEW_SYMBOLS,
            KeyCode.VIEW_SYMBOLS2, KeyCode.VIEW_CHARACTERS, KeyCode.VIEW_NUMERIC,
            KeyCode.VIEW_NUMERIC_ADVANCED, KeyCode.SYSTEM_INPUT_METHOD_PICKER -> return false
            else -> if (data.type == KeyType.CHARACTER || data.type == KeyType.NUMERIC) {
                append(data.asString(isForDisplay = false))
            }
        }
        return true
    }

    private fun valid() = visible && !voice.blocked() && editor != null && editor === ime.currentInputConnection

    fun translate(debounce: Boolean = false) {
        val profile = account ?: return settings()
        if (!valid() || draft.isBlank()) return
        stop()
        val text = draft
        val from = if (source == "Auto") "the automatically detected language" else source
        val to = target
        val client = SpeechRequest()
        request = client
        busy = true
        job = ime.lifecycleScope.launch {
            try {
                if (debounce) delay(950)
                if (!valid()) return@launch
                val translated = withContext(Dispatchers.IO) { client.translate(profile, text, from, to) }
                if (valid() && request === client) result = translated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request === client) error = if (e is SpeechRequest.HttpError) "HTTP " + e.status else "API"
            } finally {
                if (request === client) {
                    busy = false
                    request = null
                }
            }
        }
    }

    fun insert() {
        if (valid() && result.isNotEmpty() && editor?.commitText(result, 1) == true) close()
    }
}
