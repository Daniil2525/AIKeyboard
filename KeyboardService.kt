package ai.keyboard

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.*
import kotlinx.coroutines.*

class KeyboardService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
    private val prefs by lazy { getSharedPreferences("s", MODE_PRIVATE) }
    private var version by mutableIntStateOf(0)
    private var secret by mutableStateOf(false)
    private var status by mutableStateOf("")
    private var result by mutableStateOf<String?>(null)
    private var source = ""
    private var selected = false
    private var job: Job? = null

    override fun onCreate() {
        super.onCreate(); saved.performRestore(null); registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }
    override fun onCreateInputView(): View {
        window.window!!.decorView.let { it.setViewTreeLifecycleOwner(this); it.setViewTreeSavedStateRegistryOwner(this) }
        return ComposeView(this).apply { setContent { Content() } }
    }
    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val type = info.inputType and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION)
        secret = type in listOf(0x81, 0x91, 0xe1, 0x12) // поля паролей
        reset(); version++
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }
    override fun onFinishInputView(finishing: Boolean) {
        reset(); registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE); super.onFinishInputView(finishing)
    }
    override fun onDestroy() { registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY); super.onDestroy() }
    private fun reset() { job?.cancel(); result = null; status = ""; source = "" }

    private fun run(index: Int) {
        val ic = currentInputConnection ?: return
        if (secret) return
        reset()
        val sel = ic.getSelectedText(0)?.toString().orEmpty()
        selected = sel.isNotEmpty()
        source = if (selected) sel else ic.getTextBeforeCursor(2000, 0)?.toString().orEmpty()
        if (source.isBlank()) { status = "Сначала введите текст"; return }
        val task = tasks[index].second.ifEmpty { prefs.getString("custom", "").orEmpty() }
        if (task.isBlank()) { status = "Задайте свой запрос в приложении"; return }
        status = "ИИ думает…"
        job = lifecycleScope.launch {
            try {
                val out = askAi(prefs.getString("url", DEFAULT_URL)!!, prefs.getString("key", "")!!,
                    prefs.getString("model", "qwen-plus")!!, task, source)
                result = if (index == 5) "${source.trimEnd()} $out" else out
                status = ""
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { status = e.message ?: "Нет соединения" }
        }
    }
    private fun apply(text: String) {
        val ic = currentInputConnection ?: return
        val now = if (selected) ic.getSelectedText(0) else ic.getTextBeforeCursor(source.length, 0)
        if (now?.toString() != source) { reset(); status = "Текст изменился, повторите"; return }
        ic.beginBatchEdit()
        if (!selected) ic.deleteSurroundingText(source.length, 0)
        ic.commitText(text, 1)
        ic.endBatchEdit()
        reset()
    }
    private fun enter() {
        val o = currentInputEditorInfo.imeOptions
        val a = o and EditorInfo.IME_MASK_ACTION
        if (o and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0 && a > EditorInfo.IME_ACTION_NONE)
            currentInputConnection?.performEditorAction(a)
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    @Composable private fun Content() {
        val skin = remember(version) { skins[prefs.getInt("theme", 0)] }
        val h = remember(version) { prefs.getInt("h", 46) }
        val vib = remember(version) { prefs.getBoolean("vib", true) }
        Column(Modifier.background(skin.bg).navigationBarsPadding()) {
            if (secret) Text("Поле пароля: ИИ выключен", Modifier.padding(10.dp), color = skin.text)
            else Row(Modifier.horizontalScroll(rememberScrollState())) {
                tasks.forEachIndexed { i, t -> TextButton({ run(i) }) { Text("✦ ${t.first}", color = skin.text) } }
            }
            if (status.isNotEmpty()) Text(status, Modifier.padding(8.dp), color = skin.text)
            result?.let { r ->
                Text(r, Modifier.heightIn(max = 90.dp).verticalScroll(rememberScrollState()).padding(8.dp), color = skin.text)
                Row { TextButton({ apply(r) }) { Text("Вставить", color = skin.text) }
                    TextButton({ reset() }) { Text("Отмена", color = skin.text) } }
            }
            Keyboard(skin, h, vib, { currentInputConnection?.commitText(it, 1) },
                { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }, { enter() })
        }
    }
}
