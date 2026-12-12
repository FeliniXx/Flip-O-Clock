package com.flipoclock

import android.service.dreams.DreamService

class FlipDreamService : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true
        val v = ClockScreenView(this)
        v.onExit = { finish() }
        v.onBrightness = { b ->
            window?.let { w ->
                val a = w.attributes
                a.screenBrightness = b
                w.attributes = a
            }
        }
        setContentView(v)
    }
}
