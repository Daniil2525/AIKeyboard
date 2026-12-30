package ai.keyboard

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay

class Skin(val name: String, top: Long, bottom: Long, key: Long, text: Long) {
    val bg = Brush.verticalGradient(listOf(Color(top), Color(bottom)))
    val key = Color(key); val text = Color(text)
}
val skins = listOf(
    Skin("Midnight",0xFF0B1026,0xFF141B3C,0xFF252E5A,0xFFFFFFFF), Skin("Cyber Blue",0xFF001B2E,0xFF003049,0xFF005F8A,0xFF7DF9FF),
    Skin("Neon Purple",0xFF14002B,0xFF2A0052,0xFF4B1C85,0xFFF0C6FF), Skin("Arctic",0xFFDDEFF7,0xFFC4DFEC,0xFFFFFFFF,0xFF123247),
    Skin("Matrix",0xFF000000,0xFF001A05,0xFF06290E,0xFF39FF6A), Skin("Glass",0xFF52667A,0xFF2C3A4A,0x40FFFFFF,0xFFFFFFFF),
    Skin("Minimal Black",0xFF000000,0xFF000000,0xFF161616,0xFFEEEEEE), Skin("Aurora",0xFF0B3D3A,0xFF2B1B54,0x3344FFC2,0xFFE8FFF7),
    Skin("Deep Space",0xFF05010F,0xFF1B1040,0xFF2A2255,0xFFCFD3FF), Skin("Electric",0xFF0A0A23,0xFF1A1AFF,0xFF2B2BD6,0xFFFFF35C),
    Skin("White Clean",0xFFF2F2F2,0xFFE4E4E4,0xFFFFFFFF,0xFF111111), Skin("Gradient Flow",0xFFFF5F6D,0xFF5B4BDB,0x40FFFFFF,0xFFFFFFFF),
    Skin("Dark Pro",0xFF1E1F22,0xFF18191B,0xFF33353A,0xFFE6E6E6), Skin("Crystal",0xFFB8C6FF,0xFFFBC2EB,0x99FFFFFF,0xFF2D2253),
    Skin("RGB Gaming",0xFF3A0000,0xFF00103A,0xFF15331A,0xFFFFFFFF))

private val langs = listOf(
    "EN" to listOf("q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"),
    "RU" to listOf("й ц у к е н г ш щ з х ъ", "ф ы в а п р о л д ж э", "я ч с м и т ь б ю ё"),
    "UK" to listOf("й ц у к е н г ш щ з х ї", "ф і в а п р о л д ж є", "ґ я ч с м и т ь б ю"))
private val symbols = listOf("@ # ₴ € $ % & * - +", "( ) \" ' ’ : ; ! ? /", "[ ] { } < > = _ \\ |")
private val emoji = listOf("😀 😂 🥹 😍 😘 😎 🤔 😴", "😢 😭 😡 🥳 🤝 👍 👎 🙏", "❤️ 🔥 ✨ 🎉 💯 ✅ 👀 💪")

@Composable
fun Keyboard(s: Skin, height: Int, vibrate: Boolean, onText: (String) -> Unit, onDelete: () -> Unit, onEnter: () -> Unit) {
    var lang by remember { mutableIntStateOf(1) }
    var page by remember { mutableIntStateOf(0) }
    var shift by remember { mutableStateOf(false) }
    val rows = when (page) { 1 -> symbols; 2 -> emoji; else -> langs[lang].second }
    Column(Modifier.fillMaxWidth().padding(3.dp)) {
        (listOf("1 2 3 4 5 6 7 8 9 0") + rows).forEachIndexed { i, row ->
            Row(Modifier.fillMaxWidth()) {
                if (i == 3) Key("⇧", s, height, vibrate, 1.4f, active = shift) { shift = !shift }
                row.split(" ").forEach { c ->
                    val out = if (shift && page == 0) c.uppercase() else c
                    Key(out, s, height, vibrate) { onText(out); shift = false }
                }
                if (i == 3) Key("⌫", s, height, vibrate, 1.4f, repeat = true, click = onDelete)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Key(if (page == 0) "?123" else "ABC", s, height, vibrate, 1.5f) { page = if (page == 0) 1 else 0 }
            Key("🌐 ${langs[lang].first}", s, height, vibrate, 1.6f) { lang = (lang + 1) % 3; page = 0 }
            Key(",", s, height, vibrate) { onText(",") }
            Key("␣", s, height, vibrate, 4f) { onText(" ") }
            Key(".", s, height, vibrate) { onText("."); shift = true }
            Key("😀", s, height, vibrate) { page = 2 }
            Key("⏎", s, height, vibrate, 1.5f, click = onEnter)
        }
    }
}

@Composable
private fun RowScope.Key(label: String, s: Skin, h: Int, vib: Boolean, w: Float = 1f,
                         active: Boolean = false, repeat: Boolean = false, click: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, label = "key")
    val view = LocalView.current
    val action by rememberUpdatedState(click)
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) { repeated = false; if (repeat) { delay(400); while (true) { repeated = true; action(); delay(50) } } }
    }
    Box(Modifier.weight(w).height(h.dp).padding(2.dp).scale(scale).clip(RoundedCornerShape(9.dp))
        .background(if (active) s.text.copy(alpha = 0.3f) else s.key)
        .clickable(source, null) {
            if (vib) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (!repeated) action(); repeated = false
        }, Alignment.Center) { Text(label, color = s.text, fontSize = 18.sp, maxLines = 1) }
}
