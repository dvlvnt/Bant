package com.dvlvnt.bant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(sessions: List<Session>, onDelete: (Session) -> Unit, onBack: () -> Unit) {
    val tr = Locale("tr")
    var sel by remember { mutableStateOf<Session?>(null) }
    // son 8 hafta
    val weekMs = 7 * 86_400_000L
    val monday = Calendar.getInstance().apply { firstDayOfWeek = Calendar.MONDAY; set(Calendar.DAY_OF_WEEK, Calendar.MONDAY) }.timeInMillis.let { dayStart(it) }
    val weeks = (7 downTo 0).map { k ->
        val a = monday - k * weekMs; val b = a + weekMs
        a to sessions.filter { it.start in a until b }.sumOf { it.km }
    }
    val monthKey = SimpleDateFormat("yyyyMM", tr)
    val months = sessions.groupBy { monthKey.format(Date(it.start)) }.toSortedMap(compareByDescending { it })

    LazyColumn(
        Modifier.fillMaxSize().background(B.bg).systemBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Geri", B.chalk, onClick = onBack)
                N("Geçmiş", 32.sp, B.chalk, FontWeight.ExtraBold)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(B.card).padding(16.dp)) {
                T("Son 8 hafta · km", 14.sp, B.sub, FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                val top = (weeks.maxOf { it.second }).coerceAtLeast(1.0)
                Row(Modifier.fillMaxWidth().height(130.dp), verticalAlignment = Alignment.Bottom) {
                    weeks.forEachIndexed { i, (a, km) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (km > 0) N(fmtKmh(km).removeSuffix(",0"), 14.sp, if (i == 7) B.chalk else B.sub)
                            Canvas(Modifier.width(22.dp).height(86.dp)) {
                                val hh = size.height * (km / top).toFloat()
                                drawRoundRect(B.card2, cornerRadius = CornerRadius(5.dp.toPx()))
                                if (km > 0) drawRoundRect(if (i == 7) B.red else B.chalk.copy(alpha = 0.55f), Offset(0f, size.height - hh), Size(size.width, hh), CornerRadius(5.dp.toPx()))
                            }
                            Spacer(Modifier.height(4.dp))
                            T(SimpleDateFormat("d MMM", tr).format(Date(a)), 10.sp, B.dim)
                        }
                    }
                }
            }
        }
        if (sessions.isEmpty()) item { T("Henüz kayıtlı yürüyüş yok. İlk yürüyüşünü bitirince burada görünür.", 15.sp, B.sub, lh = 21.sp) }
        months.forEach { (k, list) ->
            item(key = "m$k") {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    N(SimpleDateFormat("MMMM yyyy", tr).format(Date(list.first().start)).replaceFirstChar { it.uppercase(tr) }, 22.sp, B.chalk, modifier = Modifier.weight(1f))
                    T("${fmtKm(list.sumOf { it.km })} km · ${list.sumOf { it.kcal }.toInt()} kcal", 13.sp, B.sub)
                }
            }
            items(list, key = { it.start }) { s ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(B.card).clickable { sel = s }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        T(SimpleDateFormat("d MMM EEE · HH:mm", tr).format(Date(s.start)), 15.sp, B.chalk, FontWeight.SemiBold)
                        T("${Programs.byId(s.program).name} · ${fmtMinTr(s.sec)} · ${s.steps} adım", 13.sp, B.sub)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        N("${fmtKm(s.km)} km", 22.sp)
                        T("${s.kcal.toInt()} kcal", 12.sp, B.sub)
                    }
                }
            }
        }
    }
    sel?.let { s ->
        AlertDialog({ sel = null },
            confirmButton = { TextButton({ sel = null }) { T("Kapat", 16.sp, B.chalk, FontWeight.SemiBold) } },
            dismissButton = { TextButton({ onDelete(s); sel = null }) { T("Sil", 16.sp, B.red, FontWeight.SemiBold) } },
            title = { N(SimpleDateFormat("d MMMM, HH:mm", tr).format(Date(s.start)), 26.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    T("Program: ${Programs.byId(s.program).name}", 15.sp, B.sub)
                    T("Süre: ${fmtDur(s.sec)}", 15.sp, B.sub)
                    T("Mesafe: ${fmtKm(s.km)} km", 15.sp, B.sub)
                    T("Ortalama hız: ${fmtKmh(if (s.sec > 0) s.km / (s.sec / 3600.0) else 0.0)} km/sa", 15.sp, B.sub)
                    T("Kalori: ${s.kcal.toInt()} kcal · Adım: ${s.steps}", 15.sp, B.sub)
                }
            }, containerColor = B.card2)
    }
}
