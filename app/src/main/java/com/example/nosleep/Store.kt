package com.example.nosleep

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** Одна поездка: когда началась, сколько длилась и когда срабатывал сигнал. */
data class Trip(
    val startMs: Long,
    val durationMs: Long,
    val alarmOffsetsMs: List<Long>,
    val longestClosedMs: Long,
    val yawns: Int,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("s", startMs)
        put("d", durationMs)
        put("l", longestClosedMs)
        put("y", yawns)
        put("a", JSONArray().also { arr -> alarmOffsetsMs.forEach { arr.put(it) } })
    }

    companion object {
        fun fromJson(o: JSONObject): Trip {
            val a = o.optJSONArray("a") ?: JSONArray()
            return Trip(
                startMs = o.getLong("s"),
                durationMs = o.getLong("d"),
                alarmOffsetsMs = List(a.length()) { a.getLong(it) },
                longestClosedMs = o.optLong("l"),
                yawns = o.optInt("y"),
            )
        }
    }
}

/**
 * Настройки и история поездок. Всё хранится только на телефоне (SharedPreferences).
 * Значения вынесены в Compose-состояние, чтобы экраны обновлялись сами.
 */
class Store(context: Context) {
    private val p = context.getSharedPreferences("nosleep", Context.MODE_PRIVATE)

    var onboardingDone by mutableStateOf(p.getBoolean("onboarding", false))
        private set
    fun updateOnboardingDone(v: Boolean) { onboardingDone = v; p.edit().putBoolean("onboarding", v).apply() }

    /** Pro-режим. Сейчас покупка имитируется; здесь потом подключается Google Play Billing. */
    var pro by mutableStateOf(p.getBoolean("pro", false))
        private set
    fun updatePro(v: Boolean) { pro = v; p.edit().putBoolean("pro", v).apply() }

    var calibrated by mutableStateOf(p.getBoolean("calibrated", false))
        private set
    fun updateCalibrated(v: Boolean) { calibrated = v; p.edit().putBoolean("calibrated", v).apply() }

    /** Порог закрытия глаза, 0.2..0.9 */
    var threshold by mutableStateOf(p.getFloat("threshold", 0.5f))
        private set
    fun updateThreshold(v: Float) { threshold = v; p.edit().putFloat("threshold", v).apply() }

    /** Сколько миллисекунд глаза должны быть закрыты до сигнала. */
    var holdMs by mutableStateOf(p.getLong("hold", 1200L))
        private set
    fun updateHoldMs(v: Long) { holdMs = v; p.edit().putLong("hold", v).apply() }

    var volume by mutableStateOf(p.getInt("volume", 90))
        private set
    fun updateVolume(v: Int) { volume = v; p.edit().putInt("volume", v).apply() }

    /** 0 = будильник, 1 = рингтон, 2 = уведомление */
    var soundType by mutableStateOf(p.getInt("sound", 0))
        private set
    fun updateSoundType(v: Int) { soundType = v; p.edit().putInt("sound", v).apply() }

    /** 0 = авто, 1 = вертикально, 2 = горизонтально */
    var orientationMode by mutableStateOf(p.getInt("orientation", 0))
        private set
    fun updateOrientationMode(v: Int) { orientationMode = v; p.edit().putInt("orientation", v).apply() }

    var pipEnabled by mutableStateOf(p.getBoolean("pip", true))
        private set
    fun updatePipEnabled(v: Boolean) { pipEnabled = v; p.edit().putBoolean("pip", v).apply() }

    var yawnEnabled by mutableStateOf(p.getBoolean("yawn", true))
        private set
    fun updateYawnEnabled(v: Boolean) { yawnEnabled = v; p.edit().putBoolean("yawn", v).apply() }

    var historyEnabled by mutableStateOf(p.getBoolean("history", true))
        private set
    fun updateHistoryEnabled(v: Boolean) { historyEnabled = v; p.edit().putBoolean("history", v).apply() }

    /** Язык интерфейса: "" = как в системе, иначе en/ru/uk/es. */
    var language by mutableStateOf(p.getString("lang", "") ?: "")
        private set
    fun updateLanguage(v: String) { language = v; p.edit().putString("lang", v).apply() }

    fun lastTrip(): Trip? {
        val s = p.getString("last", null) ?: return null
        return try { Trip.fromJson(JSONObject(s)) } catch (e: Exception) { null }
    }

    fun trips(): List<Trip> {
        val s = p.getString("trips", null) ?: return emptyList()
        return try {
            val arr = JSONArray(s)
            List(arr.length()) { Trip.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Последняя поездка запоминается всегда, в историю попадает только в Pro. */
    fun saveTrip(trip: Trip) {
        val edit = p.edit().putString("last", trip.toJson().toString())
        if (pro && historyEnabled) {
            val list = (listOf(trip) + trips()).take(100)
            val arr = JSONArray().also { a -> list.forEach { a.put(it.toJson()) } }
            edit.putString("trips", arr.toString())
        }
        edit.apply()
    }
}
