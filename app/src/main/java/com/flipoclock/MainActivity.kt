package com.flipoclock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.preference.PreferenceFragment
import android.preference.PreferenceManager
import android.provider.Settings
import android.widget.Button

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PreferenceManager.setDefaultValues(this, R.xml.prefs, false)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.btn_start).setOnClickListener {
            startActivity(Intent(this, AlwaysOnActivity::class.java))
        }
        findViewById<Button>(R.id.btn_dream).setOnClickListener {
            try { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
            catch (e: Exception) { startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        }
        if (savedInstanceState == null) {
            fragmentManager.beginTransaction().replace(R.id.container, PrefsFragment()).commit()
        }
    }

    override fun onResume() {
        super.onResume()
        val on = PreferenceManager.getDefaultSharedPreferences(this).getBoolean("auto_on", false)
        if (on && Settings.canDrawOverlays(this)) {
            try { startForegroundService(Intent(this, AutoOnService::class.java)) } catch (_: Exception) { }
        }
    }

    class PrefsFragment : PreferenceFragment() {
        private fun openOverlaySettings() {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + activity.packageName)))
        }

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            addPreferencesFromResource(R.xml.prefs)
            findPreference("notif_access").setOnPreferenceClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); true
            }
            findPreference("show_weather").setOnPreferenceChangeListener { _, v ->
                if (v == true && activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 1)
                }
                true
            }
            findPreference("overlay_perm").setOnPreferenceClickListener { openOverlaySettings(); true }
            findPreference("battery_perm").setOnPreferenceClickListener {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); true
            }
            findPreference("auto_on").setOnPreferenceChangeListener { _, v ->
                val a = activity
                if (v == true) {
                    if (!Settings.canDrawOverlays(a)) openOverlaySettings()
                    try { a.startForegroundService(Intent(a, AutoOnService::class.java)) } catch (_: Exception) { }
                } else {
                    a.stopService(Intent(a, AutoOnService::class.java))
                }
                true
            }
        }
    }
}
