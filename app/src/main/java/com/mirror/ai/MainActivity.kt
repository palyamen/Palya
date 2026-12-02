package com.mirror.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mirror.ai.core.AgentRegistry
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private var paused = false
    private lateinit var systemStatus: TextView
    private lateinit var pauseButton: Button
    private lateinit var serverAddress: EditText
    private lateinit var connectionStatus: TextView

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 15, 20)
        window.navigationBarColor = Color.rgb(18, 15, 20)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(Color.rgb(18, 15, 20))
        }
        val scroll = ScrollView(this).apply { addView(page) }

        page.addView(label("M I R R O R", 29, Color.rgb(224, 177, 99), true))
        page.addView(label("MULTI-MIND AI SYSTEM", 12, Color.LTGRAY, true, 8))
        page.addView(panel("СИСТЕМА", "Прототип запущен. Облачный ИИ пока не подключён."))
        systemStatus = label("Состояние: готова к настройке", 14, Color.rgb(220, 205, 185), false, 8)
        page.addView(systemStatus)

        pauseButton = Button(this).apply {
            text = "Приостановить интерфейс"
            setOnClickListener { togglePause() }
        }
        page.addView(pauseButton)

        page.addView(label("ПОДКЛЮЧЕНИЕ К СЕРВЕРУ", 17, Color.rgb(224, 177, 99), true, 22))
        serverAddress = EditText(this).apply {
            hint = "https://адрес-твоего-сервера"
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        page.addView(serverAddress)
        page.addView(Button(this).apply {
            text = "Проверить сервер"
            setOnClickListener { checkServer() }
        })
        connectionStatus = label("Сервер не проверен", 13, Color.LTGRAY, false, 4)
        page.addView(connectionStatus)

        page.addView(label("СОВЕТ ИНТЕЛЛЕКТОВ", 17, Color.rgb(224, 177, 99), true, 22))
        AgentRegistry.all.forEach { agent ->
            page.addView(panel(agent.id.name, agent.title + "\n" + agent.responsibility))
        }

        page.addView(label("ПРАВИЛА САМОСТОЯТЕЛЬНОСТИ", 17, Color.rgb(224, 177, 99), true, 22))
        page.addView(panel("Под контролем пользователя",
            "Отправка сообщений, трата денег, изменение аккаунтов и удаление данных требуют отдельного разрешения."))
        page.addView(panel("Текущие ограничения",
            "Кнопка паузы пока управляет только состоянием интерфейса. Проверка сервера работает после его безопасного HTTPS-развёртывания. Подключённой модели ИИ ещё нет."))

        setContentView(scroll)
    }

    private fun togglePause() {
        paused = !paused
        systemStatus.text = if (paused) "Состояние интерфейса: приостановлено" else "Состояние: готова к настройке"
        pauseButton.text = if (paused) "Возобновить интерфейс" else "Приостановить интерфейс"
    }

    private fun checkServer() {
        val base = serverAddress.text.toString().trim().trimEnd('/')
        if (!base.startsWith("https://") || base.length < 12) {
            connectionStatus.text = "Укажи полный HTTPS-адрес сервера"
            return
        }
        connectionStatus.text = "Проверяю соединение…"
        Thread {
            var result = "Не удалось связаться с сервером"
            var color = Color.rgb(230, 150, 130)
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$base/health").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                if (connection.responseCode == 200) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    if (json.optString("service") == "MIRROR API" && json.optString("status") == "ok") {
                        result = if (json.optBoolean("ai_connected", false)) {
                            "Сервер MIRROR доступен. ИИ подключён."
                        } else {
                            "Сервер MIRROR доступен. Модель ИИ ещё не подключена."
                        }
                        color = Color.rgb(150, 205, 160)
                    } else {
                        result = "Ответ получен, но формат MIRROR API не распознан"
                    }
                } else {
                    result = "Сервер ответил: HTTP ${connection.responseCode}"
                }
            } catch (e: Exception) {
                result = "Ошибка соединения: проверь адрес и доступность сервера"
            } finally {
                connection?.disconnect()
            }
            runOnUiThread {
                connectionStatus.text = result
                connectionStatus.setTextColor(color)
            }
        }.start()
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
            setPadding(dp(16), dp(13), dp(16), dp(13))
            setBackgroundColor(Color.rgb(35, 29, 37))
            val title = TextView(this@MainActivity).apply {
                text = heading
                textSize = 15f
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
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = dp(10)
            layoutParams = params
        }
}
