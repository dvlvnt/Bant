package com.dvlvnt.bant.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import kotlin.math.roundToInt

@Serializable
data class Profile(
    val male: Boolean = true,
    val age: Int = 40,
    val kg: Double = 80.0,
    val cm: Int = 175,
)

@Serializable
data class Settings(
    val goalKm: Double = 3.0,           // günlük hedef
    val voice: Boolean = true,
    val step: Double = 0.5,             // kumandanın bir basışı (km/sa)
    val maxKmh: Double = 10.0,
    val announceEvery: Int = 5,         // dk
)

@Serializable
data class Session(
    val start: Long,
    val end: Long,
    val sec: Int,                       // yürünen süre (duraklatmasız)
    val km: Double,
    val kcal: Double,
    val steps: Int,
    val program: String,
)

object Store {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private fun p(c: Context) = c.getSharedPreferences("bant", Context.MODE_PRIVATE)

    fun hasProfile(c: Context) = p(c).contains("profile")
    fun profile(c: Context): Profile = p(c).getString("profile", null)?.let { runCatching { json.decodeFromString<Profile>(it) }.getOrNull() } ?: Profile()
    fun saveProfile(c: Context, v: Profile) = p(c).edit().putString("profile", json.encodeToString(v)).apply()

    fun settings(c: Context): Settings = p(c).getString("settings", null)?.let { runCatching { json.decodeFromString<Settings>(it) }.getOrNull() } ?: Settings()
    fun saveSettings(c: Context, v: Settings) = p(c).edit().putString("settings", json.encodeToString(v)).apply()

    fun sessions(c: Context): List<Session> = p(c).getString("sessions", null)?.let { runCatching { json.decodeFromString<List<Session>>(it) }.getOrNull() } ?: emptyList()
    fun addSession(c: Context, s: Session) {
        val l = (listOf(s) + sessions(c)).take(2000)
        p(c).edit().putString("sessions", json.encodeToString(l)).apply()
    }
    fun deleteSession(c: Context, start: Long) =
        p(c).edit().putString("sessions", json.encodeToString(sessions(c).filter { it.start != start })).apply()
}

/** Hesaplar: ACSM yürüme denklemi ile kalori, boydan adım uzunluğu. */
object Calc {
    /** dakikada yakılan kcal */
    fun kcalPerMin(p: Profile, kmh: Double): Double {
        if (kmh <= 0) return 0.0
        val mPerMin = kmh * 1000 / 60
        // ACSM: VO2 (ml/kg/dk) = 0.1·hız + 3.5 ; 8 km/sa üstü koşu: 0.2·hız + 3.5
        val vo2 = (if (kmh >= 8) 0.2 else 0.1) * mPerMin + 3.5
        // net + dinlenme; yaş ve cinsiyetle küçük düzeltme (kadınlarda ve ileri yaşta bazal daha düşük)
        val adj = (if (p.male) 1.0 else 0.92) * (1.0 - ((p.age - 30).coerceIn(0, 50)) * 0.002)
        return vo2 * p.kg / 1000.0 * 5.0 * adj
    }

    /** adım uzunluğu (m); hızlandıkça açılır */
    fun stride(p: Profile, kmh: Double): Double {
        val base = p.cm / 100.0 * (if (p.male) 0.415 else 0.413)
        return base * (0.85 + (kmh.coerceIn(1.0, 7.0) - 1) * 0.045)
    }

    fun pace(kmh: Double): String {
        if (kmh <= 0.2) return "–"
        val s = (3600 / kmh).roundToInt()
        return "%d:%02d".format(s / 60, s % 60)
    }
}

fun dayStart(t: Long): Long = Calendar.getInstance().apply {
    timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Bugün dahil üst üste hedefe ulaşılan gün sayısı (bugün henüz değilse dünden sayar) */
fun streak(sessions: List<Session>, goalKm: Double, now: Long = System.currentTimeMillis()): Int {
    val byDay = sessions.groupBy { dayStart(it.start) }.mapValues { e -> e.value.sumOf { it.km } }
    var d = dayStart(now)
    if ((byDay[d] ?: 0.0) < goalKm) d -= 86_400_000L
    var n = 0
    while ((byDay[d] ?: 0.0) >= goalKm) { n++; d = dayStart(d - 3_600_000L) }
    return n
}

fun fmtKm(km: Double) = String.format(java.util.Locale("tr"), if (km < 10) "%.2f" else "%.1f", km)
fun fmtKmh(v: Double) = String.format(java.util.Locale("tr"), "%.1f", v)
fun fmtDur(sec: Int): String = if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, sec / 60 % 60, sec % 60) else "%d:%02d".format(sec / 60, sec % 60)
fun fmtMinTr(sec: Int): String { val m = sec / 60; return if (m >= 60) "${m / 60} sa ${m % 60} dk" else "$m dk" }
