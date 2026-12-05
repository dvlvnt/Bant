package com.dvlvnt.bant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*

/** İlk açılış ve profil düzenleme */
@Composable
fun ProfileForm(
    initial: Profile, initialGoal: Double, title: String, sub: String, button: String,
    onDone: (Profile, Double) -> Unit,
) {
    var male by remember { mutableStateOf(initial.male) }
    var age by remember { mutableStateOf(initial.age.toString()) }
    var kg by remember { mutableStateOf(fmtKmh(initial.kg).removeSuffix(",0")) }
    var cm by remember { mutableStateOf(initial.cm.toString()) }
    var goal by remember { mutableStateOf(fmtKmh(initialGoal).removeSuffix(",0")) }
    var err by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().background(B.bg).systemBarsPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        N(title, 44.sp, B.chalk, FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        T(sub, 16.sp, B.sub, lh = 22.sp)
        Spacer(Modifier.height(26.dp))
        T("Cinsiyet", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp))
        Seg2(listOf("Erkek", "Kadın"), if (male) 0 else 1, { male = it == 0 }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) { T("Yaş", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp)); NumField(age, { age = it }, "yaş") }
            Column(Modifier.weight(1f)) { T("Kilo", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp)); NumField(kg, { kg = it }, "kg") }
            Column(Modifier.weight(1f)) { T("Boy", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp)); NumField(cm, { cm = it }, "cm") }
        }
        Spacer(Modifier.height(22.dp))
        T("Günlük hedef", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp))
        val opts = listOf("2", "3", "4", "5")
        Seg2(opts.map { "$it km" }, opts.indexOf(goal), { goal = opts[it] }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NumField(goal, { goal = it }, "km / gün", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        T("Kalori ve adım bu bilgilerle hesaplanır. Bilgiler sadece bu telefonda kalır.", 13.sp, B.dim, lh = 18.sp)
        err?.let { Spacer(Modifier.height(10.dp)); T(it, 14.sp, B.red, FontWeight.SemiBold) }
        Spacer(Modifier.height(24.dp))
        BigBtn(button, B.red, B.chalk, Modifier.fillMaxWidth()) {
            val a = age.toIntOrNull(); val k = parseNum(kg); val c = cm.toIntOrNull(); val g = parseNum(goal)
            err = when {
                a == null || a !in 10..100 -> "Yaşı kontrol et."
                k == null || k !in 30.0..250.0 -> "Kiloyu kontrol et."
                c == null || c !in 120..230 -> "Boyu kontrol et."
                g == null || g <= 0 || g > 50 -> "Hedefi kontrol et."
                else -> { onDone(Profile(male, a, k, c), g); null }
            }
        }
    }
}
