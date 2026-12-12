package com.flipoclock

import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService

class FlipNotificationListener : NotificationListenerService() {
    companion object { @Volatile var inst: FlipNotificationListener? = null }

    override fun onListenerConnected() { inst = this }
    override fun onListenerDisconnected() { if (inst === this) inst = null }

    fun icons(max: Int): List<Drawable> {
        val seen = HashSet<String>()
        val out = ArrayList<Drawable>()
        try {
            val list = activeNotifications ?: return out
            for (s in list) {
                if (s.isOngoing || s.packageName == packageName || !seen.add(s.packageName)) continue
                s.notification.smallIcon?.loadDrawable(this)?.let { out.add(it) }
                if (out.size >= max) break
            }
        } catch (_: Exception) { }
        return out
    }
}
