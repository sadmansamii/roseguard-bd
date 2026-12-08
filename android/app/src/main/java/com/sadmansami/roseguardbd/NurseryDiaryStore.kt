package com.sadmansami.roseguardbd

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DiaryEntry(
    val timestamp: String,
    val plot: String,
    val diseaseEn: String,
    val diseaseBn: String,
    val confidencePct: Float,
)

class NurseryDiaryStore(context: Context) {
    private val prefs = context.getSharedPreferences("roseguard_bd_diary", Context.MODE_PRIVATE)

    fun getAll(): List<DiaryEntry> {
        val raw = prefs.getString("entries", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<DiaryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                DiaryEntry(
                    timestamp = o.optString("ts"),
                    plot = o.optString("plot"),
                    diseaseEn = o.optString("en"),
                    diseaseBn = o.optString("bn"),
                    confidencePct = o.optDouble("conf", 0.0).toFloat(),
                )
            )
        }
        return list
    }

    fun add(plot: String, diseaseEn: String, diseaseBn: String, confPct: Float) {
        val current = getAll().toMutableList()
        val ts = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
        current.add(0, DiaryEntry(ts, plot, diseaseEn, diseaseBn, confPct))
        val trimmed = current.take(25)
        val arr = JSONArray()
        for (e in trimmed) {
            arr.put(
                JSONObject()
                    .put("ts", e.timestamp)
                    .put("plot", e.plot)
                    .put("en", e.diseaseEn)
                    .put("bn", e.diseaseBn)
                    .put("conf", e.confidencePct.toDouble())
            )
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove("entries").apply()
    }

    fun findOutbreakPlot(): Pair<String, Int>? {
        val counts = mutableMapOf<String, Int>()
        for (e in getAll()) {
            if (e.diseaseEn in DiseaseAdvisory.CONTAGIOUS_FUNGAL) {
                counts[e.plot] = (counts[e.plot] ?: 0) + 1
            }
        }
        return counts.entries.firstOrNull { it.value >= 2 }?.toPair()
    }
}
