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

    internal fun LedgeView.drawAudioDetail(c: Canvas) {
        txt(c, "Som", 454f, 182f, 16f, MUTED, true)
        val s1 = RectF(454f, 196f, 560f, 244f)
        drawBtn(c, s1, "Som", 18f, focusId == "audio-som", active = !muted, accent = AMBER)
        addDetailItem(s1, "audio-som")
        val s2 = RectF(576f, 196f, 682f, 244f)
        drawBtn(c, s2, "Mudo", 18f, focusId == "audio-mudo", active = muted, accent = RED)
        addDetailItem(s2, "audio-mudo")
        val s3 = RectF(698f, 196f, 890f, 244f)
        drawBtn(c, s3, "Não incomodar", 16f, focusId == "audio-dnd", active = dnd, accent = AMBER)
        addDetailItem(s3, "audio-dnd")
        txt(c, "Saída de áudio", 454f, 302f, 16f, MUTED, true)
        val outs = listOf("Soundbar HDMI", "TV", "Bluetooth")
        var x = 454f
        for (i in outs.indices) {
            val bw = measure(outs[i], 16f, true) + 40f
            val r = RectF(x, 316f, x + bw, 360f)
            drawBtn(c, r, outs[i], 16f, focusId == "audio-out$i", active = audioOutput == outs[i], accent = CYAN)
            addDetailItem(r, "audio-out$i")
            x += bw + 12f
        }
        txt(c, "Equalizador", 454f, 418f, 16f, MUTED, true)
        val eqs = listOf("Equilibrado", "Cinema", "Música", "Noturno")
        x = 454f
        for (i in eqs.indices) {
            val bw = measure(eqs[i], 16f, true) + 36f
            val r = RectF(x, 432f, x + bw, 476f)
            drawBtn(c, r, eqs[i], 16f, focusId == "audio-eq$i", active = eqMode == eqs[i], accent = CYAN)
            addDetailItem(r, "audio-eq$i")
            x += bw + 12f
        }
        txt(c, "Modo de som: $soundPreset · $eqMode", 454f, 530f, 16f, MUTED)
    }

    internal fun LedgeView.drawInputsDetail(c: Canvas) {
        for (i in inputList.indices) {
            val inp = inputList[i]
            val y = 170f + i * 78f
            val r = RectF(454f, y, 1460f, y + 60f)
            val sel = selectedInput == inp.id
            val f = focusId == "inputs-in$i"
            rr(c, r.left, r.top, r.right, r.bottom, 16f, if (sel) 0xFF141419.toInt() else 0xFF111116.toInt(), if (f) WHITE else if (sel) CYAN else LINE, if (f) 2.5f else 1.5f)
            pFill.style = Paint.Style.FILL
            pFill.color = inp.color
            c.drawCircle(r.left + 26f, r.centerY(), 5f, pFill)
            txt(c, inp.id, r.left + 46f, r.centerY() + 7f, 22f, WHITE, true)
            txt(c, inp.label, r.left + 230f, r.centerY() + 6f, 18f, SUB)
            txt(c, inp.spec, r.right - 24f, r.centerY() + 6f, 17f, if (sel) CYAN else MUTED, false, Paint.Align.RIGHT)
            addDetailItem(r, "inputs-in$i")
        }
        val y = 170f + 3 * 78f + 14f
        val r = RectF(454f, y, 1460f, y + 60f)
        val f = focusId == "inputs-arc"
        rr(c, r.left, r.top, r.right, r.bottom, 16f, 0xFF111116.toInt(), if (f) WHITE else LINE, if (f) 2.5f else 1.5f)
        txt(c, "HDMI-CEC & eARC", r.left + 26f, r.centerY() - 2f, 20f, WHITE, true)
        txt(c, "Sincronização automática de energia e som", r.left + 26f, r.centerY() + 22f, 15f, MUTED)
        txt(c, if (arcEnabled) "Ligado" else "Desligado", r.right - 24f, r.centerY() + 7f, 19f, if (arcEnabled) GREEN else MUTED, true, Paint.Align.RIGHT)
        addDetailItem(r, "inputs-arc")
    }

    internal fun LedgeView.drawCalendarDetail(c: Canvas) {
        val cal0 = Calendar.getInstance().apply { set(calYear, calMonth, 1) }
        val raw = SimpleDateFormat("MMMM yyyy", Locale("pt", "PT")).format(cal0.time)
        val title = raw.substring(0, 1).uppercase(Locale.getDefault()) + raw.substring(1)
        txt(c, title, 960f, 112f, 22f, WHITE, true, Paint.Align.CENTER)
        val prev = RectF(700f, 86f, 744f, 130f)
        drawBtn(c, prev, "‹", 26f, focusId == "calendar-prev", primary = true)
        addDetailItem(prev, "calendar-prev")
        val next = RectF(1180f, 86f, 1224f, 130f)
        drawBtn(c, next, "›", 26f, focusId == "calendar-next", primary = true)
        addDetailItem(next, "calendar-next")
        val daysInMonth = cal0.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDow = cal0.get(Calendar.DAY_OF_WEEK) - 1
        val wdLabels = arrayOf("D", "S", "T", "Q", "Q", "S", "S")
        val x0 = 468f
        val celW = 137f
        val gap = 6f
        val startY = 186f
        val celH = 56f
        for (i in 0 until 7) txt(c, wdLabels[i], x0 + i * (celW + gap) + celW / 2f, 160f, 14f, MUTED, true, Paint.Align.CENTER)
        for (d in 1..daysInMonth) {
            val idx = firstDow + d - 1
            val row = idx / 7
            val col = idx % 7
            val l = x0 + col * (celW + gap)
            val t = startY + row * (celH + gap)
            val r = RectF(l, t, l + celW, t + celH)
            val sel = d == selectedDay
            val isToday = calYear == today.get(Calendar.YEAR) && calMonth == today.get(Calendar.MONTH) && d == today.get(Calendar.DAY_OF_MONTH)
            val f = focusId == "calendar-d$d"
            val hasEv = events.any { it.day == d && it.month == calMonth }
            rr(c, l, t, l + celW, t + celH, 12f, if (sel) WHITE else 0xFF141419.toInt(), if (f) WHITE else if (sel) WHITE else LINE, if (f) 2.5f else 1f)
            txt(c, d.toString(), r.centerX(), r.centerY() + 7f, 20f, if (sel) BLACK else if (isToday) CYAN else WHITE, true, Paint.Align.CENTER)
            if (hasEv) {
                pFill.style = Paint.Style.FILL
                pFill.color = if (sel) BLACK else CYAN
                c.drawCircle(r.right - 14f, r.top + 14f, 3f, pFill)
            }
            addDetailItem(r, "calendar-d$d")
        }
        val gridBottom = startY + 6 * (celH + gap)
        val evs = events.filter { it.day == selectedDay && it.month == calMonth }
        if (evs.isEmpty()) {
            txt(c, "Sem eventos neste dia", 468f, gridBottom + 40f, 18f, MUTED)
        } else {
            for (i in evs.indices) {
                val e = evs[i]
                val y = gridBottom + 34f + i * 38f
                pFill.style = Paint.Style.FILL
                pFill.color = e.color
                c.drawCircle(476f, y - 6f, 5f, pFill)
                txt(c, e.time, 494f, y, 18f, WHITE, true)
                txt(c, e.title, 570f, y, 18f, TEXT2, false, Paint.Align.LEFT, 760f)
                txt(c, e.tag, 1460f, y, 15f, e.color, true, Paint.Align.RIGHT)
            }
        }
    }

    internal fun LedgeView.drawShortcutsDetail(c: Canvas) {
        txt(c, "Modo de imagem", 454f, 178f, 16f, MUTED, true)
        val pics = listOf("Cinema HDR", "Padrão", "Eco", "Desporto")
        var x = 454f
        for (i in pics.indices) {
            val bw = measure(pics[i], 17f, true) + 40f
            val r = RectF(x, 192f, x + bw, 240f)
            drawBtn(c, r, pics[i], 17f, focusId == "shortcuts-pic$i", active = pictureMode == pics[i], accent = CYAN)
            addDetailItem(r, "shortcuts-pic$i")
            x += bw + 12f
        }
        txt(c, "Ligações", 454f, 306f, 16f, MUTED, true)
        val names = arrayOf("Wi-Fi", "Bluetooth", "Transmitir")
        val states = booleanArrayOf(wifiEnabled, bluetoothEnabled, castEnabled)
        for (i in 0 until 3) {
            val y = 320f + i * 66f
            val r = RectF(454f, y, 1460f, y + 54f)
            val f = focusId == "shortcuts-tg$i"
            rr(c, r.left, r.top, r.right, r.bottom, 14f, 0xFF111116.toInt(), if (f) WHITE else LINE, if (f) 2.5f else 1.2f)
            txt(c, names[i], r.left + 26f, r.centerY() + 6.5f, 20f, WHITE, true)
            txt(c, if (states[i]) "ON" else "OFF", r.right - 26f, r.centerY() + 6f, 17f, if (states[i]) GREEN else MUTED, true, Paint.Align.RIGHT)
            addDetailItem(r, "shortcuts-tg$i")
        }
        txt(c, "Alertas", 454f, 562f, 16f, MUTED, true)
        val alerts = listOf(
            "Programa em breve — Início às 23:15 · Canal 4K" to GREEN,
            "Firmware TV — v4.8.2 disponível em espera" to CYAN,
            "Comando Bluetooth — Bateria a 84% · Ligado" to AMBER
        )
        for (i in alerts.indices) {
            val y = 592f + i * 32f
            pFill.style = Paint.Style.FILL
            pFill.color = alerts[i].second
            c.drawCircle(462f, y - 6f, 4f, pFill)
            txt(c, alerts[i].first, 478f, y, 17f, SUB)
        }
    }
