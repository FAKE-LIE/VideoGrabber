package com.videograbber.app.data

import android.content.Context
import com.videograbber.app.R
import com.videograbber.app.i18n.AppLanguageManager
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * 本地运行日志：仅保存在应用私有 SharedPreferences 中，不上传网络。
 */
object LogStore {
    private const val PREFS_NAME = "videograbber_runtime_logs"
    private const val KEY_ENTRIES = "entries"
    private const val MAX_ENTRIES = 1000

    data class Entry(
        val timestamp: Long,
        val level: String,
        val category: String,
        val message: String
    ) {
        fun formatted(): String {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(Date(timestamp))
            return "[$time] [$level] [$category] $message"
        }
    }

    // 单线程串行执行：写入不占用调用线程，读取和清空按提交顺序排在写入之后。
    private val io = Executors.newSingleThreadExecutor { task ->
        Thread(task, "log-store").apply { isDaemon = true }
    }

    fun add(
        context: Context,
        level: String,
        category: String,
        message: String,
        error: Throwable? = null
    ) {
        val appContext = context.applicationContext
        val timestamp = System.currentTimeMillis()
        io.execute { write(appContext, timestamp, level, category, message, error) }
    }

    private fun write(
        context: Context,
        timestamp: Long,
        level: String,
        category: String,
        message: String,
        error: Throwable?
    ) {
        runCatching {
            val redactedMarker = AppLanguageManager
                .localizedContext(context)
                .getString(R.string.log_redacted)
            val safeMessage = redact(message, redactedMarker)
            val details = if (error == null) {
                safeMessage
            } else {
                val causeText = generateSequence(error) { it.cause }
                    .take(6)
                    .map { cause ->
                        val text = cause.message
                            ?.let { redact(it, redactedMarker) }
                            .orEmpty()
                        if (text.isBlank()) cause.javaClass.simpleName
                        else "${cause.javaClass.simpleName}: $text"
                    }
                    .distinct()
                    .joinToString(" <- ")

                listOf(safeMessage, causeText)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(" | ")
            }

            val prefs = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            val old = runCatching {
                JSONArray(prefs.getString(KEY_ENTRIES, "[]"))
            }.getOrDefault(JSONArray())

            val next = JSONArray()
            val start = (old.length() - MAX_ENTRIES + 1).coerceAtLeast(0)

            for (i in start until old.length()) {
                next.put(old.getJSONObject(i))
            }

            next.put(
                JSONObject()
                    .put("timestamp", timestamp)
                    .put("level", level.take(16))
                    .put("category", category.take(40))
                    .put("message", details.take(2000))
            )

            prefs.edit().putString(KEY_ENTRIES, next.toString()).apply()
        }
    }

    fun getAll(context: Context): List<Entry> =
        io.submit(Callable { read(context) }).get()

    private fun read(context: Context): List<Entry> = runCatching {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val array = JSONArray(prefs.getString(KEY_ENTRIES, "[]"))

        buildList {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                add(
                    Entry(
                        timestamp = item.optLong("timestamp"),
                        level = item.optString("level", "INFO"),
                        category = item.optString("category", "App"),
                        message = item.optString("message")
                    )
                )
            }
        }.asReversed()
    }.getOrDefault(emptyList())

    fun exportText(context: Context): String =
        getAll(context).joinToString(separator = "\n") { it.formatted() }
            .ifBlank {
                AppLanguageManager.localizedContext(context)
                    .getString(R.string.log_empty_export)
            }

    fun clear(context: Context) {
        io.submit {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ENTRIES)
                .apply()
        }.get()
    }

    private val userInfoRegex = Regex("""(?i)(https?://)[^/@\s]+:[^/@\s]+@""")
    private val secretHeaderRegex =
        Regex("""(?im)\b(set-cookie|cookie|proxy-authorization|authorization)(\s*[:=]\s*)[^\r\n]+""")
    private val secretParamRegex = Regex(
        """(?i)([?&][^=&#\s]*(?:token|auth|key|sig|password|passwd|secret|cookie|credential|policy)[^=&#\s]*=)[^&#\s]+"""
    )
    private val bearerRegex = Regex("""(?i)\b(bearer\s+)[A-Za-z0-9._~+/=-]{8,}""")
    private val githubTokenRegex = Regex("""\b(?:ghp_|github_pat_)[A-Za-z0-9_]+""")

    // 用 lambda 拼接替换结果，避免 $ 引用写错导致崩溃
    internal fun redact(input: String, marker: String): String {
        var value = userInfoRegex.replace(input) { it.groupValues[1] + "$marker@" }
        value = secretParamRegex.replace(value) { it.groupValues[1] + marker }
        value = secretHeaderRegex.replace(value) { it.groupValues[1] + it.groupValues[2] + marker }
        value = bearerRegex.replace(value) { it.groupValues[1] + marker }
        value = githubTokenRegex.replace(value, marker)
        return value
    }
}
