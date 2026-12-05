package com.dvlvnt.bant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.data.*

@Composable
fun SettingsScreen(profile: Profile, s: Settings, onSave: (Settings) -> Unit, onProfile: () -> Unit, onTestVoice: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(B.bg).systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Geri", B.chalk, onClick = onBack)
            N("Ayarlar", 32.sp, B.chalk, FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(B.card).clickable(onClick = onProfile).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                T("Profil ve günlük hedef", 16.sp, B.chalk, FontWeight.SemiBold)
                T("${if (profile.male) "Erkek" else "Kadın"} · ${profile.age} yaş · ${fmtKmh(profile.kg).removeSuffix(",0")} kg · ${profile.cm} cm · hedef ${fmtKmh(s.goalKm).removeSuffix(",0")} km", 13.sp, B.sub)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = B.sub)
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(B.card).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T("Sesli koç", 16.sp, B.chalk, FontWeight.SemiBold)
                T("Hız değişimleri, dakika bilgisi ve hedef duyuruları", 13.sp, B.sub)
            }
            Switch(s.voice, { onSave(s.copy(voice = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = B.red, checkedThumbColor = B.chalk, uncheckedTrackColor = B.card2, uncheckedThumbColor = B.dim, uncheckedBorderColor = B.line))
        }
        Spacer(Modifier.height(8.dp))
        Ghost("Sesi dene", Modifier.fillMaxWidth(), onClick = onTestVoice)
        Spacer(Modifier.height(20.dp))
        T("Dakika duyurusu", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp))
        val ann = listOf(0, 5, 10)
        Seg2(listOf("Kapalı", "5 dk", "10 dk"), ann.indexOf(s.announceEvery).coerceAtLeast(0), { onSave(s.copy(announceEvery = ann[it])) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        T("+ / − bir basışta", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp))
        val steps = listOf(0.1, 0.5, 1.0)
        Seg2(listOf("0,1", "0,5", "1,0"), steps.indexOf(s.step).coerceAtLeast(0), { onSave(s.copy(step = steps[it])) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        T("Bandın kumandası her basışta hızı ne kadar değiştiriyorsa onu seç.", 12.sp, B.dim)
        Spacer(Modifier.height(20.dp))
        T("Bandın en yüksek hızı", 14.sp, B.sub, FontWeight.Medium); Spacer(Modifier.height(6.dp))
        val mx = listOf(6.0, 8.0, 10.0, 12.0)
        Seg2(mx.map { "${it.toInt()}" }, mx.indexOf(s.maxKmh).coerceAtLeast(0), { onSave(s.copy(maxKmh = mx[it])) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(30.dp))
        T("Kalori, ACSM yürüme formülüyle kilo, hız, yaş ve cinsiyete göre tahmin edilir. Adım sayısı boy ve hızdan hesaplanır; saatinin ölçtüğünden biraz farklı olabilir.", 12.sp, B.dim, lh = 17.sp)
        Spacer(Modifier.height(30.dp))
    }
}
