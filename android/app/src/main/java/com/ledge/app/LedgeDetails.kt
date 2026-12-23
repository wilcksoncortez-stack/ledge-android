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

    internal fun LedgeView.detailTitle(): String = when (detail) {
        LedgeView.Detail.MEDIA -> "Mídia"
        LedgeView.Detail.VOLUME -> "Volume e brilho"
        LedgeView.Detail.TIMER -> "Timer"
        LedgeView.Detail.AUDIO -> "Áudio"
        LedgeView.Detail.INPUTS -> "Entradas"
        LedgeView.Detail.CALENDAR -> "Calendário"
        else -> "TV Smart"
    }

    internal fun LedgeView.drawDetail(c: Canvas) {
        val bottom = when (detail) {
            LedgeView.Detail.MEDIA -> 760f
            LedgeView.Detail.VOLUME -> 620f
            LedgeView.Detail.TIMER -> 450f
            LedgeView.Detail.AUDIO -> 570f
            LedgeView.Detail.INPUTS -> 520f
            LedgeView.Detail.CALENDAR -> 730f
            else -> 690f
        }
        val t0 = ((System.currentTimeMillis() - detailAnimStart) / 200f).coerceIn(0f, 1f)
        val dy = -(1f - t0) * (1f - t0) * 12f
        c.save()
        c.translate(0f, dy)
        rr(c, 430f, 64f, 1490f, bottom, 28f, BG, LINE, 1f)
        drawBtn(c, RectF(454f, 86f, 552f, 128f), "← Voltar", 16f, focusId == "back", primary = true)
        items.add(LedgeView.Item("back", 454f, 86f, 552f, 128f, true))
        txt(c, detailTitle(), 572f, 113f, 18f, MUTED, true)
        when (detail) {
            LedgeView.Detail.MEDIA -> drawMediaDetail(c)
            LedgeView.Detail.VOLUME -> drawVolumeDetail(c)
            LedgeView.Detail.TIMER -> drawTimerDetail(c)
            LedgeView.Detail.AUDIO -> drawAudioDetail(c)
            LedgeView.Detail.INPUTS -> drawInputsDetail(c)
            LedgeView.Detail.CALENDAR -> drawCalendarDetail(c)
            else -> drawShortcutsDetail(c)
        }
        c.restore()
    }

    internal fun LedgeView.addDetailItem(rect: RectF, id: String) {
        items.add(LedgeView.Item(id, rect.left, rect.top, rect.right, rect.bottom, true))
    }

    internal fun LedgeView.drawMediaDetail(c: Canvas) {
        val tr = tracks[trackIndex]
        val art = Path().apply { addRoundRect(RectF(454f, 150f, 634f, 370f), 20f, 20f, Path.Direction.CW) }
        c.save()
        c.clipPath(art)
        gradient(c, 454f, 150f, 634f, 370f, tr.c1, tr.c2)
        c.restore()
        rr(c, 454f, 150f, 634f, 370f, 20f, null, 0x26FFFFFF, 1f)
        txt(c, "♪", 544f, 280f, 64f, 0xCCFFFFFF.toInt(), true, Paint.Align.CENTER)
        txt(c, tr.title, 660f, 210f, 36f, WHITE, true, Paint.Align.LEFT, 780f)
        txt(c, tr.artist, 660f, 250f, 22f, SUB, false)
        rr(c, 660f, 300f, 1460f, 308f, 4f, LINE)
        val fw = 800f * (progress / 100f)
        if (fw > 1f) rr(c, 660f, 300f, 660f + fw, 308f, 4f, RED)
        val cy = 358f
        val pv = RectF(660f, cy - 22f, 704f, cy + 22f)
        drawCircleIcon(c, pv, "prev", focusId == "media-prev")
        addDetailItem(pv, "media-prev")
        val pl = RectF(720f, cy - 28f, 776f, cy + 28f)
        drawCircleIcon(c, pl, if (isPlaying) "pause" else "play", focusId == "media-play")
        addDetailItem(pl, "media-play")
        val nx = RectF(792f, cy - 22f, 836f, cy + 22f)
        drawCircleIcon(c, nx, "next", focusId == "media-next")
        addDetailItem(nx, "media-next")
        val mb = RectF(870f, cy - 22f, 990f, cy + 22f)
        drawBtn(c, mb, if (muted) "Mudo" else "Som", 16f, focusId == "media-mute", active = muted, accent = RED)
        addDetailItem(mb, "media-mute")
        val lb = RectF(1006f, cy - 22f, 1136f, cy + 22f)
        drawBtn(c, lb, "Letras", 16f, focusId == "media-lyrics", active = showLyrics, accent = CYAN)
        addDetailItem(lb, "media-lyrics")
        txt(c, tr.label, 1460f, 364f, 16f, MUTED, true, Paint.Align.RIGHT)
        if (showLyrics) {
            txt(c, "LETRAS", 660f, 440f, 15f, MUTED, true)
            for (i in tr.lyrics.indices) txt(c, tr.lyrics[i], 660f, 480f + i * 34f, 20f, TEXT2, false, Paint.Align.LEFT, 780f)
        } else {
            txt(c, "FILA", 660f, 440f, 15f, MUTED, true)
            for (i in tracks.indices) {
                val ry = 454f + i * 44f
                val rect = RectF(660f, ry, 1460f, ry + 38f)
                val sel = i == trackIndex
                val f = focusId == "media-track$i"
                rr(c, rect.left, rect.top, rect.right, rect.bottom, 12f, if (sel) 0xFF16161C.toInt() else null, if (f) WHITE else if (sel) 0xFF2A2A30.toInt() else null, if (f) 2.5f else 1f)
                txt(c, tracks[i].title, 678f, ry + 25f, 18f, if (sel) WHITE else SUB, sel)
                txt(c, tracks[i].duration, 1442f, ry + 25f, 16f, MUTED, false, Paint.Align.RIGHT)
                addDetailItem(rect, "media-track$i")
            }
        }
    }

    internal fun LedgeView.drawVolumeDetail(c: Canvas) {
        txt(c, "Volume", 454f, 180f, 16f, MUTED, true)
        txt(c, if (muted) "Mudo" else "$volume%", 454f, 260f, 64f, if (muted) RED else GREEN, true)
        tuner(c, 880f, 250f, 560f, 70f, volume, muted)
        val vd = RectF(454f, 300f, 530f, 344f)
        drawBtn(c, vd, "−", 26f, focusId == "volume-vdown", primary = true)
        addDetailItem(vd, "volume-vdown")
        val vu = RectF(546f, 300f, 622f, 344f)
        drawBtn(c, vu, "+", 26f, focusId == "volume-vup", primary = true)
        addDetailItem(vu, "volume-vup")
        val vm = RectF(646f, 300f, 790f, 344f)
        drawBtn(c, vm, if (muted) "Mudo" else "Som", 17f, focusId == "volume-mute", active = muted, accent = RED)
        addDetailItem(vm, "volume-mute")
        txt(c, "Brilho $brightness%", 454f, 430f, 20f, WHITE, true)
        val bd = RectF(700f, 400f, 776f, 444f)
        drawBtn(c, bd, "−", 26f, focusId == "volume-bdown", primary = true)
        addDetailItem(bd, "volume-bdown")
        val bu = RectF(792f, 400f, 868f, 444f)
        drawBtn(c, bu, "+", 26f, focusId == "volume-bup", primary = true)
        addDetailItem(bu, "volume-bup")
        txt(c, "Predefinir volume", 454f, 520f, 16f, MUTED, true)
        val presets = listOf(0, 50, 100)
        for (i in presets.indices) {
            val r = RectF(454f + i * 118f, 536f, 454f + i * 118f + 104f, 580f)
            drawBtn(c, r, "${presets[i]}%", 18f, focusId == "volume-p$i", active = volume == presets[i] && !muted, accent = GREEN)
            addDetailItem(r, "volume-p$i")
        }
    }

    internal fun LedgeView.drawTimerDetail(c: Canvas) {
        val cx = 564f
        val cy = 262f
        val rad = 84f
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 10f
        pStroke.color = LINE
        c.drawCircle(cx, cy, rad, pStroke)
        val ratio = if (timerMax > 0) (timerSeconds.toFloat() / timerMax).coerceIn(0f, 1f) else 0f
        pStroke.color = AMBER
        c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), -90f, 360f * ratio, false, pStroke)
        txt(c, hhmmss(timerSeconds), cx, cy + 9f, 26f, WHITE, true, Paint.Align.CENTER)
        txt(c, timerPresetLabel, 700f, 190f, 22f, AMBER, true)
        val tg = RectF(700f, 216f, 860f, 264f)
        drawBtn(c, tg, if (timerRunning) "Pausa" else "Iniciar", 18f, focusId == "timer-toggle", active = timerRunning, accent = AMBER)
        addDetailItem(tg, "timer-toggle")
        val rz = RectF(876f, 216f, 980f, 264f)
        drawBtn(c, rz, "Zero", 18f, focusId == "timer-reset", primary = true)
        addDetailItem(rz, "timer-reset")
        txt(c, "Predefinir", 700f, 330f, 16f, MUTED, true)
        val secs = intArrayOf(300, 900, 1800, 3600)
        val labels = arrayOf("5 min", "15 min", "30 min", "60 min")
        for (i in 0 until 4) {
            val r = RectF(700f + i * 112f, 348f, 700f + i * 112f + 100f, 394f)
            drawBtn(c, r, labels[i], 16f, focusId == "timer-p$i", active = timerMax == secs[i], accent = AMBER)
            addDetailItem(r, "timer-p$i")
        }
    }
