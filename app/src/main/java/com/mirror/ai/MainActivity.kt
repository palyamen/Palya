package com.mirror.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mirror.ai.core.AgentRegistry

class MainActivity : Activity() {
    private var paused = false
    private lateinit var systemStatus: TextView
    private lateinit var pauseButton: Button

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
        page.addView(panel("СИСТЕМА", "Прототип запущен на устройстве. Подключение облачного ИИ ещё не настроено."))
        systemStatus = label("Состояние: готова к настройке", 14, Color.rgb(220, 205, 185), false, 8)
        page.addView(systemStatus)

        pauseButton = Button(this).apply {
            text = "Приостановить систему"
            setOnClickListener { togglePause() }
        }
        page.addView(pauseButton)

        page.addView(label("СОВЕТ ИНТЕЛЛЕКТОВ", 17, Color.rgb(224, 177, 99), true, 22))
        AgentRegistry.all.forEach { agent ->
            page.addView(panel(agent.id.name, agent.title + "\n" + agent.responsibility))
        }

        page.addView(label("ПРАВИЛА САМОСТОЯТЕЛЬНОСТИ", 17, Color.rgb(224, 177, 99), true, 22))
        page.addView(panel("Под контролем пользователя",
            "Отправка сообщений, трата денег, изменение аккаунтов и удаление данных требуют отдельного разрешения."))
        page.addView(panel("Следующий этап",
            "Подключить сервер, модель ИИ, управляемую память и журнал действий. Сейчас эти функции ещё не подключены."))

        setContentView(scroll)
    }

    private fun togglePause() {
        paused = !paused
        systemStatus.text = if (paused) "Состояние: приостановлена" else "Состояние: готова к настройке"
        pauseButton.text = if (paused) "Возобновить систему" else "Приостановить систему"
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
