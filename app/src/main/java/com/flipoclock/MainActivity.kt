package com.flipoclock

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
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
        if (savedInstanceState == null) {
            fragmentManager.beginTransaction().replace(R.id.container, PrefsFragment()).commit()
        }
    }

    class PrefsFragment : PreferenceFragment() {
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
        }
    }
}
