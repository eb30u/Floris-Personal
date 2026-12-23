package dev.patrickgold.florisboard

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.UserManager
import android.text.InputType
import android.view.WindowManager
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*
import java.io.File
import java.io.RandomAccessFile
import java.net.URI

internal class SpeechInput(private val ime: FlorisImeService) {
    private val timer = android.os.Handler(android.os.Looper.getMainLooper())
    private var dialog: AlertDialog? = null
    private var recorder: MediaRecorder? = null
    private var audio: RandomAccessFile? = null
    private var job: Job? = null
    private var request: SpeechRequest? = null

    private fun warn(id: Int, extra: String = "") {
        Toast.makeText(ime, ime.getString(id) + extra, Toast.LENGTH_LONG).show()
    }

    private fun blocked(): Boolean {
        val type = ime.currentInputEditorInfo?.inputType ?: return true
        val variation = type and InputType.TYPE_MASK_VARIATION
        return ime.imeController.snapshotState().flags.isIncognitoMode ||
            when (type and InputType.TYPE_MASK_CLASS) {
                InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
                InputType.TYPE_CLASS_TEXT -> variation in listOf(InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD, InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
                else -> false
            }
    }

    fun open(): Boolean {
        if (ime.getSystemService(UserManager::class.java)?.isUserUnlocked != true) return false
        val profiles = runCatching { SpeechProfiles(ime) }.getOrElse {
            warn(R.string.stt_storage)
            return true
        }
        val profile = profiles.get(profiles.active) ?: return false
        if (blocked()) {
            warn(R.string.stt_blocked)
            return true
        }
        if (ime.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ime.startActivity(Intent(ime, SpeechSettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        }
        cancel()
        val token = ime.window.window?.decorView?.windowToken ?: return true
        val sheet = AlertDialog.Builder(ime, android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(profile.name + " · " + profile.model)
            .setMessage(URI(profile.url).host)
            .setPositiveButton(R.string.stt_record, null)
            .setNegativeButton(android.R.string.cancel) { _, _ -> cancel() }
            .setOnCancelListener { cancel() }.create()
        dialog = sheet
        sheet.window?.apply {
            attributes = attributes.apply {
                this.token = token
                type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
            }
            addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        }
        try {
            sheet.show()
        } catch (_: WindowManager.BadTokenException) {
            cancel()
            warn(R.string.stt_mic)
            return true
        }
        val action = sheet.getButton(AlertDialog.BUTTON_POSITIVE)
        action.setOnClickListener {
            try {
                if (blocked() || dialog !== sheet) {
                    cancel()
                    return@setOnClickListener
                }
                if (audio == null) {
                    start()
                    action.setText(R.string.stt_send)
                    sheet.setMessage(ime.getString(R.string.stt_recording) + " · " + URI(profile.url).host)
                } else {
                    action.isEnabled = false
                    timer.removeCallbacksAndMessages(null)
                    recorder?.stop()
                    recorder?.release()
                    recorder = null
                    val file = checkNotNull(audio)
                    file.seek(0)
                    val bytes = ByteArray(file.length().toInt())
                    file.readFully(bytes)
                    file.close()
                    audio = null
                    sheet.setMessage(ime.getString(R.string.stt_wait))
                    send(profile, bytes, sheet)
                }
            } catch (_: Exception) {
                cancel()
                warn(R.string.stt_mic)
            }
        }
        return true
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
                    dialog?.setMessage(ime.getString(R.string.stt_limit))
                    dialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.setText(R.string.stt_send_now)
                } catch (_: Exception) {
                    cancel()
                    warn(R.string.stt_mic)
                }
            }
        }, 120000L)
    }

    private fun send(profile: SpeechProfile, bytes: ByteArray, sheet: AlertDialog) {
        val client = SpeechRequest()
        request = client
        val editor = ime.currentInputConnection
        job = ime.lifecycleScope.launch {
            try {
                val text = withContext(Dispatchers.IO) { client.transcribe(profile, bytes) }
                if (dialog === sheet && !blocked() && editor != null && editor === ime.currentInputConnection) {
                    editor.finishComposingText()
                    if (!editor.commitText(text, 1)) warn(R.string.stt_failed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (dialog === sheet) warn(R.string.stt_failed, if (e is SpeechRequest.HttpError) " (HTTP ${e.status})" else "")
            } finally {
                if (dialog === sheet) {
                    job = null
                    request = null
                    this@SpeechInput.cancel()
                }
            }
        }
    }

    fun cancel() {
        timer.removeCallbacksAndMessages(null)
        dialog?.dismiss()
        dialog = null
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
