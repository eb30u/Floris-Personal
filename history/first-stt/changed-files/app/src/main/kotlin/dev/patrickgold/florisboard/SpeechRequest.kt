package dev.patrickgold.florisboard

import org.json.JSONObject
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal class SpeechRequest {
    @Volatile private var connection: HttpsURLConnection? = null
    @Volatile private var cancelled = false

    fun cancel() {
        cancelled = true
        connection?.disconnect()
    }

    fun transcribe(profile: SpeechProfile, audio: ByteArray): String {
        val boundary = UUID.randomUUID().toString()
        val http = URL(profile.endpoint()).openConnection() as HttpsURLConnection
        connection = http
        try {
            check(!cancelled)
            http.instanceFollowRedirects = false
            http.connectTimeout = 15000
            http.readTimeout = 60000
            http.requestMethod = "POST"
            http.doOutput = true
            http.setRequestProperty("Authorization", "Bearer " + profile.token)
            http.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            val prefix = ("--$boundary\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\n" +
                profile.model + "\r\n--$boundary\r\n" +
                "Content-Disposition: form-data; name=\"file\"; filename=\"voice.m4a\"\r\n" +
                "Content-Type: audio/mp4\r\n\r\n").toByteArray()
            val suffix = "\r\n--$boundary--\r\n".toByteArray()
            http.setFixedLengthStreamingMode(prefix.size + audio.size + suffix.size)
            http.outputStream.use {
                check(!cancelled)
                it.write(prefix)
                it.write(audio)
                it.write(suffix)
            }
            if (http.responseCode !in 200..299) throw HttpError(http.responseCode)
            val response = http.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                buildString {
                    while (true) {
                        val n = reader.read(buffer)
                        if (n < 0) break
                        require(length + n <= 1024 * 1024)
                        append(buffer, 0, n)
                    }
                }
            }
            return (JSONObject(response).get("text") as String).trim().also { require(it.isNotEmpty()) }
        } finally {
            connection = null
            http.disconnect()
        }
    }

    class HttpError(val status: Int) : Exception()
}
