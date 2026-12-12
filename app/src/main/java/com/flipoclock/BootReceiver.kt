package com.flipoclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.preference.PreferenceManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (PreferenceManager.getDefaultSharedPreferences(c).getBoolean("auto_on", false)) {
            try { c.startForegroundService(Intent(c, AutoOnService::class.java)) } catch (_: Exception) { }
        }
    }
}
