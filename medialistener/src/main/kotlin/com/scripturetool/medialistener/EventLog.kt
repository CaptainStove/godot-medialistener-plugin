package com.scripturetool.medialistener

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class EventLog(context: Context) {

    private val file = File(context.filesDir, "medialistener_events.jsonl")

    @Synchronized
    fun append(
        packageName: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        positionMs: Long,
        playing: Boolean
    ) {
        val event = JSONObject()
            .put("t", System.currentTimeMillis() / 1000)
            .put("package", packageName)
            .put("title", title)
            .put("artist", artist)
            .put("album", album)
            .put("duration_ms", durationMs)
            .put("position_ms", positionMs)
            .put("playing", playing)
        file.parentFile?.mkdirs()
        file.appendText(event.toString() + "\n")

        trimToLimit()
    }

    @Synchronized
    fun appendRemoval(packageName: String) {
        append(packageName, "", "", "", 0, 0, false)
    }

    @Synchronized
    fun drainJson(): String {
        if (!file.exists()) return "[]"

        val temp = File(file.absolutePath + ".draining")
        if (!file.renameTo(temp)) return "[]"

        val result = JSONArray()
        try {
            temp.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (line.isNotBlank()) {
                        try {
                            result.put(JSONObject(line))
                        } catch (_: Exception) {
                            // Ignore malformed historical entries.
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        return result.toString()
    }

    private fun trimToLimit() {
        try {
            if (file.length() <= MAX_BYTES) return
            val lines = file.readLines()
            val retained = lines.takeLast(MAX_ENTRIES)
            file.writeText(retained.joinToString("\n", postfix = "\n"))
        } catch (_: Exception) {
            // Storage failure should not interrupt notification handling.
        }
    }

    companion object {
        private const val MAX_ENTRIES = 500
        private const val MAX_BYTES = 2 * 1024 * 1024
    }
}
