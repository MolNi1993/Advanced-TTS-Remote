package app.advancedttsremote.ui

import android.content.Context
import android.text.format.DateUtils
import app.advancedttsremote.R
import app.advancedttsremote.net.ApiException
import java.util.Locale

fun duration(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val h = s / 3600
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, s / 60 % 60, s % 60) else String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

fun size(c: Context, bytes: Long): String = android.text.format.Formatter.formatShortFileSize(c, bytes)

fun date(c: Context, seconds: Long): String = DateUtils.formatDateTime(c, seconds * 1000,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL)

private val ERRORS = mapOf(
    "empty" to R.string.e_empty, "busy" to R.string.e_busy, "not_ready" to R.string.e_not_ready, "output_dir" to R.string.e_output_dir,
    "not_running" to R.string.e_not_running, "item_missing" to R.string.e_item_missing, "item_active" to R.string.e_item_active,
    "app_busy" to R.string.e_app_busy, "unsupported_type" to R.string.e_unsupported_type, "too_large" to R.string.e_too_large,
    "disk_full" to R.string.e_disk_full, "file_missing" to R.string.e_file_missing, "pairing_failed" to R.string.e_pairing_failed,
    "too_many_attempts" to R.string.e_too_many_attempts, "not_paired" to R.string.e_not_paired, "route_disabled" to R.string.e_route_disabled,
    "storage" to R.string.e_storage, "unreachable" to R.string.e_unreachable,
)

fun errorText(c: Context, code: String): String = ERRORS[code]?.let(c::getString) ?: c.getString(R.string.e_other, code)

fun errorText(c: Context, e: Throwable): String = errorText(c, if (e is ApiException) e.code else "unreachable")

fun statusText(status: String): Int = when (status) {
    "extracting" -> R.string.st_extracting
    "ocr" -> R.string.st_ocr
    "preparing" -> R.string.st_preparing
    "loading" -> R.string.st_loading
    "synth" -> R.string.st_synth
    "encoding" -> R.string.st_encoding
    "done" -> R.string.st_done
    "error" -> R.string.st_error
    "cancelled" -> R.string.st_cancelled
    "skipped" -> R.string.st_skipped
    "paused" -> R.string.st_paused
    else -> R.string.st_waiting
}
