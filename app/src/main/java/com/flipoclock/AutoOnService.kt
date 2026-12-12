package com.flipoclock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.preference.PreferenceManager
import java.util.Calendar

/** Serviço em primeiro plano: ao apagar a tela, abre o relógio (AlwaysOnActivity). */
class AutoOnService : Service() {
    private val handler = Handler(Looper.getMainLooper())

    private val rx = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (AlwaysOnActivity.showing) return
            handler.postDelayed({ launch() }, 500)
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerReceiver(rx, IntentFilter(Intent.ACTION_SCREEN_OFF))
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("auto", "Ativação automática", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "auto")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Flip O'Clock ativo")
            .setContentText("Exibe o relógio ao apagar a tela")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(rx) } catch (_: Exception) { }
        super.onDestroy()
    }

    private fun inWin(s: Int, e: Int, h: Int): Boolean =
        if (s == e) true else if (s < e) h in s until e else (h >= s || h < e)

    private fun launch() {
        val sp = PreferenceManager.getDefaultSharedPreferences(this)
        if (!sp.getBoolean("auto_on", false)) return
        if (AlwaysOnActivity.showing) return
        val pm = getSystemService(PowerManager::class.java)
        if (pm.isInteractive) return
        if (sp.getBoolean("auto_charging", false)) {
            val b = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if ((b?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) == 0) return
        }
        if (sp.getBoolean("schedule", false)) {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (!inWin(sp.getString("sch_start", "20")!!.toInt(), sp.getString("sch_end", "7")!!.toInt(), h)) return
        }
        try {
            startActivity(Intent(this, AlwaysOnActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        } catch (_: Exception) { }
    }
}
