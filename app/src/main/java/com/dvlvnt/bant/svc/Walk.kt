package com.dvlvnt.bant.svc

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.dvlvnt.bant.MainActivity
import com.dvlvnt.bant.R
import com.dvlvnt.bant.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

data class Live(
    val active: Boolean = false,
    val paused: Boolean = false,
    val program: String = "free",
    val startedAt: Long = 0,
    val sec: Int = 0,
    val km: Double = 0.0,
    val kcal: Double = 0.0,
    val steps: Double = 0.0,
    val kmh: Double = 0.0,
    val seg: Int = -1,
    val programDone: Boolean = false,
    val todayBefore: Double = 0.0,      // bu yürüyüşten önce bugün yürünen km
    val cue: String? = null,            // ekranda kısa süre gösterilen koç mesajı
    val cueAt: Long = 0,
)

/** Yürüyüş motoru: süre/mesafe/kalori sayar, sesli koçu yönetir. Ekran kapansa da servis içinde çalışır. */
object Walk {
    val live = MutableStateFlow(Live())
    private lateinit var app: Context
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val h = Handler(Looper.getMainLooper())
    private var halfSaid = false; private var goalSaid = false; private var warned = -1

    private val tick = object : Runnable {
        override fun run() {
            step()
            h.postDelayed(this, 1000)
        }
    }

    fun init(c: Context) {
        if (::app.isInitialized) return
        app = c.applicationContext
    }

    private fun ensureTts() {
        if (tts != null) return
        tts = TextToSpeech(app) { st ->
            if (st == TextToSpeech.SUCCESS) {
                val r = tts?.setLanguage(Locale("tr", "TR"))
                ttsReady = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(1.0f)
            }
        }
    }

    fun say(text: String, show: Boolean = true) {
        if (show) live.value = live.value.copy(cue = text, cueAt = System.currentTimeMillis())
        if (!Store.settings(app).voice) return
        ensureTts()
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "b${System.nanoTime()}")
        else h.postDelayed({ if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "b") }, 1500)
    }

    private fun n1(v: Double) = String.format(Locale("tr"), "%.1f", v).removeSuffix(",0")
    private fun n2(v: Double) = String.format(Locale("tr"), "%.2f", v)

    fun start(c: Context, programId: String, kmh: Double) {
        init(c); ensureTts()
        val prog = Programs.byId(programId)
        val today = Store.sessions(app).filter { dayStart(it.start) == dayStart(System.currentTimeMillis()) }.sumOf { it.km }
        val goal = Store.settings(app).goalKm
        halfSaid = today >= goal / 2; goalSaid = today >= goal; warned = -1
        val first = prog.segs.firstOrNull()
        live.value = Live(active = true, program = programId, startedAt = System.currentTimeMillis(),
            kmh = first?.kmh ?: kmh, seg = if (first != null) 0 else -1, todayBefore = today)
        c.startForegroundService(Intent(c, WalkService::class.java))
        h.removeCallbacks(tick); h.postDelayed(tick, 1000)
        if (first != null) say("${prog.name} başladı. ${first.label}: hızı ${n1(first.kmh)} yap.")
        else say("Yürüyüş başladı. İyi yürüyüşler.")
    }

    fun pause() { if (live.value.active) { live.value = live.value.copy(paused = true); WalkService.refresh(app); say("Duraklatıldı.", false) } }
    fun resume() { if (live.value.active) { live.value = live.value.copy(paused = false); WalkService.refresh(app); say("Devam.", false) } }

    fun setSpeed(v: Double) {
        val s = Store.settings(app)
        live.value = live.value.copy(kmh = (Math.round(v * 10) / 10.0).coerceIn(0.0, s.maxKmh))
        WalkService.refresh(app)
    }

    fun nudge(dir: Int) = setSpeed(live.value.kmh + dir * Store.settings(app).step)

    /** Bitir: kayıt (30 sn'den kısaysa kaydetmez). Dönüş: kaydedilen oturum */
    fun stop(): Session? {
        h.removeCallbacks(tick)
        val l = live.value
        live.value = Live()
        WalkService.stop(app)
        if (!l.active || l.sec < 30) { tts?.stop(); return null }
        val s = Session(l.startedAt, System.currentTimeMillis(), l.sec, l.km, l.kcal, l.steps.toInt(), l.program)
        Store.addSession(app, s)
        say("Yürüyüş bitti. ${fmtMinTr(l.sec)}, ${n2(l.km)} kilometre, ${l.kcal.toInt()} kalori. Eline sağlık.", false)
        return s
    }

    private fun step() {
        var l = live.value
        if (!l.active || l.paused) return
        val p = Store.profile(app); val st = Store.settings(app)
        val sec = l.sec + 1
        val km = l.km + l.kmh / 3600.0
        val kcal = l.kcal + Calc.kcalPerMin(p, l.kmh) / 60.0
        val steps = l.steps + if (l.kmh > 0) (l.kmh / 3.6) / Calc.stride(p, l.kmh) else 0.0
        l = l.copy(sec = sec, km = km, kcal = kcal, steps = steps)

        // program bölümleri
        val prog = Programs.byId(l.program)
        if (prog.segs.isNotEmpty() && !l.programDone) {
            val at = prog.segAt(sec)
            if (at == null) {
                l = l.copy(programDone = true, seg = -1)
                say("Program tamamlandı. İstersen yürümeye devam et, ya da bitir.")
            } else {
                val (i, seg) = at
                if (i != l.seg) {
                    l = l.copy(seg = i, kmh = seg.kmh)
                    say("${seg.label}. Hızı ${n1(seg.kmh)} yap.")
                } else {
                    val next = prog.segs.getOrNull(i + 1)
                    val left = prog.segStart(i + 1) - sec
                    if (next != null && left == 30 && warned != i) {
                        warned = i
                        val dir = if (next.kmh > seg.kmh) "hızlanacağız" else if (next.kmh < seg.kmh) "yavaşlayacağız" else "hız aynı kalacak"
                        say("30 saniye sonra $dir. Sıradaki: ${next.label.lowercase(Locale("tr"))}, hız ${n1(next.kmh)}.")
                    }
                }
            }
        }
        // dakika anonsları
        if (st.announceEvery > 0 && sec % (st.announceEvery * 60) == 0)
            say("${sec / 60} dakika. ${n2(km)} kilometre, ${kcal.toInt()} kalori.")
        // günlük hedef
        val total = l.todayBefore + km
        if (!halfSaid && total >= st.goalKm / 2 && st.goalKm > 0) { halfSaid = true; say("Günlük hedefin yarısındasın.") }
        if (!goalSaid && total >= st.goalKm && st.goalKm > 0) { goalSaid = true; say("Tebrikler! Günlük ${n1(st.goalKm)} kilometre hedefin tamam.") }

        live.value = l
        if (sec % 5 == 0) WalkService.refresh(app)
    }
}

class WalkService : Service() {
    override fun onBind(i: Intent?): IBinder? = null
    private var wake: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CH, "Yürüyüş", NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            A_PAUSE -> Walk.pause()
            A_RESUME -> Walk.resume()
            A_STOP -> { Walk.stop(); return START_NOT_STICKY }
        }
        if (!Walk.live.value.active) { stopSelf(); return START_NOT_STICKY }
        runCatching {
            ServiceCompat.startForeground(this, ID, build(this),
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        }
        if (wake == null) wake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "bant:walk").apply { acquire(3 * 3600_000L) }
        return START_NOT_STICKY
    }

    override fun onDestroy() { runCatching { wake?.release() }; super.onDestroy() }

    companion object {
        const val CH = "walk"; const val ID = 5
        const val A_PAUSE = "pause"; const val A_RESUME = "resume"; const val A_STOP = "stop"

        fun build(c: Context): Notification {
            val l = Walk.live.value
            fun act(a: String, rc: Int) = PendingIntent.getService(c, rc, Intent(c, WalkService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE)
            return NotificationCompat.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(if (l.paused) "Duraklatıldı · ${fmtDur(l.sec)}" else "Yürüyorsun · ${fmtDur(l.sec)}")
                .setContentText("${fmtKm(l.km)} km  ·  ${l.kcal.toInt()} kcal  ·  ${fmtKmh(l.kmh)} km/sa")
                .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setColor(0xFFE8352B.toInt())
                .setContentIntent(PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
                .addAction(0, if (l.paused) "Devam" else "Duraklat", act(if (l.paused) A_RESUME else A_PAUSE, 1))
                .addAction(0, "Bitir", act(A_STOP, 2))
                .addExtras(Bundle().apply {
                    putBoolean("android.requestPromotedOngoing", true)
                    putString("android.shortCriticalText", "${fmtKm(l.km)} km")
                })
                .build()
        }

        fun refresh(c: Context) {
            if (!Walk.live.value.active) return
            runCatching { c.getSystemService(NotificationManager::class.java).notify(ID, build(c)) }
        }

        fun stop(c: Context) {
            runCatching { c.getSystemService(NotificationManager::class.java).cancel(ID) }
            c.stopService(Intent(c, WalkService::class.java))
        }
    }
}
