// [crez]
package com.crez.macro

import android.content.Context

sealed class Step {
    data class Tap(val x: Float, val y: Float, val hold: Long, val wait: Long) : Step()
    data class Swipe(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val dur: Long, val wait: Long) : Step()
}

object Cfg {
    private const val P = "macro"
    // формат строк: tap x y hold_ms wait_ms | swipe x1 y1 x2 y2 dur_ms wait_ms | # комментарий
    const val DEFAULT = "# координаты: Для разработчиков -> Положение указателя\n" +
        "tap 1800 900 40 120\ntap 1650 700 40 300\n"

    fun script(c: Context): String = c.getSharedPreferences(P, 0).getString("script", DEFAULT)!!
    fun loops(c: Context): Int = c.getSharedPreferences(P, 0).getInt("loops", 0) // 0 = бесконечно
    fun save(c: Context, script: String, loops: Int) =
        c.getSharedPreferences(P, 0).edit().putString("script", script).putInt("loops", loops).apply()

    fun parse(text: String): List<Step> = text.lines().mapNotNull { raw ->
        val t = raw.trim().split(Regex("\\s+"))
        try {
            when (t[0].lowercase()) {
                "tap" -> Step.Tap(t[1].toFloat(), t[2].toFloat(), t[3].toLong(), t[4].toLong())
                "swipe" -> Step.Swipe(t[1].toFloat(), t[2].toFloat(), t[3].toFloat(), t[4].toFloat(), t[5].toLong(), t[6].toLong())
                else -> null
            }
        } catch (e: Exception) { null }
    }
}
// [crez]
