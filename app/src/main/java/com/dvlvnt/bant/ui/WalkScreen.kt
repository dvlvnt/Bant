package com.dvlvnt.bant.ui

import android.provider.Settings as AS
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*
import com.dvlvnt.bant.svc.Live
import com.dvlvnt.bant.svc.Walk
import kotlinx.coroutines.delay

@Composable
fun WalkScreen(live: Live, settings: Settings, onSettings: (Settings) -> Unit, onBack: () -> Unit, onFinish: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    val reduce = remember {
        runCatching { AS.Global.getFloat(ctx.contentResolver, AS.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
    var askEnd by remember { mutableStateOf(false) }
    val prog = Programs.byId(live.program)

    Column(Modifier.fillMaxSize().background(B.bg).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Geri", B.chalk, onClick = onBack)
            T(prog.name, 17.sp, B.sub, FontWeight.SemiBold, Modifier.weight(1f))
            IconBtn(if (settings.voice) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff, "Sesli koç",
                if (settings.voice) B.chalk else B.dim) {
                onSettings(settings.copy(voice = !settings.voice))
            }
        }

        // Bant + süre
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))) {
            Belt(if (live.paused) 0.0 else live.kmh, reduce, Modifier.matchParentSize())
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                N(fmtDur(live.sec), 92.sp, B.chalk, FontWeight.ExtraBold)
                if (live.paused) T("Duraklatıldı", 18.sp, B.red, FontWeight.SemiBold)
            }
            // koç mesajı
            Cue(live, Modifier.align(Alignment.BottomCenter).padding(14.dp))
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Big(fmtKm(live.km), "km"); Big("${live.kcal.toInt()}", "kcal"); Big("${live.steps.toInt()}", "adım"); Big(Calc.pace(live.kmh), "dk/km")
        }
        // günlük hedef çizgisi
        val total = live.todayBefore + live.km
        val gf by animateFloatAsState((total / settings.goalKm).toFloat().coerceIn(0f, 1f), tween(800), label = "gf")
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row { T("Günlük hedef", 13.sp, B.sub, modifier = Modifier.weight(1f)); T("${fmtKm(total)} / ${fmtKmh(settings.goalKm).removeSuffix(",0")} km", 13.sp, B.chalk, FontWeight.SemiBold) }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(B.card2)) {
                Box(Modifier.fillMaxWidth(gf).fillMaxHeight().background(if (gf >= 1f) B.chalk else B.red))
            }
        }
        if (prog.segs.isNotEmpty()) ProgramBar(prog, live)

        // hız kontrolü
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(20.dp)).background(B.card).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBtn(Icons.Rounded.Remove, "Yavaşla", B.chalk, 64.dp, B.card2) { Walk.nudge(-1) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                N(fmtKmh(live.kmh), 48.sp, B.chalk, FontWeight.ExtraBold)
                T("km/sa · banttaki hızla aynı yap", 12.sp, B.sub)
            }
            IconBtn(Icons.Rounded.Add, "Hızlan", B.chalk, 64.dp, B.card2) { Walk.nudge(1) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (live.paused) BigBtn("Devam", B.chalk, B.bg, Modifier.weight(1.4f), Icons.Rounded.PlayArrow) { Walk.resume() }
            else BigBtn("Duraklat", B.card2, B.chalk, Modifier.weight(1.4f), Icons.Rounded.Pause) { Walk.pause() }
            BigBtn("Bitir", B.red, B.chalk, Modifier.weight(1f), Icons.Rounded.Stop) { askEnd = true }
        }
    }
    if (askEnd) AlertDialog({ askEnd = false },
        confirmButton = { TextButton({ askEnd = false; onFinish() }) { T("Bitir ve kaydet", 16.sp, B.red, FontWeight.SemiBold) } },
        dismissButton = { TextButton({ askEnd = false }) { T("Devam et", 16.sp, B.sub, FontWeight.Medium) } },
        title = { N("Yürüyüş bitsin mi?", 26.sp) },
        text = { T(if (live.sec < 30) "30 saniyeden kısa yürüyüşler kaydedilmez." else "${fmtMinTr(live.sec)} · ${fmtKm(live.km)} km · ${live.kcal.toInt()} kcal", 16.sp, B.sub) },
        containerColor = B.card2)
}

@Composable
private fun Big(v: String, l: String) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    N(v, 30.sp); T(l, 12.sp, B.sub)
}

/** Kısa süre görünen koç mesajı */
@Composable
private fun Cue(live: Live, modifier: Modifier) {
    var show by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(live.cueAt) {
        if (live.cue != null && System.currentTimeMillis() - live.cueAt < 8000) { show = live.cue; delay(6500); show = null }
    }
    AnimatedVisibility(show != null, modifier, enter = slideInVertically { it } + fadeIn(), exit = fadeOut()) {
        Row(
            Modifier.clip(RoundedCornerShape(14.dp)).background(B.bg.copy(alpha = 0.92f)).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.RecordVoiceOver, null, tint = B.red, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            T(show ?: "", 15.sp, B.chalk, FontWeight.Medium)
        }
    }
}

/** Program bölümleri: şu anki bölüm, kalan süre ve sıradaki */
@Composable
private fun ProgramBar(p: Program, live: Live) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
        if (live.programDone) { T("Program tamamlandı · serbest devam", 14.sp, B.chalk, FontWeight.SemiBold); return@Column }
        val i = live.seg.coerceAtLeast(0)
        val seg = p.segs[i]
        val left = p.segStart(i + 1) - live.sec
        val next = p.segs.getOrNull(i + 1)
        Row(verticalAlignment = Alignment.Bottom) {
            N(seg.label, 22.sp, B.red, modifier = Modifier.weight(1f))
            N("${fmtDur(left.coerceAtLeast(0))} kaldı", 20.sp, B.chalk)
        }
        Spacer(Modifier.height(6.dp))
        val tot = p.totalMin * 60f
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            var x = 0f
            p.segs.forEachIndexed { k, s ->
                val w = size.width * s.min * 60 / tot
                drawRect(if (k < i) B.chalk.copy(alpha = 0.5f) else if (k == i) B.red else B.card2, Offset(x, 0f), Size((w - 2f).coerceAtLeast(1f), size.height))
                x += w
            }
            val px = size.width * (live.sec / tot).coerceIn(0f, 1f)
            drawRect(B.chalk, Offset(px - 1.5f, -3f), Size(3f, size.height + 6f))
        }
        if (next != null) { Spacer(Modifier.height(4.dp)); T("Sıradaki: ${next.label} · ${fmtKmh(next.kmh)} km/sa", 13.sp, B.sub) }
    }
}

/**
 * Yukarıdan görünen koşu bandı: kauçuk yüzey, kırmızı yan şeritler, bant hızıyla akan çizgiler.
 * Hız 0 ya da duraklatılmışsa durur.
 */
@Composable
fun Belt(kmh: Double, reduce: Boolean, modifier: Modifier) {
    var phase by remember { mutableFloatStateOf(0f) }
    val v by rememberUpdatedState(if (reduce) 0f else kmh.toFloat())
    LaunchedEffect(reduce) {
        if (reduce) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { t ->
            if (last != 0L) phase = (phase + (t - last) / 1e9f * v * 22f) % 1000f
            last = t
        }
    }
    val grain = remember { val r = java.util.Random(3); List(140) { floatArrayOf(r.nextFloat(), r.nextFloat(), 0.4f + r.nextFloat()) } }
    Canvas(modifier.background(Color(0xFF101112))) {
        val w = size.width; val h = size.height
        val shift = phase.dp.toPx()
        // kauçuk dokusu (akan)
        for (g in grain) {
            val y = (g[1] * h + shift) % h
            drawCircle(Color.White.copy(alpha = 0.05f), g[2].dp.toPx(), Offset(g[0] * w, y))
        }
        // enine çıtalar
        val gap = 34.dp.toPx()
        var y = (shift % gap) - gap
        while (y < h) {
            drawRect(Color.White.copy(alpha = 0.045f), Offset(0f, y), Size(w, 2.dp.toPx()))
            y += gap
        }
        // kırmızı yan şeritler: kesikli, akar
        val sw = 7.dp.toPx(); val seg = 64.dp.toPx(); val sg = 22.dp.toPx()
        for (sx in listOf(w * 0.14f, w * 0.86f - sw)) {
            var yy = (shift % (seg + sg)) - (seg + sg)
            while (yy < h) { drawRect(B.red, Offset(sx, yy), Size(sw, seg)); yy += seg + sg }
        }
        // üst ve alt gölge: derinlik
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent), 0f, h * 0.28f), size = Size(w, h * 0.28f))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)), h * 0.72f, h), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
    }
}
