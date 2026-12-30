package ai.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val p = getSharedPreferences("s", MODE_PRIVATE)
        setContent { MaterialTheme(darkColorScheme()) { Surface(Modifier.fillMaxSize()) {
            var theme by remember { mutableIntStateOf(p.getInt("theme", 0)) }
            var h by remember { mutableIntStateOf(p.getInt("h", 46)) }
            var vib by remember { mutableStateOf(p.getBoolean("vib", true)) }
            var test by remember { mutableStateOf("") }
            Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(10.dp)) {
                Text("AI Keyboard", style = MaterialTheme.typography.headlineMedium)
                Button({ startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }) { Text("1. Включить клавиатуру") }
                Button({ getSystemService(InputMethodManager::class.java).showInputMethodPicker() }) { Text("2. Выбрать по умолчанию") }
                OutlinedTextField(test, { test = it }, Modifier.fillMaxWidth(), label = { Text("Проверить ввод") })
                Text("Тема: ${skins[theme].name}")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    skins.forEachIndexed { i, s -> FilterChip(i == theme, { theme = i; p.edit().putInt("theme", i).apply() },
                        { Text(s.name) }, Modifier.padding(end = 6.dp)) }
                }
                Box(Modifier.background(skins[theme].bg)) { Keyboard(skins[theme], h, vib, {}, {}, {}) }
                Text("Высота клавиш: $h")
                Slider(h.toFloat(), { h = it.toInt(); p.edit().putInt("h", h).apply() }, valueRange = 36f..60f)
                Row { Switch(vib, { vib = it; p.edit().putBoolean("vib", it).apply() }); Text("  Вибрация") }
                Text("ИИ получает выделенный текст или до 2000 знаков перед курсором только после нажатия кнопки ✦.")
                Field("url", "Адрес API", DEFAULT_URL)
                Field("key", "Ваш API-ключ", "", true)
                Field("model", "Модель", "qwen-plus")
                Field("custom", "Мой запрос к ИИ", "")
            }
        } } }
    }
    @Composable private fun Field(name: String, label: String, default: String, hidden: Boolean = false) {
        val p = getSharedPreferences("s", MODE_PRIVATE)
        var v by remember { mutableStateOf(p.getString(name, default)!!) }
        OutlinedTextField(v, { v = it; p.edit().putString(name, it.trimStart()).apply() }, Modifier.fillMaxWidth(),
            label = { Text(label) }, visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None)
    }
}
