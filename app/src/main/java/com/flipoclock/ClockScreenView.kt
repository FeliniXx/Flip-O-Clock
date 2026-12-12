package com.flipoclock

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.preference.PreferenceManager
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.Random
import kotlin.math.max

/** Tela completa do relógio, compartilhada pelo modo Always On (Activity) e pelo descanso de tela (DreamService). */
class ClockScreenView(ctx: Context) : FrameLayout(ctx) {
    var onExit: (() -> Unit)? = null
    var onBrightness: ((Float) -> Unit)? = null
    var onKeepAwake: ((Boolean) -> Unit)? = null

    private val sp = PreferenceManager.getDefaultSharedPreferences(ctx)
    private val handler = Handler(Looper.getMainLooper())
    private val face: Typeface = resources.getFont(R.font.stardos_stencil_bold)
    private val flip = FlipClockView(ctx)
    private val info = TextView(ctx)
    private val battery = TextView(ctx)
    private val icons = LinearLayout(ctx)
    private val content = LinearLayout(ctx)
    private val rnd = Random()
    private var tapUntil = 0L
    private var lastSlow = 0L
    private var lastShift = 0L

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    init {
        PreferenceManager.setDefaultValues(ctx, R.xml.prefs, false)
        setBackgroundColor(Color.BLACK)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(28), dp(28), dp(28), dp(28))
        for (t in listOf(info, battery)) { t.typeface = face; t.setTextColor(Color.WHITE); t.gravity = Gravity.CENTER }
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        battery.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        icons.orientation = LinearLayout.HORIZONTAL
        icons.gravity = Gravity.CENTER
        val bottom = LinearLayout(ctx)
        bottom.orientation = LinearLayout.HORIZONTAL
        bottom.gravity = Gravity.CENTER
        bottom.addView(battery)
        bottom.addView(icons)
        content.addView(info, LinearLayout.LayoutParams(-1, -2))
        content.addView(flip, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(bottom, LinearLayout.LayoutParams(-1, -2))
        addView(content, LayoutParams(-1, -1))
    }

    private val gd = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            if (sp.getString("exit", "double") == "single") onExit?.invoke()
            else { tapUntil = System.currentTimeMillis() + 5000; applyBrightness(); handler.postDelayed({ applyBrightness() }, 5100) }
            return true
        }
        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (sp.getString("exit", "double") != "single") onExit?.invoke()
            return true
        }
    })

    override fun onTouchEvent(e: MotionEvent): Boolean = gd.onTouchEvent(e)

    private val tick = object : Runnable {
        override fun run() { update(true); schedule() }
    }

    private fun schedule() {
        val step = if (sp.getBoolean("seconds", true)) 1000L else 60000L
        handler.postDelayed(tick, step - System.currentTimeMillis() % step + 15)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastSlow = 0L; lastShift = 0L
        update(false); schedule()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    private fun inWin(s: Int, e: Int, h: Int): Boolean =
        if (s == e) true else if (s < e) h in s until e else (h >= s || h < e)

    private fun update(animate: Boolean) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val is24 = sp.getBoolean("format24", true)
        var hr = cal.get(if (is24) Calendar.HOUR_OF_DAY else Calendar.HOUR)
        if (!is24 && hr == 0) hr = 12
        val sec = sp.getBoolean("seconds", true)
        flip.groups = if (sec) 3 else 2
        flip.stacked = sp.getBoolean("stacked", false)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        val d = if (sec) intArrayOf(hr / 10, hr % 10, m / 10, m % 10, s / 10, s % 10)
                else intArrayOf(hr / 10, hr % 10, m / 10, m % 10)
        flip.setDigits(d, animate)
        if (lastSlow == 0L || now - lastSlow > 15000L) { lastSlow = now; slow(cal, is24, now) }
    }

    private fun slow(cal: Calendar, is24: Boolean, now: Long) {
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val on = !sp.getBoolean("schedule", false) ||
            inWin(sp.getString("sch_start", "20")!!.toInt(), sp.getString("sch_end", "7")!!.toInt(), hour)
        content.visibility = if (on) VISIBLE else INVISIBLE
        onKeepAwake?.invoke(on)

        val parts = ArrayList<String>()
        if (sp.getBoolean("show_date", true)) {
            val loc = Locale.getDefault()
            parts.add(SimpleDateFormat(DateFormat.getBestDateTimePattern(loc, "EEEdMMM"), loc).format(cal.time).uppercase(loc))
        }
        if (!is24) parts.add(if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM")
        if (sp.getBoolean("show_weather", false)) {
            Weather.refresh(context)
            Weather.temp?.let { parts.add(it) }
        }
        if (sp.getBoolean("show_alarm", true)) {
            context.getSystemService(AlarmManager::class.java).nextAlarmClock?.let {
                parts.add("ALARME " + DateFormat.format(if (is24) "HH:mm" else "h:mm a", it.triggerTime))
            }
        }
        info.text = parts.joinToString("  •  ")

        if (sp.getBoolean("show_battery", true)) {
            val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val ch = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
            battery.text = if (lvl >= 0) "${lvl * 100 / scale}%" + (if (ch) "  CARREGANDO" else "") else ""
        } else battery.text = ""

        icons.removeAllViews()
        if (sp.getBoolean("show_notifs", true)) {
            FlipNotificationListener.inst?.icons(6)?.forEach { dr ->
                val iv = ImageView(context)
                iv.setImageDrawable(dr)
                iv.setColorFilter(Color.WHITE)
                val lp = LinearLayout.LayoutParams(dp(24), dp(24))
                lp.marginStart = dp(14)
                icons.addView(iv, lp)
            }
        }

        applyBrightness(hour)

        if (now - lastShift > 60000L) {
            lastShift = now
            if (sp.getBoolean("pixel_shift", true)) {
                val r = dp(24)
                content.translationX = (rnd.nextInt(2 * r + 1) - r).toFloat()
                content.translationY = (rnd.nextInt(2 * r + 1) - r).toFloat()
            } else { content.translationX = 0f; content.translationY = 0f }
        }
    }

    private fun applyBrightness(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        var b = (sp.getString("brightness", "0.10") ?: "0.10").toFloat()
        if (sp.getBoolean("night_dim", false) &&
            inWin(sp.getString("night_start", "22")!!.toInt(), sp.getString("night_end", "6")!!.toInt(), hour)) b = 0.01f
        if (System.currentTimeMillis() < tapUntil) b = max(b, 0.6f)
        onBrightness?.invoke(b)
    }
}
