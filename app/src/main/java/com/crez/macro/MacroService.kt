// language: Kotlin, file: MacroService.kt, target: Android 8+ (API 26+)
// [crez]
package com.crez.macro

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import java.util.concurrent.Executors
import kotlin.math.abs

class MacroService : AccessibilityService() {
    companion object { @Volatile var inst: MacroService? = null }

    private val h = Handler(Looper.getMainLooper())
    private val exec = Executors.newSingleThreadExecutor()
    private var btn: TextView? = null
    private var steps = emptyList<Step>()
    private var idx = 0
    private var loopsLeft = 0
    @Volatile private var running = false

    override fun onServiceConnected() { inst = this }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() { stopMacro() }
    override fun onUnbind(i: Intent?): Boolean { hideButton(); inst = null; return super.onUnbind(i) }

    // [crez]
    fun showButton() {
        if (btn != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density
        val size = (56 * d).toInt()
        val b = TextView(this).apply {
            text = "▶"; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xAA1E88E5.toInt()) }
        }
        val p = WindowManager.LayoutParams(
            size, size, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = (24 * d).toInt(); p.y = (200 * d).toInt()
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = p.x; oy = p.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (abs(dx) > 10 * d || abs(dy) > 10 * d) moved = true
                    if (moved) { p.x = ox + dx.toInt(); p.y = oy + dy.toInt(); wm.updateViewLayout(b, p) }
                }
                MotionEvent.ACTION_UP -> if (!moved) toggle()
            }
            true
        }
        wm.addView(b, p); btn = b
    }

    fun hideButton() {
        stopMacro()
        btn?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        btn = null
    }

    // [crez]
    private fun toggle() { if (running) stopMacro() else startMacro() }

    private fun startMacro() {
        steps = Cfg.parse(Cfg.script(this))
        if (steps.isEmpty()) return
        loopsLeft = Cfg.loops(this)
        idx = 0; running = true
        btn?.text = "■"
        next()
    }

    private fun stopMacro() {
        running = false
        h.removeCallbacksAndMessages(null)
        btn?.text = "▶"
    }

    private fun next() {
        if (!running) return
        if (idx >= steps.size) {
            idx = 0
            if (loopsLeft > 0 && --loopsLeft == 0) { stopMacro(); return }
        }
        val s = steps[idx++]
        val wait = when (s) { is Step.Tap -> s.wait; is Step.Swipe -> s.wait }

        val inj = Injector.svc
        if (inj != null) {
            exec.execute {
                try {
                    when (s) {
                        is Step.Tap -> inj.tap(s.x, s.y, s.hold.toInt())
                        is Step.Swipe -> inj.swipe(s.x1, s.y1, s.x2, s.y2, s.dur.toInt())
                    }
                } catch (_: Throwable) {}
                if (running) h.postDelayed({ next() }, wait)
            }
            return
        }

        val path = Path()
        val dur = when (s) {
            is Step.Tap -> { path.moveTo(s.x, s.y); s.hold }
            is Step.Swipe -> { path.moveTo(s.x1, s.y1); path.lineTo(s.x2, s.y2); s.dur }
        }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, dur.coerceAtLeast(1)))
            .build()
        val cb = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(x: GestureDescription?) { h.postDelayed({ next() }, wait) }
            override fun onCancelled(x: GestureDescription?) { h.postDelayed({ next() }, wait) }
        }
        if (!dispatchGesture(g, cb, null)) stopMacro()
    }
}
// [crez]
