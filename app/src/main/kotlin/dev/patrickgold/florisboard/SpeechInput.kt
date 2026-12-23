package dev.patrickgold.florisboard

import android.Manifest
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.UserManager
import android.text.InputType
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.io.File
import java.io.RandomAccessFile
import java.net.URI

internal class SpeechInput(private val ime: FlorisImeService) {
    private val timer = android.os.Handler(android.os.Looper.getMainLooper())
    enum class Phase { Idle, Permission, Recording, Ready, Sending, Error }
    var phase by mutableStateOf(Phase.Idle)
        private set
    var detail by mutableStateOf("")
        private set
    private var profile: SpeechProfile? = null
    private var recognizer: SpeechRecognizer? = null
    private var generation = 0
    private var editor: android.view.inputmethod.InputConnection? = null
    private var recorder: MediaRecorder? = null
    private var audio: RandomAccessFile? = null
    private var job: Job? = null
    private var request: SpeechRequest? = null

    private fun warn(id: Int, extra: String = "") {
        Toast.makeText(ime, ime.getString(id) + extra, Toast.LENGTH_LONG).show()
    }

    internal fun blocked(): Boolean {
        val type = ime.currentInputEditorInfo?.inputType ?: return true
        val variation = type and InputType.TYPE_MASK_VARIATION
        return ime.speechPrivateMode ||
            when (type and InputType.TYPE_MASK_CLASS) {
                InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
                InputType.TYPE_CLASS_TEXT -> variation in listOf(InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
                else -> false
            }
    }

    fun open(): Boolean {
        if (phase != Phase.Idle) {
            advance()
            return true
        }
        if (blocked() || ime.getSystemService(UserManager::class.java)?.isUserUnlocked != true) {
            warn(R.string.stt_blocked)
            return true
        }
        if (ime.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            phase = Phase.Permission
            return true
        }
        val profiles = runCatching { SpeechProfiles(ime) }.getOrElse {
            warn(R.string.stt_storage)
            return true
        }
        editor = ime.currentInputConnection ?: return true
        val account = profiles.get(profiles.active)
        profile = account
        try {
            phase = Phase.Recording
            if (account == null) {
                startAndroid()
            } else {
                detail = URI(account.url).host
                start()
            }
        } catch (_: Exception) {
            fail()
        }
        return true
    }

    internal fun settings() {
        cancel()
        ime.startActivity(Intent(ime, dev.patrickgold.florisboard.app.FlorisAppActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setData(android.net.Uri.parse("ui://florisboard/settings/speech"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun advance() {
        when (phase) {
            Phase.Permission -> settings()
            Phase.Error -> { cancel(); open() }
            Phase.Recording, Phase.Ready -> {
                if (blocked() || editor !== ime.currentInputConnection) {
                    cancel()
                    return
                }
                try {
                    phase = Phase.Sending
                    timer.removeCallbacksAndMessages(null)
                    val account = profile
                    if (account == null) {
                        recognizer?.stopListening()
                        timer.postDelayed({ fail() }, 15000L)
                        return
                    }
                    recorder?.stop()
                    recorder?.release()
                    recorder = null
                    val file = checkNotNull(audio)
                    file.seek(0)
                    val bytes = ByteArray(file.length().toInt())
                    file.readFully(bytes)
                    file.close()
                    audio = null
                    send(account, bytes)
                } catch (_: Exception) {
                    fail()
                }
            }
            else -> Unit
        }
    }

    private fun commit(text: String) {
        val target = editor
        if (target != null && target === ime.currentInputConnection && !blocked()) {
            target.finishComposingText()
            if (!target.commitText(text, 1)) warn(R.string.stt_failed)
        }
    }

    private fun fail(reason: String = "") {
        cancel()
        detail = reason
        phase = Phase.Error
        timer.postDelayed({ cancel() }, 4500L)
    }

    private fun startAndroid() {
        if (!SpeechRecognizer.isRecognitionAvailable(ime)) {
            fail("Android")
            return
        }
        val session = generation
        val speech = SpeechRecognizer.createSpeechRecognizer(ime)
        recognizer = speech
        speech.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onEndOfSpeech() {
                if (session == generation) phase = Phase.Sending
            }
            override fun onError(error: Int) {
                if (session == generation) fail("Android · " + error)
            }
            override fun onResults(results: Bundle?) {
                if (session != generation) return
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (text.isNullOrBlank()) fail() else {
                    commit(text)
                    cancel()
                }
            }
        })
        speech.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, ime.speechLocale)
        })
        timer.postDelayed({ cancel() }, 120000L)
    }

    @Suppress("DEPRECATION")
    private fun start() {
        val path = File.createTempFile("voice", ".m4a", ime.cacheDir)
        val file = RandomAccessFile(path, "rw")
        audio = file
        // Keep only the open descriptor, including if the IME process dies.
        check(path.delete())
        val mic = MediaRecorder()
        recorder = mic
        mic.setAudioSource(MediaRecorder.AudioSource.MIC)
        mic.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mic.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mic.setAudioSamplingRate(44100)
        mic.setAudioEncodingBitRate(64000)
        mic.setOutputFile(file.fd)
        mic.setMaxDuration(125000)
        mic.setOnInfoListener { source, what, _ ->
            if (source === recorder && what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                cancel()
                warn(R.string.stt_mic)
            }
        }
        mic.setOnErrorListener { source, _, _ ->
            if (source === recorder) {
                cancel()
                warn(R.string.stt_mic)
            }
        }
        mic.prepare()
        mic.start()
        timer.postDelayed({
            if (recorder === mic) {
                try {
                    mic.stop()
                    mic.release()
                    recorder = null
                    phase = Phase.Ready
                } catch (_: Exception) {
                    cancel()
                    warn(R.string.stt_mic)
                }
            }
        }, 120000L)
    }

    private fun send(profile: SpeechProfile, bytes: ByteArray) {
        val client = SpeechRequest()
        val session = generation
        request = client
        job = ime.lifecycleScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { client.transcribe(profile, bytes) }
                if (generation == session) {
                    commit(text)
                    this@SpeechInput.cancel()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == session) fail(if (e is SpeechRequest.HttpError) "HTTP " + e.status else "")
            }
        }
    }

    fun cancel() {
        timer.removeCallbacksAndMessages(null)
        generation++
        phase = Phase.Idle
        detail = ""
        profile = null
        editor = null
        recognizer?.destroy()
        recognizer = null
        job?.cancel()
        job = null
        request?.let { client -> ime.lifecycleScope.launch(Dispatchers.IO) { client.cancel() } }
        request = null
        runCatching { recorder?.release() }
        recorder = null
        runCatching { audio?.close() }
        audio = null
    }
}
