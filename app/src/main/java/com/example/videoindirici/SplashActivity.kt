package com.example.videoindirici

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            background = grad(36)
            scaleX = 0.5f; scaleY = 0.5f; alpha = 0f
        }
        val title = TextView(this).apply {
            text = "Universal\nVideo Downloader"
            textSize = 26f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(28), 0, dp(8)); alpha = 0f
        }
        val tag = TextView(this).apply {
            text = "Her siteden, tek dokunuşla indir"
            textSize = 14f; setTextColor(MUTED); alpha = 0f
        }
        val spin = ProgressBar(this).apply {
            indeterminateTintList = ColorStateList.valueOf(C2); alpha = 0f
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(BG)
            addView(logo, LinearLayout.LayoutParams(dp(150), dp(150)))
            addView(title, LinearLayout.LayoutParams(W, W))
            addView(tag, LinearLayout.LayoutParams(W, W))
            addView(spin, LinearLayout.LayoutParams(dp(32), dp(32)).apply { topMargin = dp(40) })
        })

        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700).start()
        listOf(title, tag, spin).forEach { it.animate().alpha(1f).setStartDelay(400).setDuration(600).start() }

        val h = Handler(Looper.getMainLooper())
        val t0 = System.currentTimeMillis()
        val tick = object : Runnable {
            override fun run() {
                if (App.finished && System.currentTimeMillis() - t0 > 1600) {
                    startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                    finish()
                } else h.postDelayed(this, 150)
            }
        }
        h.post(tick)
    }
}
