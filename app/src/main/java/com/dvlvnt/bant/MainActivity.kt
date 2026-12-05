package com.dvlvnt.bant

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*
import com.dvlvnt.bant.svc.Walk
import com.dvlvnt.bant.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Walk.init(this)
        setContent { App(this) }
    }
}

private enum class Scr { Home, Walk, History, Settings, Profile }

@Composable
private fun App(act: MainActivity) {
    var hasProfile by remember { mutableStateOf(Store.hasProfile(act)) }
    var profile by remember { mutableStateOf(Store.profile(act)) }
    var settings by remember { mutableStateOf(Store.settings(act)) }
    var sessions by remember { mutableStateOf(Store.sessions(act)) }
    val live by Walk.live.collectAsState()
    var scr by remember { mutableStateOf(if (Walk.live.value.active) Scr.Walk else Scr.Home) }
    var done by remember { mutableStateOf<Session?>(null) }
    var pendingProg by remember { mutableStateOf<Program?>(null) }

    fun saveSettings(s: Settings) { Store.saveSettings(act, s); settings = s }

    fun go(p: Program) {
        val start = settings.maxKmh.coerceAtMost(3.0)
        Walk.start(act, p.id, if (p.segs.isEmpty()) start else p.segs.first().kmh)
        scr = Scr.Walk
    }

    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingProg?.let { go(it) }; pendingProg = null
    }

    if (!hasProfile) {
        ProfileForm(profile, settings.goalKm, "Merhaba", "Bant, koşu bandında yürüyüşünü sayar, sesle yönlendirir ve günlük hedefini takip eder. Önce seni tanıyalım.", "Başla") { p, g ->
            Store.saveProfile(act, p); profile = p; saveSettings(settings.copy(goalKm = g)); hasProfile = true
        }
        return
    }

    when (scr) {
        Scr.Home -> HomeScreen(
            sessions, settings, live.active,
            onStart = { p ->
                if (Build.VERSION.SDK_INT >= 33) { pendingProg = p; notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS) } else go(p)
            },
            onOpenWalk = { scr = Scr.Walk },
            onHistory = { scr = Scr.History },
            onSettings = { scr = Scr.Settings },
        )
        Scr.Walk -> {
            BackHandler { scr = Scr.Home }
            if (!live.active) LaunchedEffect(Unit) { scr = Scr.Home }
            else WalkScreen(live, settings, ::saveSettings,
                onBack = { scr = Scr.Home },
                onFinish = {
                    done = Walk.stop()
                    sessions = Store.sessions(act)
                    scr = Scr.Home
                })
        }
        Scr.History -> {
            BackHandler { scr = Scr.Home }
            HistoryScreen(sessions, onDelete = { Store.deleteSession(act, it.start); sessions = Store.sessions(act) }, onBack = { scr = Scr.Home })
        }
        Scr.Settings -> {
            BackHandler { scr = Scr.Home }
            SettingsScreen(profile, settings, ::saveSettings, onProfile = { scr = Scr.Profile },
                onTestVoice = { Walk.say("Merhaba Levent. Hızı dört buçuk yap, iyi yürüyüşler.", false) }, onBack = { scr = Scr.Home })
        }
        Scr.Profile -> {
            BackHandler { scr = Scr.Settings }
            ProfileForm(profile, settings.goalKm, "Profil", "Kalori ve adım hesabı için.", "Kaydet") { p, g ->
                Store.saveProfile(act, p); profile = p; saveSettings(settings.copy(goalKm = g)); scr = Scr.Settings
            }
        }
    }

    // bitiş özeti
    LaunchedEffect(live.active) { if (!live.active) sessions = Store.sessions(act) }
    done?.let { s ->
        AlertDialog({ done = null },
            confirmButton = { TextButton({ done = null }) { T("Tamam", 16.sp, B.chalk, FontWeight.SemiBold) } },
            title = { N("Eline sağlık", 30.sp, B.chalk, FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row { Sum(fmtKm(s.km), "km", Modifier.weight(1f)); Sum(fmtDur(s.sec), "süre", Modifier.weight(1f)) }
                    Row { Sum("${s.kcal.toInt()}", "kcal", Modifier.weight(1f)); Sum("${s.steps}", "adım", Modifier.weight(1f)) }
                    val today = sessions.filter { dayStart(it.start) == dayStart(System.currentTimeMillis()) }.sumOf { it.km }
                    T(if (today >= settings.goalKm) "Bugünün hedefi tamam." else "Hedefe ${fmtKm(settings.goalKm - today)} km kaldı.", 15.sp, B.sub)
                }
            }, containerColor = B.card2)
    }
}

@Composable
private fun Sum(v: String, l: String, m: Modifier) = Column(m) { N(v, 30.sp); T(l, 13.sp, B.sub) }
