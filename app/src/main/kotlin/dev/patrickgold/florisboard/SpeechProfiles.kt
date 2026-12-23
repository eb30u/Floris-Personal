package dev.patrickgold.florisboard

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal const val GOOGLE_BASE = "https://generativelanguage.googleapis.com/v1beta"
internal const val TRANSCRIBE = "gemini-transcribe-1"
internal const val FLASH = "gemini-3.6-flash"
internal const val FLASH35 = "gemini-3.5-flash"

internal data class SpeechProfile(
    val name: String, val url: String, val model: String, val token: String,
    val gemini: Boolean = false, val translation: String = "",
) {
    val keys get() = token.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun endpoint(translate: Boolean = false): String {
        val uri = URI(url)
        require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null &&
            uri.fragment == null && uri.query == null && uri.port in -1..65535)
        require(name.isNotBlank() && model.isNotBlank() && keys.size in 1..20 &&
            keys.all { key -> key.all { it.code in 33..126 } } && model.none { it.isISOControl() })
        val base = url.trimEnd('/')
        if (gemini) {
            val id = if (translate) translation else model
            require(id.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9._-]*")))
            if (translate) require(!id.startsWith("gemini-transcribe"))
            val root = if (uri.path.trimEnd('/').isEmpty()) "$base/v1beta" else base
            return "$root/models/$id:generateContent"
        }
        if (translate) require(translation.isNotBlank() && translation.none { it.isISOControl() })
        val root = if (uri.path.trimEnd('/').isEmpty()) "$base/v1" else base.removeSuffix("/audio/transcriptions")
        return root + if (translate) "/chat/completions" else "/audio/transcriptions"
    }
    override fun toString() = "SpeechProfile(redacted)"
}

internal class SpeechProfiles(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "speech-profiles"))
    private val alias = "floris-speech-v1"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return store.getKey(alias, null) as? SecretKey ?: KeyGenerator
            .getInstance("AES", "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
            }.generateKey()
    }

    private val data = if (!file.baseFile.exists()) JSONObject() else {
        val bytes = file.readFully()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12))
        JSONObject(String(cipher.doFinal(bytes, 12, bytes.size - 12), Charsets.UTF_8))
    }
    private val accounts = data.optJSONObject("accounts") ?: JSONObject()
    val names get() = accounts.keys().asSequence().sorted().toList()
    val active get() = data.optString("active", "")
    fun get(name: String): SpeechProfile? = accounts.optJSONObject(name)?.let {
        SpeechProfile(name, it.getString("url"), it.getString("model"), it.getString("token"),
            it.optBoolean("gemini", false), it.optString("translation", ""))
    }

    fun save(selected: String, profile: SpeechProfile? = null, remove: String? = null) {
        val copy = JSONObject(accounts.toString())
        remove?.let { copy.remove(it) }
        profile?.let {
            it.endpoint()
            if (it.translation.isNotBlank()) it.endpoint(true)
            copy.put(it.name, JSONObject().put("url", it.url).put("model", it.model).put("token", it.token)
                .put("gemini", it.gemini).put("translation", it.translation))
        }
        val json = JSONObject().put("active", selected).put("accounts", copy)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.iv + cipher.doFinal(json.toString().toByteArray())
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }
}
