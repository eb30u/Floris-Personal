package dev.patrickgold.florisboard
class FlorisImeService : android.inputmethodservice.InputMethodService() {
 val imeController = this
 fun snapshotState() = this
 val flags = this
 val isIncognitoMode = false
}
object R { object string {
const val stt_title = 1
const val stt_notice = 1
const val stt_external = 1
const val stt_add = 1
const val stt_name = 1
const val stt_url = 1
const val stt_model = 1
const val stt_key = 1
const val stt_save = 1
const val stt_delete = 1
const val stt_invalid = 1
const val stt_storage = 1
const val stt_permission = 1
const val stt_record = 1
const val stt_recording = 1
const val stt_send = 1
const val stt_wait = 1
const val stt_failed = 1
const val stt_mic = 1
const val stt_blocked = 1
const val stt_limit = 1
const val stt_send_now = 2
}}
