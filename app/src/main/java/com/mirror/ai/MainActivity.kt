package com.mirror.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private var paused = false
    private var conversationId: String? = null
    private lateinit var systemStatus: TextView
    private lateinit var pauseButton: Button
    private lateinit var serverAddress: EditText
    private lateinit var accessToken: EditText
    private lateinit var messageInput: EditText
    private lateinit var chatOutput: TextView
    private lateinit var sendQuickButton: Button
    private lateinit var sendFullButton: Button

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 15, 20)
        window.navigationBarColor = Color.rgb(18, 15, 20)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(Color.rgb(18, 15, 20))
        }
        val scroll = ScrollView(this).apply { addView(page) }

        page.addView(label("M I R R O R", 29, Color.rgb(224, 177, 99), true))
        page.addView(label("MULTI-MIND AI SYSTEM", 12, Color.LTGRAY, true, 4))
        page.addView(panel("ASTRA", "Главный интеллект и координатор пяти специализированных модулей."))
        systemStatus = label("Система ожидает подключения сервера", 13, Color.LTGRAY, false, 4)
        page.addView(systemStatus)

        pauseButton = Button(this).apply {
            text = "Приостановить отправку"
            setOnClickListener { togglePause() }
        }
        page.addView(pauseButton)

        page.addView(label("СЕРВЕР", 16, Color.rgb(224, 177, 99), true, 20))
        serverAddress = field("HTTPS-адрес сервера, например https://mirror.example.com", false)
        serverAddress.setText(getSharedPreferences("mirror", MODE_PRIVATE).getString("server", ""))
        page.addView(serverAddress)

        page.addView(label("КЛЮЧ ДОСТУПА", 13, Color.LTGRAY, true, 10))
        accessToken = field("Токен MIRROR API", true)
        page.addView(accessToken)
        page.addView(Button(this).apply {
            text = "Проверить сервер"
            setOnClickListener { checkServer() }
        })

        page.addView(label("ЧАТ С ASTRA", 16, Color.rgb(224, 177, 99), true, 20))
        chatOutput = TextView(this).apply {
            text = "Здесь появятся ответы ASTRA. Для работы нужны размещённый сервер и настроенная на нём языковая модель."
            textSize = 14f
            setTextColor(Color.rgb(225, 220, 215))
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(35, 29, 37))
        }
        page.addView(chatOutput, matchWrap())
        messageInput = field("Напиши сообщение ASTRA…", false).apply {
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        page.addView(messageInput)
        sendQuickButton = Button(this).apply {
            text = "Отправить ASTRA"
            setOnClickListener { sendMessage("quick") }
        }
        page.addView(sendQuickButton)
        sendFullButton = Button(this).apply {
            text = "Спросить весь совет интеллектов"
            setOnClickListener { sendMessage("full") }
        }
        page.addView(sendFullButton)

        page.addView(label("СОВЕТ ИНТЕЛЛЕКТОВ", 16, Color.rgb(224, 177, 99), true, 22))
        listOf(
            "LOGIC" to "Аналитик: логика, факты и расчёты.",
            "SKEPTIC" to "Критик: ошибки, слабые места и риски.",
            "CREATOR" to "Изобретатель: идеи и альтернативы.",
            "ARCHIVIST" to "Хранитель: контекст и история проекта.",
            "STRATEGIST" to "Стратег: планы и последствия."
        ).forEach { page.addView(panel(it.first, it.second)) }

        page.addView(panel("БЕЗОПАСНОСТЬ",
            "Ключ языковой модели хранится только на сервере. Приложение использует отдельный токен доступа. Соединение разрешено только по HTTPS."))
        setContentView(scroll)
    }

    private fun field(hintText: String, secret: Boolean): EditText =
        EditText(this).apply {
            hint = hintText
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            inputType = if (secret) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            }
            setBackgroundColor(Color.rgb(42, 36, 44))
        }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = dp(10) }

    private fun togglePause() {
        paused = !paused
        systemStatus.text = if (paused) "Отправка сообщений приостановлена" else "Система готова к подключению"
        pauseButton.text = if (paused) "Возобновить отправку" else "Приостановить отправку"
        setSendEnabled(!paused)
    }

    private fun setSendEnabled(enabled: Boolean) {
        if (::sendQuickButton.isInitialized) sendQuickButton.isEnabled = enabled
        if (::sendFullButton.isInitialized) sendFullButton.isEnabled = enabled
    }

    private fun serverBase(): String? {
        val base = serverAddress.text.toString().trim().trimEnd('/')
        if (!base.startsWith("https://") || base.length < 12) return null
        return base
    }

    private fun checkServer() {
        val base = serverBase()
        if (base == null) {
            systemStatus.text = "Укажи полный HTTPS-адрес сервера"
            return
        }
        getSharedPreferences("mirror", MODE_PRIVATE).edit().putString("server", base).apply()
        systemStatus.text = "Проверяю сервер…"
        Thread {
            var result = "Сервер недоступен. Проверь адрес и настройки."
            var good = false
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$base/health").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                if (connection.responseCode == 200) {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    if (json.optString("service") == "MIRROR API" && json.optString("status") == "ok") {
                        good = true
                        result = if (json.optBoolean("ai_configured", false)) {
                            "Сервер и модель ИИ настроены."
                        } else {
                            "Сервер доступен, но модель или ключи ещё не настроены."
                        }
                    } else {
                        result = "Получен неизвестный ответ сервера."
                    }
                } else {
                    result = "Ответ сервера: HTTP ${connection.responseCode}"
                }
            } catch (_: Exception) {
                result = "Не удалось подключиться по HTTPS."
            } finally {
                connection?.disconnect()
            }
            runOnUiThread {
                systemStatus.text = result
                systemStatus.setTextColor(if (good) Color.rgb(150, 205, 160) else Color.LTGRAY)
            }
        }.start()
    }

    private fun sendMessage(mode: String) {
        if (paused) return
        val base = serverBase()
        val token = accessToken.text.toString().trim()
        val message = messageInput.text.toString().trim()
        if (base == null) {
            systemStatus.text = "Сначала укажи HTTPS-адрес сервера"
            return
        }
        if (token.isEmpty()) {
            systemStatus.text = "Введи токен доступа MIRROR"
            return
        }
        if (message.isEmpty()) {
            systemStatus.text = "Напиши сообщение ASTRA"
            return
        }
        getSharedPreferences("mirror", MODE_PRIVATE).edit().putString("server", base).apply()
        setSendEnabled(false)
        systemStatus.text = "ASTRA обрабатывает запрос…"
        appendChat("\n\nТы: $message\n\nASTRA: думаю…")
        Thread {
            var result: String
            var newConversation: String? = conversationId
            try {
                val connection = (URL("$base/v1/chat").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 90000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Authorization", "Bearer $token")
                }
                val payload = JSONObject().apply {
                    put("message", message)
                    put("mode", mode)
                    conversationId?.let { put("conversation_id", it) }
                }
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code in 200..299) {
                    val json = JSONObject(body)
                    newConversation = json.optString("conversation_id").takeIf { it.isNotBlank() }
                    val consulted = json.optJSONArray("consulted_agents")
                    val names = mutableListOf<String>()
                    if (consulted != null) {
                        for (i in 0 until consulted.length()) names.add(consulted.optString(i))
                    }
                    result = json.optString("answer", "Пустой ответ сервера")
                    if (names.isNotEmpty()) result += "\n\nСоветовали: " + names.joinToString(", ")
                } else {
                    val detail = try { JSONObject(body).optString("detail") } catch (_: Exception) { "" }
                    result = when (code) {
                        401 -> "Токен доступа не принят. Проверь его."
                        503 -> "Сервер ещё не настроен: нужны ключ модели и токен."
                        else -> "Ошибка сервера HTTP $code. $detail"
                    }
                }
                connection.disconnect()
            } catch (_: Exception) {
                result = "Не удалось связаться с сервером. Проверь подключение к интернету и адрес."
            }
            runOnUiThread {
                conversationId = newConversation
                appendChat("\n\nASTRA: $result")
                systemStatus.text = "Готова" 
                setSendEnabled(!paused)
                messageInput.text.clear()
            }
        }.start()
    }

    private fun appendChat(text: String) {
        chatOutput.append(text)
    }

    private fun label(textValue: String, size: Int, color: Int, bold: Boolean, top: Int = 0): TextView =
        TextView(this).apply {
            text = textValue
            textSize = size.toFloat()
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(4), dp(top), dp(4), dp(10))
        }

    private fun panel(heading: String, body: String): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            setBackgroundColor(Color.rgb(35, 29, 37))
            val title = TextView(this@MainActivity).apply {
                text = heading
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.rgb(224, 177, 99))
            }
            val description = TextView(this@MainActivity).apply {
                text = body
                textSize = 13f
                setTextColor(Color.rgb(220, 215, 210))
                setPadding(0, dp(5), 0, 0)
            }
            addView(title)
            addView(description)
            layoutParams = matchWrap()
        }
}
