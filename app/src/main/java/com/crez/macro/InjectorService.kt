// language: Kotlin, file: InjectorService.kt, runs in Shizuku shell process
// [crez]
package com.crez.macro

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import kotlin.system.exitProcess

class InjectorService() : IInjector.Stub() {
    private companion object {
        const val PTR_ID = 9   // отдельный id пальца макроса
        const val DEV_ID = 0
    }

    // [crez]
    private val inject: ((InputEvent) -> Boolean)? by lazy { resolve() }

    private fun resolve(): ((InputEvent) -> Boolean)? {
        for (cn in arrayOf("android.hardware.input.InputManagerGlobal", "android.hardware.input.InputManager")) {
            try {
                val c = Class.forName(cn)
                val inst = c.getDeclaredMethod("getInstance").also { it.isAccessible = true }.invoke(null)
                val m = c.methods.firstOrNull { it.name == "injectInputEvent" && it.parameterTypes.size in 2..3 } ?: continue
                return { e ->
                    val r = if (m.parameterTypes.size == 2) m.invoke(inst, e, 0) else m.invoke(inst, e, 0, -1)
                    (r as? Boolean) ?: true
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    private fun ev(action: Int, down: Long, px: Float, py: Float): MotionEvent {
        val pp = arrayOf(MotionEvent.PointerProperties().apply { id = PTR_ID; toolType = MotionEvent.TOOL_TYPE_FINGER })
        val pc = arrayOf(MotionEvent.PointerCoords().apply { x = px; y = py; pressure = 1f; size = 1f })
        val e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, 1, pp, pc, 0, 0, 1f, 1f,
            DEV_ID, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
        try { InputEvent::class.java.getMethod("setDisplayId", Int::class.javaPrimitiveType).invoke(e, 0) } catch (_: Throwable) {}
        return e
    }

    // [crez]
    override fun tap(x: Float, y: Float, holdMs: Int): Boolean {
        val f = inject ?: return false
        val t0 = SystemClock.uptimeMillis()
        val a = f(ev(MotionEvent.ACTION_DOWN, t0, x, y))
        SystemClock.sleep(holdMs.toLong().coerceAtLeast(10L))
        val b = f(ev(MotionEvent.ACTION_UP, t0, x, y))
        return a && b
    }

    override fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durMs: Int): Boolean {
        val f = inject ?: return false
        val t0 = SystemClock.uptimeMillis()
        var ok = f(ev(MotionEvent.ACTION_DOWN, t0, x1, y1))
        val steps = (durMs / 10).coerceAtLeast(1)
        for (i in 1..steps) {
            SystemClock.sleep((durMs / steps).toLong())
            val k = i.toFloat() / steps
            ok = f(ev(MotionEvent.ACTION_MOVE, t0, x1 + (x2 - x1) * k, y1 + (y2 - y1) * k)) && ok
        }
        return f(ev(MotionEvent.ACTION_UP, t0, x2, y2)) && ok
    }

    override fun destroy() { exitProcess(0) }
}
// [crez]
