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

    internal fun LedgeView.drawAudioCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "Áudio", l + 16f, t + 38f, 20f, WHITE, true)
        val dl = if (dnd) "Ativo" else "Off"
        val dw = measure(dl, 14f, true) + 24f
        val dr = RectF(l + w - 16f - dw, t + 16f, l + w - 16f, t + 42f)
        val df = focusId == "audio-dnd"
        rr(c, dr.left, dr.top, dr.right, dr.bottom, 13f, if (dnd) 0x29FF9F0A else LINE, if (df) WHITE else if (dnd) AMBER else null, if (df) 2.5f else 1.2f)
        txt(c, dl, dr.centerX(), dr.centerY() + 5f, 14f, if (dnd) AMBER else MUTED, true, Paint.Align.CENTER)
        items.add(LedgeView.Item("audio-dnd", dr.left, dr.top, dr.right, dr.bottom, false))
        val bw = (w - 32f - 8f) / 2f
        val r1 = RectF(l + 16f, t + 120f, l + 16f + bw, t + 166f)
        val r2 = RectF(l + 16f + bw + 8f, t + 120f, l + w - 16f, t + 166f)
        val f1 = focusId == "audio-som"
        val on1 = !muted
        rr(c, r1.left, r1.top, r1.right, r1.bottom, 13f, if (on1) 0x33FF9F0A else LINE, if (f1) WHITE else if (on1) AMBER else null, if (f1) 2.5f else 1.5f)
        txt(c, "Som", r1.centerX(), r1.centerY() + 6f, 17f, if (on1) AMBER else MUTED, true, Paint.Align.CENTER)
        items.add(LedgeView.Item("audio-som", r1.left, r1.top, r1.right, r1.bottom, false))
        val f2 = focusId == "audio-mudo"
        val on2 = muted
        rr(c, r2.left, r2.top, r2.right, r2.bottom, 13f, if (on2) 0x33FF453A else LINE, if (f2) WHITE else if (on2) RED else null, if (f2) 2.5f else 1.5f)
        txt(c, "Mudo", r2.centerX(), r2.centerY() + 6f, 17f, if (on2) RED else MUTED, true, Paint.Align.CENTER)
        items.add(LedgeView.Item("audio-mudo", r2.left, r2.top, r2.right, r2.bottom, false))
        txt(c, audioOutput, l + w / 2f, t + 248f, 16f, MUTED, false, Paint.Align.CENTER, w - 24f)
    }

    internal fun LedgeView.drawInputsCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "Entradas", l + 16f, t + 38f, 20f, WHITE, true)
        txt(c, if (arcEnabled) "eARC" else "HDMI", l + w - 16f, t + 38f, 20f, GREEN, true, Paint.Align.RIGHT)
        for (i in inputList.indices) {
            val inp = inputList[i]
            val ry = t + 70f + i * 54f
            val rect = RectF(l + 12f, ry, l + w - 12f, ry + 48f)
            val sel = selectedInput == inp.id
            val f = focusId == "input-$i"
            if (sel) rr(c, rect.left, rect.top, rect.right, rect.bottom, 12f, 0xFF16161C.toInt())
            if (f) rr(c, rect.left, rect.top, rect.right, rect.bottom, 12f, null, WHITE, 2.5f)
            pFill.style = Paint.Style.FILL
            pFill.color = inp.color
            c.drawCircle(rect.left + 16f, rect.centerY(), 4f, pFill)
            txt(c, inp.id, rect.left + 28f, rect.top + 20f, 16f, WHITE, true, Paint.Align.LEFT, w - 60f)
            txt(c, inp.label, rect.left + 28f, rect.top + 38f, 13f, MUTED, false, Paint.Align.LEFT, w - 60f)
            items.add(LedgeView.Item("input-$i", rect.left, rect.top, rect.right, rect.bottom, false))
        }
    }

    internal fun LedgeView.drawCalendarCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "Calendário", l + 16f, t + 38f, 20f, WHITE, true, Paint.Align.LEFT, w - 76f)
        val calNow = Calendar.getInstance()
        val wd = SimpleDateFormat("EEE", Locale("pt", "PT")).format(calNow.time).replace(".", "").uppercase(Locale.ROOT)
        val mo = SimpleDateFormat("MMM", Locale("pt", "PT")).format(calNow.time).replace(".", "").uppercase(Locale.ROOT)
        txt(c, wd, l + w - 16f, t + 38f, 18f, CYAN, true, Paint.Align.RIGHT)
        val dayStr = calNow.get(Calendar.DAY_OF_MONTH).toString()
        txt(c, dayStr, l + 16f, t + 132f, 54f, WHITE, true)
        txt(c, mo, l + 24f + measure(dayStr, 54f, true), t + 132f, 18f, MUTED, true)
        val ev = events.firstOrNull()
        if (ev != null) {
            pFill.style = Paint.Style.FILL
            pFill.color = ev.color
            c.drawCircle(l + 20f, t + 221f, 4f, pFill)
            txt(c, ev.time, l + 32f, t + 226f, 16f, WHITE, true)
            txt(c, ev.title, l + 32f, t + 248f, 14f, MUTED, false, Paint.Align.LEFT, w - 48f)
        } else {
            txt(c, "Sem eventos", l + 16f, t + 230f, 15f, MUTED)
        }
    }

    internal fun LedgeView.drawShortcutsCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "TV Smart", l + 16f, t + 38f, 20f, WHITE, true)
        txt(c, "$outsideTempC°C", l + w - 16f, t + 38f, 20f, GREEN, true, Paint.Align.RIGHT)
        val names = arrayOf("Início", "Apps", "Definições", "Wi-Fi")
        val cols = intArrayOf(CYAN, PURPLE, AMBER, GREEN)
        val on = booleanArrayOf(activeShortcut == "Início", activeShortcut == "Apps", activeShortcut == "Definições", wifiEnabled)
        for (i in 0 until 4) {
            val ry = t + 68f + i * 48f
            val rect = RectF(l + 12f, ry, l + w - 12f, ry + 42f)
            val f = focusId == "short-$i"
            if (f) rr(c, rect.left, rect.top, rect.right, rect.bottom, 10f, null, WHITE, 2.5f)
            pFill.style = Paint.Style.FILL
            pFill.color = if (on[i]) cols[i] else MUTED
            c.drawCircle(rect.left + 16f, rect.centerY(), 4f, pFill)
            txt(c, names[i], rect.left + 28f, rect.centerY() + 5f, 15f, WHITE, true, Paint.Align.LEFT, w - 88f)
            if (i == 3) {
                txt(c, if (on[i]) "ON" else "OFF", rect.right - 6f, rect.centerY() + 5f, 13f, if (on[i]) cols[i] else MUTED, true, Paint.Align.RIGHT)
            } else if (on[i]) {
                txt(c, "•", rect.right - 8f, rect.centerY() + 6f, 18f, cols[i], true, Paint.Align.RIGHT)
            }
            items.add(LedgeView.Item("short-$i", rect.left, rect.top, rect.right, rect.bottom, false))
        }
    }

    internal fun LedgeView.drawPsCard(c: Canvas, l: Float, t: Float, w: Float) {
        txt(c, "PlayStation", l + 16f, t + 38f, 20f, WHITE, true, Paint.Align.LEFT, w - 70f)
        txt(c, "PS5", l + w - 16f, t + 38f, 20f, PS_BLUE, true, Paint.Align.RIGHT)
        val cx = l + w / 2f
        val logo = psLogo
        if (logo != null) {
            val d = 84f
            c.drawBitmap(logo, null, RectF(cx - d / 2f, t + 84f, cx + d / 2f, t + 84f + d), null)
        } else {
            txt(c, "PS", cx, t + 148f, 46f, PS_BLUE, true, Paint.Align.CENTER)
        }
        txt(c, "gamesimu.com", cx, t + 196f, 15f, SUB, false, Paint.Align.CENTER)
        txt(c, "Abrir em tela cheia", l + 16f, t + 248f, 15f, MUTED, false, Paint.Align.LEFT, w - 60f)
        txt(c, "↗", l + w - 16f, t + 249f, 18f, SUB, true, Paint.Align.RIGHT)
    }
