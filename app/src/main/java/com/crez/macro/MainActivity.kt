// language: Kotlin, file: MainActivity.kt, target: Android 8+ (API 26+)
// [crez]
package com.crez.macro

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Injector.init(this)
        val d = resources.displayMetrics.density
        val pad = (16 * d).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad) }

        val script = EditText(this).apply {
            setText(Cfg.script(this@MainActivity)); minLines = 8; gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            hint = "tap x y hold wait\nswipe x1 y1 x2 y2 dur wait"
        }
        val loops = EditText(this).apply {
            setText(Cfg.loops(this@MainActivity).toString()); inputType = InputType.TYPE_CLASS_NUMBER
            hint = "повторов (0 = бесконечно)"
        }
        val status = TextView(this).apply { text = Injector.status }
        Injector.onChange = { runOnUiThread { status.text = Injector.status } }

        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }
        fun save() = Cfg.save(this, script.text.toString(), loops.text.toString().toIntOrNull() ?: 0)

        // [crez]
        root.addView(TextView(this).apply { text = "Макрос (tap/swipe, мс):" })
        root.addView(script, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(loops)
        root.addView(status)
        root.addView(btn("1. Подключить Shizuku") { Injector.connect(this) })
        root.addView(btn("2. Включить службу (Спец. возможности)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(btn("3. Сохранить и показать плавающую кнопку") {
            save()
            val svc = MacroService.inst
            if (svc == null) Toast.makeText(this, "Сначала включи службу Macro Overlay", Toast.LENGTH_LONG).show()
            else { svc.showButton(); moveTaskToBack(true) }
        })
        root.addView(btn("Скрыть кнопку") { MacroService.inst?.hideButton() })
        setContentView(root)
    }

    override fun onDestroy() { Injector.onChange = null; super.onDestroy() }
}
// [crez]
