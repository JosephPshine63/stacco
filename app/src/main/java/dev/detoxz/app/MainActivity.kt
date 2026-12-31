package dev.detoxz.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val button = Button(this).apply {
            setText(R.string.open_accessibility)
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        val wrap = FrameLayout.LayoutParams.WRAP_CONTENT
        val layout = FrameLayout(this)
        layout.addView(button, FrameLayout.LayoutParams(wrap, wrap, Gravity.CENTER))
        setContentView(layout)
    }
}
