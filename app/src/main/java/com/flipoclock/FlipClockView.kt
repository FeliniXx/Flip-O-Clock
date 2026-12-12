package com.flipoclock

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.View
import kotlin.math.max
import kotlin.math.min

/** Relógio flip desenhado em Canvas: cartões pretos, dígitos brancos, animação de placa girando. */
class FlipClockView(ctx: Context) : View(ctx) {
    var groups = 2
        set(v) {
            if (v != field) {
                field = v
                cur = IntArray(v * 2) { -1 }
                old = IntArray(v * 2) { -1 }
                flipping = BooleanArray(v * 2)
                invalidate()
            }
        }
    var stacked = false
        set(v) { if (v != field) { field = v; invalidate() } }

    private var cur = IntArray(6) { -1 }
    private var old = IntArray(6) { -1 }
    private var flipping = BooleanArray(6)
    private var t = 1f
    private var anim: ValueAnimator? = null

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.FILL }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE }
    private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = resources.getFont(R.font.stardos_stencil_bold)
    }
    private val bounds = Rect()

    fun setDigits(d: IntArray, animate: Boolean) {
        if (d.size != groups * 2) return
        anim?.removeAllListeners(); anim?.cancel()
        flipping.fill(false)
        var any = false
        for (i in d.indices) {
            if (cur[i] != d[i]) {
                old[i] = if (cur[i] < 0) d[i] else cur[i]
                cur[i] = d[i]
                if (animate && old[i] != cur[i]) { flipping[i] = true; any = true }
            }
        }
        if (any) {
            anim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 480
                addUpdateListener { t = it.animatedValue as Float; invalidate() }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: Animator) { flipping.fill(false); t = 1f; invalidate() }
                })
                start()
            }
        } else invalidate()
    }

    override fun onDraw(c: Canvas) {
        val n = groups
        val st = stacked && height > width
        val ratio = 1.38f; val inner = 0.08f; val gg = 0.38f; val vg = 0.2f
        val uw = if (st) 2 + inner else n * (2 + inner) + (n - 1) * gg
        val uh = if (st) n * ratio + (n - 1) * vg else ratio
        val w = min(width / uw, height / uh) * 0.96f
        val h = w * ratio
        val x0 = (width - uw * w) / 2f
        val y0 = (height - uh * w) / 2f
        for (g in 0 until n) for (k in 0..1) {
            val x = if (st) x0 + k * (1 + inner) * w else x0 + g * ((2 + inner) + gg) * w + k * (1 + inner) * w
            val y = if (st) y0 + g * (h + vg * w) else y0
            card(c, g * 2 + k, x, y, w, h)
        }
        if (!st) for (g in 0 until n - 1) {
            val cx = x0 + g * ((2 + inner) + gg) * w + (2 + inner) * w + gg * w / 2f
            c.drawCircle(cx, y0 + h * 0.34f, w * 0.055f, white)
            c.drawCircle(cx, y0 + h * 0.66f, w * 0.055f, white)
        }
    }

    private fun card(c: Canvas, i: Int, x: Float, y: Float, w: Float, h: Float) {
        val cy = y + h / 2f
        val fl = flipping[i]
        half(c, cur[i], x, y, w, h, true)
        half(c, if (fl) old[i] else cur[i], x, y, w, h, false)
        if (fl) {
            if (t < 0.5f) {
                val s = 1f - 2f * t
                if (s > 0.01f) { c.save(); c.scale(1f, s, x, cy); half(c, old[i], x, y, w, h, true); c.restore() }
            } else {
                val s = 2f * t - 1f
                if (s > 0.01f) { c.save(); c.scale(1f, s, x, cy); half(c, cur[i], x, y, w, h, false); c.restore() }
            }
        }
        val g = w * 0.012f
        val lw = max(1f, w * 0.008f)
        c.drawRect(x, cy - g, x + w, cy + g, fill)
        c.drawRect(x, cy - g - lw, x + w, cy - g, white)
        c.drawRect(x, cy + g, x + w, cy + g + lw, white)
    }

    private fun half(c: Canvas, d: Int, x: Float, y: Float, w: Float, h: Float, top: Boolean) {
        val cy = y + h / 2f
        val r = w * 0.09f
        edge.strokeWidth = max(2f, w * 0.02f)
        c.save()
        if (top) c.clipRect(x - 4f, y - 4f, x + w + 4f, cy) else c.clipRect(x - 4f, cy, x + w + 4f, y + h + 4f)
        c.drawRoundRect(x, y, x + w, y + h, r, r, fill)
        c.drawRoundRect(x, y, x + w, y + h, r, r, edge)
        if (d >= 0) {
            txt.textSize = w * 1.25f
            txt.getTextBounds("0", 0, 1, bounds)
            c.drawText(d.toString(), x + w / 2f, cy - (bounds.top + bounds.bottom) / 2f, txt)
        }
        c.restore()
    }
}
