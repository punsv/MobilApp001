package com.example.helloworld

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 一筆工時與收入記錄。 */
data class WorkRecord(
    val id: String,
    val name: String,     // 姓名
    val date: String,     // 西元日期 yyyy-MM-dd
    val hours: Double,    // 工作時間
    val rate: Double      // 費率
) {
    /** 總收入 = 工作時間 × 費率 */
    val income: Double get() = hours * rate
}

/**
 * 記錄的存放與讀取。
 *
 * 檔案位置：手機外部儲存中本 App 專屬的目錄
 *   Android/data/com.example.helloworld/files/work_records.json
 * 不需任何儲存權限，可用 USB / adb / 檔案管理員存取，
 * 也可在 App 內用「匯出／分享」把檔案存到任何位置。
 */
object WorkStore {

    const val FILE_NAME = "work_records.json"

    /** 記錄檔；若外部儲存不可用則退回 App 內部儲存。 */
    fun file(context: Context): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(dir, FILE_NAME)
    }

    fun load(context: Context): List<WorkRecord> {
        val f = file(context)
        if (!f.exists()) return emptyList()
        return runCatching {
            val array = JSONObject(f.readText(Charsets.UTF_8)).optJSONArray("records") ?: JSONArray()
            List(array.length()) { index ->
                val o = array.getJSONObject(index)
                WorkRecord(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    date = o.optString("date"),
                    hours = o.optDouble("hours", 0.0),
                    rate = o.optDouble("rate", 0.0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, records: List<WorkRecord>): Boolean = runCatching {
        val array = JSONArray()
        records.forEach { r ->
            array.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("date", r.date)
                put("hours", r.hours)
                put("rate", r.rate)
            })
        }
        val root = JSONObject().apply {
            put("updatedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
            put("records", array)
        }
        file(context).writeText(root.toString(2), Charsets.UTF_8)
    }.isSuccess
}
