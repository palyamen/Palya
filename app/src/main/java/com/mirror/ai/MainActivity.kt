package com.mirror.ai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 15, 20)
        window.navigationBarColor = Color.rgb(18, 15, 20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(18, 15, 20))
        }
        val title = TextView(this).apply {
            text = "M I R R O R"
            textSize = 30f
            setTextColor(Color.rgb(224, 177, 99))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "MULTI-MIND AI SYSTEM\n\nASTRA — главный интеллект\nLOGIC · SKEPTIC · CREATOR\nARCHIVIST · STRATEGIST"
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 28)
        }
        val status = TextView(this).apply {
            text = "Первый прототип интерфейса\nПодключение ИИ и памяти — следующий этап"
            textSize = 13f
            setTextColor(Color.rgb(180, 160, 140))
            gravity = Gravity.CENTER
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        setContentView(root)
    }
}
