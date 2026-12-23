package com.ledge.app

import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.min
import java.util.Calendar

    internal fun LedgeView.toDesign(x: Float, y: Float): FloatArray {
        val w = width.toFloat()
        val h = height.toFloat()
        return if (!expanded) {
            val s2 = min(w / 380f, h / 56f)
            floatArrayOf((x - (w - 380f * s2) / 2f) / s2 + 770f, (y - (h - 56f * s2) / 2f) / s2)
        } else {
            val sc = min(w / LedgeView.W, h / LedgeView.H)
            val sx = (w - LedgeView.W * sc) / 2f
            floatArrayOf((x - sx) / sc, y / sc)
        }
    }

    internal fun LedgeView.hit(x: Float, y: Float): LedgeView.Item? {
        for (i in items.indices.reversed()) {
            if (items[i].contains(x, y)) return items[i]
        }
        return null
    }

    internal fun LedgeView.goBack(): Boolean {
        if (detail != LedgeView.Detail.NONE) {
            closeDetail()
            return true
        }
        if (expanded) {
            expanded = false
            focusId = "ledge"
            invalidate()
            return true
        }
        listener?.onCloseRequested()
        return true
    }

    internal fun LedgeView.moveFocus(dir: Int) {
        val cur = items.firstOrNull { it.id == focusId } ?: items.firstOrNull { it.nav } ?: return
        var best: LedgeView.Item? = null
        var bestScore = Float.MAX_VALUE
        for (it in items) {
            if (!it.nav || it.id == cur.id) continue
            val dx = it.cx - cur.cx
            val dy = it.cy - cur.cy
            val primary = when (dir) {
                0 -> -dx
                1 -> dx
                2 -> -dy
                else -> dy
            }
            if (primary <= 0.5f) continue
            val secondary = if (dir <= 1) abs(dy) else abs(dx)
            val overlap = if (dir <= 1) {
                min(cur.b, it.b) - maxOf(cur.t, it.t)
            } else {
                min(cur.r, it.r) - maxOf(cur.l, it.l)
            }
            val penalty = if (overlap > 0f) 0f else 240f
            val score = primary + secondary * 2.2f + penalty
            if (score < bestScore) {
                bestScore = score
                best = it
            }
        }
        if (best != null) {
            focusId = best.id
            invalidate()
        }
    }

    internal fun LedgeView.togglePlay() {
        isPlaying = !isPlaying
    }

    internal fun LedgeView.prevTrack() {
        trackIndex = (trackIndex + tracks.size - 1) % tracks.size
        progress = 16
        isPlaying = true
    }

    internal fun LedgeView.nextTrack() {
        trackIndex = (trackIndex + 1) % tracks.size
        progress = 16
        isPlaying = true
    }

    internal fun LedgeView.toggleTimer() {
        if (timerSeconds == 0) timerSeconds = if (timerMax > 0) timerMax else 900
        timerRunning = !timerRunning
    }

    internal fun LedgeView.resetTimer() {
        timerSeconds = timerMax
        timerRunning = false
    }

    internal fun LedgeView.openDetail(d: LedgeView.Detail, focus: String) {
        detail = d
        detailAnimStart = System.currentTimeMillis()
        focusId = focus
        invalidate()
    }

    internal fun LedgeView.closeDetail() {
        val d = detail
        detail = LedgeView.Detail.NONE
        panelAnimStart = System.currentTimeMillis()
        focusId = when (d) {
            LedgeView.Detail.MEDIA -> "media"
            LedgeView.Detail.VOLUME -> "volume"
            LedgeView.Detail.TIMER -> "timer"
            LedgeView.Detail.AUDIO -> "audio"
            LedgeView.Detail.INPUTS -> "inputs"
            LedgeView.Detail.CALENDAR -> "calendar"
            LedgeView.Detail.SHORTCUTS -> "shortcuts"
            else -> "media"
        }
        invalidate()
    }

    internal fun LedgeView.clampSelectedDay() {
        val cal = Calendar.getInstance().apply { set(calYear, calMonth, 1) }
        selectedDay = selectedDay.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    }

    internal fun LedgeView.activate(id: String) {
        when {
            id == "close" -> {
                listener?.onCloseRequested()
                return
            }
            id == "ledge" -> {
                when {
                    detail != LedgeView.Detail.NONE -> closeDetail()
                    expanded -> { expanded = false; focusId = "ledge" }
                    else -> { focusId = "media"; expanded = true }
                }
            }
            id == "back" -> closeDetail()
            detail != LedgeView.Detail.NONE -> activateDetail(id)
            else -> when (id) {
                "media" -> openDetail(LedgeView.Detail.MEDIA, "media-play")
                "volume" -> openDetail(LedgeView.Detail.VOLUME, "volume-vup")
                "timer" -> openDetail(LedgeView.Detail.TIMER, "timer-toggle")
                "audio" -> openDetail(LedgeView.Detail.AUDIO, "audio-som")
                "inputs" -> {
                    val i = inputList.indexOfFirst { it.id == selectedInput }
                    openDetail(LedgeView.Detail.INPUTS, "inputs-in" + if (i < 0) 0 else i)
                }
                "calendar" -> openDetail(LedgeView.Detail.CALENDAR, "calendar-d$selectedDay")
                "shortcuts" -> openDetail(LedgeView.Detail.SHORTCUTS, "shortcuts-pic0")
                "playstation" -> listener?.onOpenPs()
                "media-prev" -> prevTrack()
                "media-play" -> togglePlay()
                "media-next" -> nextTrack()
                "timer-toggle" -> toggleTimer()
                "timer-reset" -> resetTimer()
                "audio-dnd" -> dnd = !dnd
                "audio-som" -> muted = false
                "audio-mudo" -> muted = true
                "input-0" -> selectedInput = inputList[0].id
                "input-1" -> selectedInput = inputList[1].id
                "input-2" -> selectedInput = inputList[2].id
                "short-0" -> activeShortcut = "Início"
                "short-1" -> activeShortcut = "Apps"
                "short-2" -> activeShortcut = "Definições"
                "short-3" -> wifiEnabled = !wifiEnabled
            }
        }
        invalidate()
    }

    internal fun LedgeView.activateDetail(id: String) {
        when {
            id == "media-prev" -> prevTrack()
            id == "media-play" -> togglePlay()
            id == "media-next" -> nextTrack()
            id == "media-mute" -> muted = !muted
            id == "media-lyrics" -> showLyrics = !showLyrics
            id.startsWith("media-track") -> {
                trackIndex = id.removePrefix("media-track").toInt().coerceIn(0, tracks.size - 1)
                progress = 16
                isPlaying = true
                showLyrics = false
            }
            id == "volume-vdown" -> { volume = (volume - 5).coerceIn(0, 100); muted = false }
            id == "volume-vup" -> { volume = (volume + 5).coerceIn(0, 100); muted = false }
            id == "volume-mute" -> muted = !muted
            id == "volume-bdown" -> brightness = (brightness - 5).coerceIn(0, 100)
            id == "volume-bup" -> brightness = (brightness + 5).coerceIn(0, 100)
            id.startsWith("volume-p") -> {
                volume = listOf(0, 50, 100)[id.removePrefix("volume-p").toInt().coerceIn(0, 2)]
                muted = false
            }
            id == "timer-toggle" -> toggleTimer()
            id == "timer-reset" -> resetTimer()
            id.startsWith("timer-p") -> {
                val idx = id.removePrefix("timer-p").toInt().coerceIn(0, 3)
                val secs = intArrayOf(300, 900, 1800, 3600)[idx]
                timerSeconds = secs
                timerMax = secs
                timerRunning = true
                timerPresetLabel = listOf("Sleep 5m", "Sleep 15m", "Sleep 30m", "Sleep 60m")[idx]
            }
            id == "audio-som" -> muted = false
            id == "audio-mudo" -> muted = true
            id == "audio-dnd" -> dnd = !dnd
            id.startsWith("audio-out") -> audioOutput = listOf("Soundbar HDMI", "TV", "Bluetooth")[id.removePrefix("audio-out").toInt().coerceIn(0, 2)]
            id.startsWith("audio-eq") -> eqMode = listOf("Equilibrado", "Cinema", "Música", "Noturno")[id.removePrefix("audio-eq").toInt().coerceIn(0, 3)]
            id.startsWith("inputs-in") -> selectedInput = inputList[id.removePrefix("inputs-in").toInt().coerceIn(0, 2)].id
            id == "inputs-arc" -> arcEnabled = !arcEnabled
            id == "calendar-prev" -> {
                calMonth--
                if (calMonth < 0) { calMonth = 11; calYear-- }
                clampSelectedDay()
            }
            id == "calendar-next" -> {
                calMonth++
                if (calMonth > 11) { calMonth = 0; calYear++ }
                clampSelectedDay()
            }
            id.startsWith("calendar-d") -> selectedDay = id.removePrefix("calendar-d").toInt().coerceIn(1, 31)
            id.startsWith("shortcuts-pic") -> pictureMode = listOf("Cinema HDR", "Padrão", "Eco", "Desporto")[id.removePrefix("shortcuts-pic").toInt().coerceIn(0, 3)]
            id == "shortcuts-tg0" -> wifiEnabled = !wifiEnabled
            id == "shortcuts-tg1" -> bluetoothEnabled = !bluetoothEnabled
            id == "shortcuts-tg2" -> castEnabled = !castEnabled
        }
    }
