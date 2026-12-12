package com.flipoclock

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Weather {
    @Volatile var temp: String? = null
    private var last = 0L

    fun refresh(ctx: Context) {
        val now = System.currentTimeMillis()
        if (now - last < 30 * 60_000L) return
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        last = now
        val app = ctx.applicationContext
        Thread {
            try {
                val lm = app.getSystemService(LocationManager::class.java)
                val loc = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
                if (loc == null) { last = 0L; return@Thread }
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}&current=temperature_2m")
                val con = url.openConnection() as HttpURLConnection
                con.connectTimeout = 8000; con.readTimeout = 8000
                val j = JSONObject(con.inputStream.bufferedReader().readText())
                temp = "${Math.round(j.getJSONObject("current").getDouble("temperature_2m"))}°C"
            } catch (_: Exception) { last = 0L }
        }.start()
    }
}
