package dev.patrickgold.florisboard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.widget.*

class SpeechSettingsActivity : Activity() {
    private lateinit var panel: LinearLayout
    private lateinit var profiles: SpeechProfiles

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(panel)
        })
        home()
    }

    private fun message(id: Int) = Toast.makeText(this, id, Toast.LENGTH_LONG).show()
    private fun label(value: String, size: Float = 16f) {
        panel.addView(TextView(this).apply { text = value; textSize = size; setPadding(0, 20, 0, 16) })
    }
    private fun button(title: String, action: () -> Unit) {
        panel.addView(Button(this).apply {
            text = title
            isAllCaps = false
            setOnClickListener { action() }
        })
    }

    private fun update(action: () -> Unit) {
        runCatching { action() }.onSuccess { home() }.onFailure { message(R.string.stt_storage) }
    }

    private fun home() {
        panel.removeAllViews()
        label(getString(R.string.stt_title), 24f)
        label(getString(R.string.stt_notice))
        profiles = runCatching { SpeechProfiles(this) }.getOrElse {
            message(R.string.stt_storage)
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            button(getString(R.string.stt_permission)) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            }
        }
        fun mark(name: String) = if (profiles.active == name) "✓  " else ""
        button(mark("") + getString(R.string.stt_external)) { update { profiles.save("") } }
        for (name in profiles.names) {
            val profile = profiles.get(name) ?: continue
            button(mark(name) + name + " · " + profile.model) { edit(profile) }
        }
        button(getString(R.string.stt_add)) { edit(null) }
    }

    private fun edit(old: SpeechProfile?) {
        panel.removeAllViews()
        label(getString(R.string.stt_title), 24f)
        fun field(id: Int, value: String?, type: Int = InputType.TYPE_CLASS_TEXT): EditText {
            label(getString(id))
            return EditText(this).apply {
                inputType = type or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                isSingleLine = true
                isSaveEnabled = false
                if (id != R.string.stt_name) textDirection = View.TEXT_DIRECTION_LTR
                setText(value.orEmpty())
                panel.addView(this)
            }
        }
        val name = field(R.string.stt_name, old?.name)
        val url = field(R.string.stt_url, old?.url, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        url.hint = "https://example.com/v1"
        val model = field(R.string.stt_model, old?.model)
        val key = field(R.string.stt_key, null, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        key.transformationMethod = android.text.method.PasswordTransformationMethod.getInstance()
        if (old != null) key.setHint(R.string.stt_saved_key)
        fun EditText.value() = text.toString().trim()
        button(getString(R.string.stt_save)) {
            val token = key.value().ifEmpty { old?.takeIf { it.url == url.value() }?.token.orEmpty() }
            val profile = SpeechProfile(name.value(), url.value(), model.value(), token)
            if ((profile.name != old?.name && profile.name in profiles.names) ||
                runCatching { profile.endpoint() }.isFailure) {
                message(R.string.stt_invalid)
            } else {
                update { profiles.save(profile.name, profile, old?.name) }
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
                }
            }
        }
        button(getString(android.R.string.cancel)) { home() }
        if (old != null) button(getString(R.string.stt_delete)) {
            AlertDialog.Builder(this).setTitle(R.string.stt_delete).setMessage(old.name)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    update { profiles.save(profiles.active.takeUnless { it == old.name }.orEmpty(), remove = old.name) }
                }.show()
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        home()
    }
}
