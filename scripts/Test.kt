package dev.patrickgold.florisboard
import java.net.*
import java.io.*
import javax.net.ssl.*
import java.security.cert.Certificate

class Mock(url: URL): HttpsURLConnection(url) {
    val body = ByteArrayOutputStream()
    var status = 200
    var result = """{"text":" سلام دنیا "}"""
    override fun getResponseCode() = status
    override fun getOutputStream() = body
    override fun getInputStream() = result.byteInputStream()
    override fun disconnect() {}
    override fun usingProxy() = false
    override fun connect() {}
    override fun getCipherSuite() = ""
    override fun getLocalCertificates(): Array<Certificate>? = null
    override fun getServerCertificates(): Array<Certificate>? = null
}
fun main() {
    val a = SpeechProfile("account","https://example.test", "model-test","token-test")
    val path = "https://example.test/v1/audio/transcriptions"
    for (url in listOf(a.url,a.url+"/v1/",path)) check(a.copy(url=url).endpoint()==path)
    for (url in listOf("http://example.com","https://a:b@example.com","https://example.com?key=abc","bad")) {
        check(runCatching { a.copy(url=url).endpoint() }.isFailure)
    }
    lateinit var mock: Mock
    val calls = mutableListOf<Mock>()
    var reply = """{"text":" سلام دنیا "}"""
    var failOnce = false
    var status = 200
    URL.setURLStreamHandlerFactory { protocol ->
        if (protocol != "https") null else object : URLStreamHandler() {
            override fun openConnection(u: URL) = Mock(u).also { mock = it; calls.add(it); it.result = reply; it.status = if (failOnce) 429 else status; failOnce = false }
        }
    }
    val bytes = "test-audio".toByteArray()
    check(SpeechRequest().transcribe(a,bytes)=="سلام دنیا")
    check(mock.requestMethod=="POST" && !mock.instanceFollowRedirects)
    check(mock.getRequestProperty("Authorization")=="Bearer token-test")
    val body = mock.body.toString("UTF-8")
    check("model-test" in body && "test-audio" in body && "token-test" !in body)
    status=401
    check((runCatching { SpeechRequest().transcribe(a,bytes) }.exceptionOrNull() as SpeechRequest.HttpError).status==401)
    status = 200
    val g = SpeechProfile("Google", GOOGLE_BASE, TRANSCRIBE, (1..10).joinToString("\n") { "test-$it" }, true, FLASH)
    reply = """{"candidates":[{"content":{"parts":[{"text":"سلام"}]}}]}"""
    repeat(11) {
        check(SpeechRequest().transcribe(g,bytes) == "سلام")
        check(mock.getRequestProperty("x-goog-api-key") == "test-" + (it%10+1))
        check(mock.url.toString()=="$GOOGLE_BASE/models/$TRANSCRIBE:generateContent")
        val parts=org.json.JSONObject(mock.body.toString("UTF-8")).getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        check(parts.length()==1 && parts.getJSONObject(0).has("inlineData"))
    }
    failOnce = true
    check(SpeechRequest().translate(g,"hello","English","Persian") == "سلام")
    check(calls[calls.size-2].getRequestProperty("x-goog-api-key")=="test-2")
    check(mock.getRequestProperty("x-goog-api-key")=="test-3")
    check(mock.url.toString()=="$GOOGLE_BASE/models/$FLASH:generateContent")
    check("systemInstruction" in mock.body.toString("UTF-8"))
    SpeechRequest().transcribe(g.copy(model=FLASH35),bytes)
    check(mock.getRequestProperty("x-goog-api-key")=="test-4")
    check("Transcribe this recording" in mock.body.toString("UTF-8"))
    val n = calls.size
    status=429
    check(runCatching { SpeechRequest().transcribe(g,bytes) }.isFailure && calls.size-n==10)
    status=200
    reply="""{"choices":[{"message":{"content":"hello"}}]}"""
    check(SpeechRequest().translate(a.copy(translation="chat"),"سلام","Persian","English")=="hello")
    check(mock.url.path=="/v1/chat/completions")
    println("PASS 10-key rotation, 429 failover + bounded exhaustion, Gemini and custom translation")
    println("PASS endpoints, validation, HTTPS multipart, Bearer, Persian response, 401")
}
