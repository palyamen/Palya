package com.mirror.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val memoryFile = "mirror_memory.json"
    private lateinit var output: TextView
    private lateinit var input: EditText
    private lateinit var memoryStatus: TextView
    private lateinit var scroll: ScrollView
    private var history = JSONArray()

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 15, 20)
        window.navigationBarColor = Color.rgb(18, 15, 20)
        history = loadMemory()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(22))
            setBackgroundColor(Color.rgb(18, 15, 20))
        }
        scroll = ScrollView(this)
        scroll.addView(page)

        page.addView(text("M I R R O R", 28, Color.rgb(224, 177, 99), true, Gravity.CENTER))
        page.addView(text("АВТОНОМНОЕ ЛОКАЛЬНОЕ ЯДРО", 12, Color.LTGRAY, true, Gravity.CENTER))
        page.addView(panel("ASTRA · ГЛАВНЫЙ ИНТЕЛЛЕКТ",
            "Координация пяти модулей: LOGIC, SKEPTIC, CREATOR, ARCHIVIST и STRATEGIST."))
        page.addView(panel("БЕЗ СЕРВЕРА И ПАРОЛЕЙ",
            "Приложение не запрашивает адрес сервера, API-ключ или регистрацию. Основные данные хранятся прямо в памяти приложения."))
        memoryStatus = text("", 13, Color.rgb(160, 205, 170), false, Gravity.CENTER)
        page.addView(memoryStatus)

        page.addView(text("ЛОКАЛЬНАЯ ПАМЯТЬ", 15, Color.rgb(224, 177, 99), true, Gravity.CENTER))
        output = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(232, 226, 220))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(35, 29, 37))
            text = renderHistory()
        }
        page.addView(output, LinearLayout.LayoutParams(-1, dp(310)))

        input = EditText(this).apply {
            hint = "Запиши мысль или задачу для памяти MIRROR…"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            textSize = 15f
            minLines = 2
            maxLines = 5
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.rgb(42, 36, 44))
        }
        page.addView(input, marginParams())

        page.addView(Button(this).apply {
            text = "СОХРАНИТЬ В ПАМЯТЬ"
            setOnClickListener { saveEntry() }
        }, marginParams())

        page.addView(Button(this).apply {
            text = "ЭКСПОРТ ПАМЯТИ"
            setOnClickListener { exportMemory() }
        }, marginParams())

        page.addView(Button(this).apply {
            text = "ОЧИСТИТЬ ЭКРАН"
            setOnClickListener { output.text = "Экран очищен. Записи в памяти не удалены." }
        }, marginParams())

        page.addView(panel("СОВЕТ ИНТЕЛЛЕКТОВ",
            "LOGIC — анализ · SKEPTIC — проверка · CREATOR — идеи · ARCHIVIST — память · STRATEGIST — планы"))
        page.addView(panel("ЧЕСТНО О ВОЗМОЖНОСТЯХ",
            "Сейчас это автономная оболочка с настоящим локальным хранилищем. Генеративная языковая модель ещё не встроена: без неё приложение не сможет вести свободный разговор на уровне ChatGPT. Я не буду выдавать сохранение текста за работающий ИИ."))
        updateMemoryStatus()
        setContentView(scroll)
    }

    private fun loadMemory(): JSONArray {
        return try {
            val f = File(filesDir, memoryFile)
            if (f.exists()) JSONArray(f.readText()) else JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun persistMemory() {
        openFileOutput(memoryFile, MODE_PRIVATE).use {
            it.write(history.toString(2).toByteArray(Charsets.UTF_8))
        }
    }

    private fun saveEntry() {
        val value = input.text.toString().trim()
        if (value.isEmpty()) {
            memoryStatus.text = "Сначала напиши, что сохранить."
            return
        }
        val entry = JSONObject().apply {
            put("id", System.currentTimeMillis().toString())
            put("time", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
            put("text", value)
            put("type", "user_memory")
        }
        history.put(entry)
        try {
            persistMemory()
            input.text.clear()
            output.text = renderHistory()
            updateMemoryStatus()
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        } catch (_: Exception) {
            memoryStatus.text = "Не удалось записать файл памяти."
        }
    }

    private fun renderHistory(): String {
        if (history.length() == 0) return "Память пока пуста. Записи будут сохраняться на этом телефоне даже после закрытия приложения."
        val lines = ArrayList<String>()
        val start = maxOf(0, history.length() - 80)
        for (i in start until history.length()) {
            val item = history.optJSONObject(i) ?: continue
            lines.add("• ${item.optString("time")}\n${item.optString("text")}")
        }
        return lines.joinToString("\n\n")
    }

    private fun updateMemoryStatus() {
        memoryStatus.text = "Сохранено записей: ${history.length()} · локально на телефоне"
    }

    private fun exportMemory() {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(android.content.Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(android.content.Intent.EXTRA_TITLE, "MIRROR-memory.json")
            }
            startActivityForResult(intent, 41)
        } catch (_: Exception) {
            memoryStatus.text = "Экспорт недоступен на этом устройстве."
        }
    }

    @Deprecated("Deprecated in Android API, retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openOutputStream(uri)?.use {
                    it.write(history.toString(2).toByteArray(Charsets.UTF_8))
                }
                memoryStatus.text = "Экспорт памяти завершён."
            } catch (_: Exception) {
                memoryStatus.text = "Не удалось экспортировать память."
            }
        }
    }

    private fun marginParams() = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = dp(9)
        bottomMargin = dp(5)
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean, gravityValue: Int) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            gravity = gravityValue
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(5), dp(8), dp(5), dp(8))
        }

    private fun panel(heading: String, body: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(13), dp(11), dp(13), dp(11))
        setBackgroundColor(Color.rgb(35, 29, 37))
        addView(text(heading, 14, Color.rgb(224, 177, 99), true, Gravity.START))
        addView(text(body, 13, Color.rgb(220, 215, 210), false, Gravity.START))
        layoutParams = marginParams()
    }
}
