package com.dvlvnt.bant.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*
import java.util.Calendar

@Composable
fun HomeScreen(
    sessions: List<Session>, settings: Settings, activeWalk: Boolean,
    onStart: (Program) -> Unit, onOpenWalk: () -> Unit, onHistory: () -> Unit, onSettings: () -> Unit,
) {
    val now = System.currentTimeMillis()
    val today = sessions.filter { dayStart(it.start) == dayStart(now) }
    val tKm = today.sumOf { it.km }; val tKcal = today.sumOf { it.kcal }; val tSec = today.sumOf { it.sec }
    val st = streak(sessions, settings.goalKm, now)

    LazyColumn(
        Modifier.fillMaxSize().background(B.bg).systemBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                N("BANT", 34.sp, B.chalk, FontWeight.ExtraBold, Modifier.weight(1f))
                IconBtn(Icons.Rounded.BarChart, "Geçmiş", B.sub, onClick = onHistory)
                IconBtn(Icons.Rounded.Tune, "Ayarlar", B.sub, onClick = onSettings)
            }
        }
        if (activeWalk) item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(B.red).clickable(onClick = onOpenWalk).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T("Yürüyüş sürüyor", 18.sp, B.chalk, FontWeight.SemiBold, Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = B.chalk)
            }
        }
        item { TodayCard(tKm, settings.goalKm, tKcal, tSec, st) }
        item { WeekStrip(sessions, settings.goalKm) }
        item { Spacer(Modifier.height(6.dp)); T("Yürüyüşe başla", 15.sp, B.sub, FontWeight.SemiBold) }
        items(Programs.all, key = { it.id }) { p -> ProgramCard(p, settings.maxKmh, enabled = !activeWalk) { onStart(p) } }
    }
}

@Composable
private fun TodayCard(km: Double, goal: Double, kcal: Double, sec: Int, streak: Int) {
    val f by animateFloatAsState((km / goal).toFloat().coerceIn(0f, 1f), tween(1200, easing = FastOutSlowInEasing), label = "g")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(B.card).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 12.dp.toPx(); val r = size.minDimension / 2 - w / 2
                val tl = Offset(center.x - r, center.y - r); val sz = Size(r * 2, r * 2)
                drawArc(B.card2, 135f, 270f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
                if (f > 0) drawArc(if (f >= 1f) B.chalk else B.red, 135f, 270f * f, false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                N(fmtKm(km), 36.sp)
                T("/ ${fmtKmh(goal).removeSuffix(",0")} km", 13.sp, B.sub)
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            T(when { f >= 1f -> "Bugünün hedefi tamam"; km > 0 -> "Bugün"; else -> "Bugün henüz yürümedin" }, 16.sp, B.chalk, FontWeight.SemiBold)
            Stat("${kcal.toInt()}", "kcal")
            Stat(fmtMinTr(sec), "yürüyüş")
            Stat(if (streak > 0) "$streak gün" else "—", "seri")
        }
    }
}

@Composable
private fun Stat(v: String, l: String) = Row(verticalAlignment = Alignment.Bottom) {
    N(v, 22.sp); Spacer(Modifier.width(6.dp)); T(l, 13.sp, B.sub, modifier = Modifier.padding(bottom = 3.dp))
}

/** Bu haftanın 7 günü: hedefe göre çubuklar */
@Composable
private fun WeekStrip(sessions: List<Session>, goal: Double) {
    val cal = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    }
    val monday = dayStart(cal.timeInMillis)
    val todayStart = dayStart(System.currentTimeMillis())
    val days = (0 until 7).map { i ->
        val d = dayStart(monday + i * 86_400_000L + 3_600_000L)
        d to sessions.filter { dayStart(it.start) == d }.sumOf { it.km }
    }
    val labels = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(B.card).padding(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            T("Bu hafta", 15.sp, B.chalk, FontWeight.SemiBold, Modifier.weight(1f))
            N("${fmtKm(days.sumOf { it.second })} km", 20.sp, B.sub)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            days.forEachIndexed { i, (d, km) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val f = (km / goal).toFloat().coerceIn(0f, 1.25f) / 1.25f
                    Canvas(Modifier.width(18.dp).height(64.dp)) {
                        drawRoundRect(B.card2, cornerRadius = CornerRadius(5.dp.toPx()))
                        if (f > 0) {
                            val h = size.height * f
                            drawRoundRect(if (km >= goal) B.chalk else B.red, Offset(0f, size.height - h), Size(size.width, h), CornerRadius(5.dp.toPx()))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    T(labels[i], 12.sp, if (d == todayStart) B.chalk else B.dim, if (d == todayStart) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}

/** Program kartı: hız profili küçük bir grafikle görünür */
@Composable
private fun ProgramCard(p: Program, maxKmh: Double, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(B.card).clickable(enabled = enabled, onClick = onClick)
            .padding(start = 18.dp, top = 16.dp, bottom = 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            N(p.name, 24.sp, if (enabled) B.chalk else B.dim)
            T(p.about, 14.sp, B.sub)
            if (p.segs.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                val top = (p.segs.maxOf { it.kmh }).coerceAtLeast(1.0)
                Canvas(Modifier.fillMaxWidth().height(26.dp)) {
                    var x = 0f
                    val tot = p.totalMin.toFloat()
                    for (s in p.segs) {
                        val w = size.width * s.min / tot
                        val h = size.height * (s.kmh / top).toFloat().coerceIn(0.15f, 1f)
                        drawRect(if (s.kmh >= top * 0.99) B.red else B.line, Offset(x, size.height - h), Size((w - 1.5f).coerceAtLeast(1f), h))
                        x += w
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(50)).background(if (enabled) B.red else B.card2), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, "Başlat", tint = B.chalk, modifier = Modifier.size(30.dp))
        }
    }
}
