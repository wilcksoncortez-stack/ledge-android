package com.ledge.app

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

    internal fun LedgeView.drawOverview(c: Canvas) {
        val nowMs = System.currentTimeMillis()
        val enterT = ((nowMs - panelAnimStart) / 240f).coerceIn(0f, 1f)
        val ease = 1f - (1f - enterT) * (1f - enterT)
        val panelTop = 64f - (1f - ease) * 14f
        rr(c, 96f, panelTop, 1824f, panelTop + 16f + LedgeView.CARD_H + 16f, 28f, BG, LINE, 1f)
        val y0 = panelTop + 16f
        val gap = 10f
        val weights = floatArrayOf(1.1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.05f)
        val unit = (1728f - 32f - gap * 7f) / 8.15f
        var x = 112f
        val ids = arrayOf("media", "volume", "timer", "audio", "inputs", "calendar", "shortcuts", "playstation")
        val cardStart = panelAnimStart + 60
        for (i in 0 until 8) {
            val cw = unit * weights[i]
            val lt = ((nowMs - (cardStart + i * 40L)) / 300f).coerceIn(0f, 1f)
            val ce = 1f - (1f - lt) * (1f - lt)
            val dy = -(1f - ce) * 12f
            val focused = focusId == ids[i]
            val lift = if (focused) -3f else 0f
            val l = x
            val t = y0
            val r = x + cw
            val b = y0 + LedgeView.CARD_H
            items.add(LedgeView.Item(ids[i], l, y0, r, y0 + LedgeView.CARD_H, true))
            c.save()
            c.translate(0f, dy + lift)
            val layer = (ce * 255f).roundToInt().coerceIn(0, 255)
            val useLayer = layer < 255
            if (useLayer) c.saveLayerAlpha(l - 6f, t - 12f, r + 6f, b + 12f, layer)
            rr(c, l, t, r, b, 24f, if (focused) 0xFF111116.toInt() else BG, if (focused) WHITE else LINE, if (focused) 2.5f else 1f)
            c.save()
            c.clipRect(l + 3f, t + 3f, r - 3f, b - 3f)
            when (i) {
                0 -> drawMediaCard(c, l, t, cw)
                1 -> drawVolumeCard(c, l, t, cw)
                2 -> drawTimerCard(c, l, t, cw)
                3 -> drawAudioCard(c, l, t, cw)
                4 -> drawInputsCard(c, l, t, cw)
                5 -> drawCalendarCard(c, l, t, cw)
                6 -> drawShortcutsCard(c, l, t, cw)
                else -> drawPsCard(c, l, t, cw)
            }
            c.restore()
            if (useLayer) c.restore()
            c.restore()
            x += cw + gap
        }
    }

    internal fun LedgeView.drawMediaCard(c: Canvas, l: Float, t: Float, w: Float) {
        val tr = tracks[trackIndex]
        val art = Path().apply { addRoundRect(RectF(l + 16f, t + 16f, l + 64f, t + 64f), 14f, 14f, Path.Direction.CW) }
        c.save()
        c.clipPath(art)
        gradient(c, l + 16f, t + 16f, l + 64f, t + 64f, tr.c1, tr.c2)
        c.restore()
        rr(c, l + 16f, t + 16f, l + 64f, t + 64f, 14f, null, 0x26FFFFFF, 1f)
        txt(c, "♪", l + 40f, t + 48f, 24f, 0xCCFFFFFF.toInt(), true, Paint.Align.CENTER)
        txt(c, tr.title, l + 74f, t + 38f, 18f, WHITE, true, Paint.Align.LEFT, w - 86f)
        txt(c, tr.artist, l + 74f, t + 59f, 14f, MUTED, false, Paint.Align.LEFT, w - 86f)
        txt(c, "Mídia", l + 16f, t + 180f, 15f, MUTED, true)
        eqBars(c, l + 68f, t + 180f, RED, 3, !(isPlaying && !muted), 13f)
        rr(c, l + 16f, t + 200f, l + w - 16f, t + 204f, 2f, LINE)
        val fw = (w - 32f) * (progress / 100f)
        if (fw > 0.5f) rr(c, l + 16f, t + 200f, l + 16f + fw, t + 204f, 2f, RED)
        val cy = t + 236f
        val cx = l + w / 2f
        val pv = RectF(cx - 62f, cy - 18f, cx - 26f, cy + 18f)
        drawCircleIcon(c, pv, "prev", focusId == "media-prev")
        items.add(LedgeView.Item("media-prev", pv.left, pv.top, pv.right, pv.bottom, false))
        val pl = RectF(cx - 18f, cy - 18f, cx + 18f, cy + 18f)
        drawCircleIcon(c, pl, if (isPlaying) "pause" else "play", focusId == "media-play")
        items.add(LedgeView.Item("media-play", pl.left, pl.top, pl.right, pl.bottom, false))
        val nx = RectF(cx + 26f, cy - 18f, cx + 62f, cy + 18f)
        drawCircleIcon(c, nx, "next", focusId == "media-next")
        items.add(LedgeView.Item("media-next", nx.left, nx.top, nx.right, nx.bottom, false))
    }

    internal fun LedgeView.drawVolumeCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "Volume", l + 16f, t + 38f, 20f, WHITE, true)
        txt(c, if (muted) "Mudo" else "$volume%", l + w - 16f, t + 38f, 20f, if (muted) RED else GREEN, true, Paint.Align.RIGHT)
        tuner(c, l + 16f, t + 158f, w - 32f, 40f, volume, muted)
        txt(c, "Brilho $brightness%", l + 16f, t + 248f, 16f, MUTED, false, Paint.Align.LEFT, w - 90f)
        txt(c, "$roomNoiseDb dB", l + w - 16f, t + 248f, 16f, CYAN, true, Paint.Align.RIGHT)
    }

    internal fun LedgeView.drawTimerCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "Timer", l + 16f, t + 38f, 20f, WHITE, true)
        val tw = measure(timerPresetLabel, 14f, true) + 22f
        rr(c, l + w - 16f - tw, t + 18f, l + w - 16f, t + 44f, 13f, 0x29FF9F0A, null)
        txt(c, timerPresetLabel, l + w - 16f - tw / 2f, t + 36f, 14f, AMBER, true, Paint.Align.CENTER)
        val cx = l + w / 2f
        val cy = t + 132f
        val rad = 34f
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 6f
        pStroke.color = LINE
        c.drawCircle(cx, cy, rad, pStroke)
        val ratio = if (timerMax > 0) (timerSeconds.toFloat() / timerMax).coerceIn(0f, 1f) else 0f
        pStroke.color = AMBER
        c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), -90f, 360f * ratio, false, pStroke)
        txt(c, hhmmss(timerSeconds), cx, cy + 5f, 14f, WHITE, true, Paint.Align.CENTER)
        val bw = (w - 32f - 8f) / 2f
        val r1 = RectF(l + 16f, t + LedgeView.CARD_H - 52f, l + 16f + bw, t + LedgeView.CARD_H - 16f)
        val r2 = RectF(l + 16f + bw + 8f, t + LedgeView.CARD_H - 52f, l + w - 16f, t + LedgeView.CARD_H - 16f)
        val f1 = focusId == "timer-toggle"
        rr(c, r1.left, r1.top, r1.right, r1.bottom, 12f, if (timerRunning) 0x29FF9F0A else LINE, if (f1) WHITE else if (timerRunning) 0x80FF9F0A.toInt() else null, if (f1) 2.5f else 1f)
        txt(c, if (timerRunning) "Pausa" else "Iniciar", r1.centerX(), r1.centerY() + 5f, 14f, if (timerRunning) AMBER else MUTED, true, Paint.Align.CENTER)
        items.add(LedgeView.Item("timer-toggle", r1.left, r1.top, r1.right, r1.bottom, false))
        val f2 = focusId == "timer-reset"
        rr(c, r2.left, r2.top, r2.right, r2.bottom, 12f, LINE, if (f2) WHITE else null, 2.5f)
        txt(c, "Zero", r2.centerX(), r2.centerY() + 5f, 14f, MUTED, true, Paint.Align.CENTER)
        items.add(LedgeView.Item("timer-reset", r2.left, r2.top, r2.right, r2.bottom, false))
    }
