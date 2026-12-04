package com.cybertron.recomplabs

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = 0xFF080D16.toInt()
        val surface = 0xFF121D2A.toInt()
        val text = 0xFFEAF1F8.toInt()
        val muted = 0xFF9AAABD.toInt()
        val cyan = 0xFF55D9D0.toInt()
        val orange = 0xFFFFBD69.toInt()
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.setBackgroundColor(bg)

        fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                this.text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            }
        fun card() = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = GradientDrawable().apply {
                setColor(surface)
                cornerRadius = dp(14).toFloat()
            }
        }
        fun addGap(parent: LinearLayout, child: android.view.View, bottom: Int) {
            parent.addView(child, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(bottom) })
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(bg)
        }
        addGap(page, label("CYBERTRON RECOMP LABS", 24f, text, true), 8)
        addGap(page, label("EARLY ANDROID LAUNCHER • VERSION 0.8.0", 11f, cyan, true), 6)
        addGap(page, label("PC COMPATIBILITY • ANDROID ARM64", 12f, muted, true), 20)

        val status = card()
        addGap(status, label("CURRENT DEVELOPMENT ROUTE", 12f, cyan, true), 10)
        addGap(status, label("Windows PC version → Wine-compatible runtime → ARM64 translation → Vulkan", 15f, text, true), 10)
        addGap(status, label("APP STATUS: This launcher opens. The game does not boot yet; the compatibility runtime is not integrated.", 13f, orange, true), 0)
        addGap(page, status, 16)

        val note = card()
        addGap(note, label("GAME FILES", 12f, cyan, true), 8)
        addGap(note, label("A future game-import feature will let you select your own Windows PC game installation. Game files stay on your device and are never included in this APK or the repository.", 13f, text), 0)
        addGap(page, note, 16)

        val performance = card()
        addGap(performance, label("PERFORMANCE PLAN", 12f, cyan, true), 8)
        addGap(performance, label("Testing will measure CPU and GPU load, graphics-driver compatibility, shader compilation, frame pacing, memory use, and thermal behaviour. The 18–22 FPS goal is experimental, not guaranteed.", 13f, text), 0)
        addGap(page, performance, 16)

        val legal = card()
        addGap(legal, label("THIRD-PARTY COMPONENTS", 12f, cyan, true), 8)
        addGap(legal, label("Only components with compatible licences may be bundled. Required licence agreements must be shown for user acceptance; the app will not sign or accept agreements automatically.", 13f, text), 0)
        addGap(page, legal, 16)

        addGap(page, label("Explore. Experiment. Recompile.", 12f, muted, true), 0)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(page)
        }
        setContentView(scroll)
    }
}
