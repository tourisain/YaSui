package com.tourisain.yasui.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ArchiveRecord(
    val id: String,
    val fileName: String,
    val format: String,
    val size: Long,
    val sourceSize: Long,
    val fileCount: Int,
    val createdAt: Long,
    val mimeType: String,
    val uris: List<String>
)

class ArchiveHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("yasui.history", Context.MODE_PRIVATE)

    fun load(): List<ArchiveRecord> {
        val raw = prefs.getString("items", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val uris = item.optJSONArray("uris") ?: JSONArray()
                    add(
                        ArchiveRecord(
                            id = item.optString("id"),
                            fileName = item.optString("fileName"),
                            format = item.optString("format"),
                            size = item.optLong("size"),
                            sourceSize = item.optLong("sourceSize"),
                            fileCount = item.optInt("fileCount"),
                            createdAt = item.optLong("createdAt"),
                            mimeType = item.optString("mimeType"),
                            uris = buildList {
                                for (u in 0 until uris.length()) {
                                    add(uris.optString(u))
                                }
                            }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(record: ArchiveRecord): List<ArchiveRecord> {
        val next = (listOf(record) + load())
            .distinctBy { it.id }
            .take(50)
        save(next)
        return next
    }

    fun clear(): List<ArchiveRecord> {
        prefs.edit().remove("items").apply()
        return emptyList()
    }

    private fun save(records: List<ArchiveRecord>) {
        val array = JSONArray()
        records.forEach { record ->
            array.put(
                JSONObject().apply {
                    put("id", record.id)
                    put("fileName", record.fileName)
                    put("format", record.format)
                    put("size", record.size)
                    put("sourceSize", record.sourceSize)
                    put("fileCount", record.fileCount)
                    put("createdAt", record.createdAt)
                    put("mimeType", record.mimeType)
                    put("uris", JSONArray(record.uris))
                }
            )
        }
        prefs.edit().putString("items", array.toString()).apply()
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}
