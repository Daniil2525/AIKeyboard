package ai.keyboard

import java.net.*
import kotlinx.coroutines.*
import org.json.*

val tasks = listOf(
    "Исправить" to "Исправь ошибки, сохрани язык и смысл.",
    "Улучшить" to "Улучши текст, сохрани язык.",
    "Перефразировать" to "Перефразируй на том же языке.",
    "Перевести" to "Переведи: русский или украинский на английский, другие языки на русский.",
    "Сократить" to "Сократи на том же языке.",
    "Продолжить" to "Продолжи текст. Выведи только продолжение.",
    "Ответить" to "Напиши ответ на это сообщение на его языке.",
    "Деловой стиль" to "Перепиши в деловом стиле на том же языке.",
    "Мой запрос" to "")

suspend fun askAi(url: String, key: String, model: String, task: String, text: String): String = withContext(Dispatchers.IO) {
    require(url.startsWith("https://")) { "Нужен адрес https://" }
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 15000; c.readTimeout = 60000
        c.setRequestProperty("Content-Type", "application/json")
        if (key.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $key")
        fun msg(role: String, content: String) = JSONObject().put("role", role).put("content", content)
        val body = JSONObject().put("model", model).put("messages",
            JSONArray().put(msg("system", "$task Верни только готовый текст.")).put(msg("user", text)))
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        check(c.responseCode in 200..299) { "Ошибка сервера ${c.responseCode}" }
        JSONObject(c.inputStream.bufferedReader().readText()).getJSONArray("choices")
            .getJSONObject(0).getJSONObject("message").getString("content").trim()
    } finally { c.disconnect() }
}
const val DEFAULT_URL = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1/chat/completions"
