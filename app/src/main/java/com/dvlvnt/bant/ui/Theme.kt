package com.dvlvnt.bant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvlvnt.bant.R

/** Renkler bandın kendisinden: kauçuk siyahı, yan şeritlerin kırmızısı, tebeşir beyazı. */
object B {
    val bg = Color(0xFF141516)
    val card = Color(0xFF1D1F21)
    val card2 = Color(0xFF26292B)
    val line = Color(0xFF33373A)
    val chalk = Color(0xFFF2EEE8)
    val sub = Color(0xFF9C978F)
    val dim = Color(0xFF5F5C58)
    val red = Color(0xFFE8352B)
    val redDeep = Color(0xFF8E1F19)
}

val Cond = FontFamily(
    Font(R.font.cond_semibold, FontWeight.SemiBold),
    Font(R.font.cond_bold, FontWeight.Bold),
    Font(R.font.cond_extrabold, FontWeight.ExtraBold),
)
val Body = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
)

/** Gövde metni */
@Composable
fun T(text: String, size: TextUnit = 15.sp, color: Color = B.chalk, weight: FontWeight = FontWeight.Normal,
      modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, lh: TextUnit = TextUnit.Unspecified) =
    Text(text, modifier, color = color, fontSize = size, fontFamily = Body, fontWeight = weight, maxLines = maxLines,
        lineHeight = lh, overflow = TextOverflow.Ellipsis)

/** Sayı / başlık: dar, sert, bant üstündeki yazılar gibi */
@Composable
fun N(text: String, size: TextUnit, color: Color = B.chalk, weight: FontWeight = FontWeight.Bold,
      modifier: Modifier = Modifier, lh: TextUnit = TextUnit.Unspecified) =
    Text(text, modifier, color = color, fontSize = size, fontFamily = Cond, fontWeight = weight, maxLines = 1,
        lineHeight = lh, style = TextStyle(fontFeatureSettings = "tnum"))

@Composable
fun BigBtn(label: String, bg: Color, fg: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, h: Dp = 60.dp, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = h).clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(10.dp)) }
        N(label, 22.sp, fg, FontWeight.Bold)
    }
}

@Composable
fun Ghost(label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = B.chalk, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, B.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        T(label, 16.sp, color, FontWeight.SemiBold)
    }
}

@Composable
fun IconBtn(icon: ImageVector, desc: String, tint: Color = B.sub, size: Dp = 48.dp, bg: Color = Color.Transparent, onClick: () -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(50)).background(bg).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
fun NumField(value: String, onChange: (String) -> Unit, unit: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(B.card2).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value, { v -> onChange(v.filter { it.isDigit() || it == ',' || it == '.' }.take(5)) }, singleLine = true,
            textStyle = TextStyle(color = B.chalk, fontSize = 26.sp, fontFamily = Cond, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(B.red),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
        T(unit, 15.sp, B.sub, FontWeight.Medium)
    }
}

@Composable
fun Seg2(options: List<String>, sel: Int, onSel: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(B.card2).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(9.dp))
                    .background(if (i == sel) B.chalk else Color.Transparent).clickable { onSel(i) },
                contentAlignment = Alignment.Center,
            ) { T(o, 16.sp, if (i == sel) B.bg else B.sub, FontWeight.SemiBold) }
        }
    }
}

fun parseNum(s: String) = s.replace(',', '.').toDoubleOrNull()
