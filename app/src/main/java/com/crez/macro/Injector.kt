// language: Kotlin, file: Injector.kt, Shizuku client side
// [crez]
package com.crez.macro

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object Injector {
    @Volatile var svc: IInjector? = null
    @Volatile var status: String = "Shizuku: не подключён"
    var onChange: (() -> Unit)? = null

    private var bound = false
    private var listening = false
    private var appCtx: Context? = null
    private const val REQ = 4242

    private fun set(s: String) { status = s; onChange?.invoke() }

    private val conn = object : ServiceConnection {
        override fun onServiceConnected(n: ComponentName?, b: IBinder?) {
            if (b != null && b.pingBinder()) { svc = IInjector.Stub.asInterface(b); set("Shizuku: подключён ✓") }
        }
        override fun onServiceDisconnected(n: ComponentName?) { svc = null; bound = false; set("Shizuku: связь потеряна") }
    }

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == PackageManager.PERMISSION_GRANTED) appCtx?.let { bind(it) }
        else set("Shizuku: доступ не выдан")
    }

    // [crez]
    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
        if (!listening) { Shizuku.addRequestPermissionResultListener(permListener); listening = true }
    }

    fun connect(ctx: Context) {
        init(ctx)
        if (!Shizuku.pingBinder()) { set("Shizuku: не запущен, запусти его"); return }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            if (Shizuku.shouldShowRequestPermissionRationale()) { set("Shizuku: доступ запрещён, разреши в приложении Shizuku"); return }
            set("Shizuku: жду разрешение…")
            Shizuku.requestPermission(REQ)
            return
        }
        bind(ctx)
    }

    private fun bind(ctx: Context) {
        if (bound) return
        val args = Shizuku.UserServiceArgs(ComponentName(ctx.packageName, InjectorService::class.java.name))
            .daemon(false).processNameSuffix("inj").version(1)
        Shizuku.bindUserService(args, conn)
        bound = true
        set("Shizuku: подключаюсь…")
    }
}
// [crez]
