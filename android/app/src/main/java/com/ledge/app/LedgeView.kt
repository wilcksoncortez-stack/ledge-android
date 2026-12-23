package com.ledge.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/* Ledge nativo: cápsula no topo + painel de cartões + vistas de detalhe.
   Tudo desenhado em Canvas (sem WebView, sem HTML). Desenha num palco 1920x1080
   que é escalado para caber em qualquer ecrã. */
class LedgeView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    interface Listener {
        fun onCloseRequested()
        fun onOpenPs() {}
        fun onExpandedChanged(expanded: Boolean) {}
    }

    var listener: Listener? = null

    internal enum class Detail { NONE, MEDIA, VOLUME, TIMER, AUDIO, INPUTS, CALENDAR, SHORTCUTS }

    internal class Item(val id: String, val l: Float, val t: Float, val r: Float, val b: Float, val nav: Boolean) {
        val cx: Float get() = (l + r) / 2f
        val cy: Float get() = (t + b) / 2f
        fun contains(x: Float, y: Float) = x >= l && x <= r && y >= t && y <= b
    }

    internal class Track(val title: String, val artist: String, val duration: String, val label: String, val c1: Int, val c2: Int, val lyrics: List<String>)
    internal class Input(val id: String, val label: String, val color: Int, val spec: String)
    internal class Ev(val day: Int, val month: Int, val time: String, val title: String, val color: Int, val tag: String)

    internal companion object {
        const val CARD_H = 266f
        const val W = 1920f
        const val H = 1080f
    }

    internal val BG = 0xFF0E0E12.toInt()
    internal val LINE = 0xFF1C1C1E.toInt()
    internal val WHITE = 0xFFFFFFFF.toInt()
    internal val BLACK = 0xFF000000.toInt()
    internal val MUTED = 0xFF8E8E93.toInt()
    internal val SUB = 0xFFA7B0BF.toInt()
    internal val AMBER = 0xFFFF9F0A.toInt()
    internal val RED = 0xFFFF453A.toInt()
    internal val GREEN = 0xFF30D158.toInt()
    internal val CYAN = 0xFF64D2FF.toInt()
    internal val PURPLE = 0xFFBF5AF2.toInt()
    internal val PS_BLUE = 0xFF0070D1.toInt()
    internal val TEXT2 = 0xFFE5E7EB.toInt()

    internal val tracks = listOf(
        Track("Blinding Lights", "The Weeknd", "3:20", "AFTER HOURS", 0xFFF59E0B.toInt(), 0xFF291206.toInt(),
            listOf("Tenho estado por conta própria há tempo demais", "Talvez me possas mostrar como amar", "As luzes da cidade brilham à noite", "Não consigo dormir até sentir o teu toque")),
        Track("Noites de Lisboa", "Fado & Eletrónica", "3:48", "SESSÃO LISBOA", 0xFFFF453A.toInt(), 0xFFFF9F0A.toInt(),
            listOf("Pelas ruas de Alfama ao cair da noite", "A guitarra ecoa junto ao Tejo calmo", "Luzes quentes refletidas na calçada", "Cada nota guarda uma memória viva")),
        Track("Sunset Drive", "Lana & Co.", "4:05", "WEST COAST", 0xFFA1A1AA.toInt(), 0xFF09090B.toInt(),
            listOf("Pela estrada fora enquanto o sol se põe", "O rádio toca baixo no silêncio do carro", "Memórias em preto e branco no retrovisor", "Cada curva parece um filme antigo")),
        Track("Midnight Pulse", "Tyler V.", "3:48", "NOCTURNE", 0xFF2DD4BF.toInt(), 0xFF020617.toInt(),
            listOf("O pulso da meia-noite ecoa pela sala", "Luzes baixas e o grave a vibrar no chão", "Seguimos o ritmo até ao amanhecer", "Sem pressa para voltar atrás")),
        Track("Neon Wave", "Rihanna & Co.", "3:54", "ELECTRIC", 0xFFA78BFA.toInt(), 0xFF1E1B4B.toInt(),
            listOf("Ondas de néon refletidas no vidro", "O som sobe alto e o tempo abranda", "Cada nota acende o horizonte", "A noite inteira só está a começar"))
    )

    internal val inputList = listOf(
        Input("HDMI 1", "Consola 4K", 0xFF30D158.toInt(), "4K 120Hz · HDR10+"),
        Input("HDMI 2", "Soundbar", 0xFFFF9F0A.toInt(), "eARC · Dolby Atmos"),
        Input("TV Digital", "TDT", 0xFF64D2FF.toInt(), "1080p HD · Sinal Forte")
    )

    internal val events: List<Ev> = run {
        val c = Calendar.getInstance()
        val list = ArrayList<Ev>()
        list.add(Ev(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH), "23:15", "Transmissão Desportiva 4K", GREEN, "Ao Vivo"))
        c.add(Calendar.DAY_OF_MONTH, 1)
        list.add(Ev(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH), "20:30", "Sessão Cinema em Família", AMBER, "HDR10+"))
        c.add(Calendar.DAY_OF_MONTH, 1)
        list.add(Ev(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH), "18:00", "Resumo Semanal & Notícias", CYAN, "Lembrete"))
        list
    }

    // ---------- estado ----------
    var expanded: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                panelAnimStart = System.currentTimeMillis()
            } else {
                detail = Detail.NONE
                focusId = "ledge"
            }
            listener?.onExpandedChanged(value)
            invalidate()
        }

    internal var detail = Detail.NONE
    internal var focusId = "media"
    internal var downId: String? = null
    internal var items: MutableList<Item> = ArrayList()
    internal var panelAnimStart = System.currentTimeMillis()
    internal var detailAnimStart = System.currentTimeMillis()

    internal var trackIndex = 0
    internal var isPlaying = true
    internal var muted = false
    internal var progress = 42
    internal var volume = 64
    internal var brightness = 82
    internal var dnd = false
    internal var showLyrics = false
    internal var audioOutput = "Soundbar HDMI"
    internal var soundPreset = "Cinema"
    internal var eqMode = "Equilibrado"

    internal var timerSeconds = 1800
    internal var timerMax = 1800
    internal var timerRunning = true
    internal var timerPresetLabel = "Sleep 30m"

    internal var selectedInput = "HDMI 1"
    internal var arcEnabled = true

    internal val today = Calendar.getInstance()
    internal var calYear = today.get(Calendar.YEAR)
    internal var calMonth = today.get(Calendar.MONTH)
    internal var selectedDay = today.get(Calendar.DAY_OF_MONTH)

    internal var activeShortcut = "Início"
    internal var wifiEnabled = true
    internal var bluetoothEnabled = true
    internal var castEnabled = true
    internal var pictureMode = "Cinema HDR"
    internal var outsideTempC = 24
    internal var roomNoiseDb = 38

    // ---------- pintura ----------
    internal val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    internal val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    internal val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 20f }
    internal val tfRegular = Typeface.create("sans-serif", Typeface.NORMAL)
    internal val tfBold = Typeface.create("sans-serif", Typeface.BOLD)

    internal val psLogo: Bitmap? = try {
        context.assets.open("icons/ps.png").use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    internal val handler = Handler(Looper.getMainLooper())
    internal val ticker = object : Runnable {
        override fun run() {
            if (timerRunning && timerSeconds > 0) {
                timerSeconds--
                if (timerSeconds <= 0) {
                    timerSeconds = 0
                    timerRunning = false
                }
            }
            if (isPlaying && !muted) progress = if (progress >= 100) 0 else progress + 1
            invalidate()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isFocusable = true
        isFocusableInTouchMode = true
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 1000)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(ticker)
    }

    fun release() {
        handler.removeCallbacks(ticker)
        listener = null
    }

    // ---------- utilitários ----------
    internal fun rr(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, fill: Int?, stroke: Int? = null, sw: Float = 1f) {
        if (fill != null) {
            pFill.style = Paint.Style.FILL
            pFill.color = fill
            c.drawRoundRect(l, t, r, b, rad, rad, pFill)
        }
        if (stroke != null) {
            pStroke.style = Paint.Style.STROKE
            pStroke.strokeWidth = sw
            pStroke.color = stroke
            c.drawRoundRect(l, t, r, b, rad, rad, pStroke)
        }
    }

    internal fun measure(s: String, size: Float, bold: Boolean): Float {
        pText.typeface = if (bold) tfBold else tfRegular
        pText.textSize = size
        return pText.measureText(s)
    }

    internal fun ellipsize(s: String, maxW: Float, size: Float, bold: Boolean): String {
        pText.typeface = if (bold) tfBold else tfRegular
        pText.textSize = size
        if (pText.measureText(s) <= maxW) return s
        var t = s
        while (t.length > 1 && pText.measureText("$t…") > maxW) t = t.substring(0, t.length - 1)
        return "$t…"
    }

    internal fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT, maxW: Float = 0f) {
        pText.typeface = if (bold) tfBold else tfRegular
        pText.textSize = size
        pText.color = color
        pText.textAlign = align
        val out = if (maxW > 0f) ellipsize(s, maxW, size, bold) else s
        c.drawText(out, x, y, pText)
    }

    internal fun withAlpha(color: Int, a: Float): Int = (color and 0x00FFFFFF) or (((a * 255f).roundToInt().coerceIn(0, 255)) shl 24)

    internal fun gradient(c: Canvas, l: Float, t: Float, r: Float, b: Float, c1: Int, c2: Int) {
        pFill.style = Paint.Style.FILL
        pFill.shader = LinearGradient(l, t, r, b, c1, c2, Shader.TileMode.CLAMP)
        c.drawRect(l, t, r, b, pFill)
        pFill.shader = null
    }

    internal fun clockStr(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    internal fun hhmmss(total: Int): String {
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    internal fun focusStroke(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float) {
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 3f
        pStroke.color = WHITE
        c.drawRoundRect(l - 3f, t - 3f, r + 3f, b + 3f, rad + 3f, rad + 3f, pStroke)
    }

    internal fun icon(c: Canvas, kind: String, cx: Float, cy: Float, size: Float, color: Int) {
        val h = size / 2f
        pFill.style = Paint.Style.FILL
        pFill.color = color
        when (kind) {
            "play" -> {
                val p = Path()
                p.moveTo(cx - h * 0.55f, cy - h * 0.8f)
                p.lineTo(cx + h * 0.8f, cy)
                p.lineTo(cx - h * 0.55f, cy + h * 0.8f)
                p.close()
                c.drawPath(p, pFill)
            }
            "pause" -> {
                c.drawRect(cx - h * 0.62f, cy - h * 0.75f, cx - h * 0.16f, cy + h * 0.75f, pFill)
                c.drawRect(cx + h * 0.16f, cy - h * 0.75f, cx + h * 0.62f, cy + h * 0.75f, pFill)
            }
            "prev" -> {
                val p = Path()
                p.moveTo(cx - h * 0.75f, cy)
                p.lineTo(cx + h * 0.05f, cy - h * 0.65f)
                p.lineTo(cx + h * 0.05f, cy + h * 0.65f)
                p.close()
                c.drawPath(p, pFill)
                c.drawRect(cx + h * 0.18f, cy - h * 0.65f, cx + h * 0.42f, cy + h * 0.65f, pFill)
            }
            "next" -> {
                val p = Path()
                p.moveTo(cx + h * 0.75f, cy)
                p.lineTo(cx - h * 0.05f, cy - h * 0.65f)
                p.lineTo(cx - h * 0.05f, cy + h * 0.65f)
                p.close()
                c.drawPath(p, pFill)
                c.drawRect(cx - h * 0.42f, cy - h * 0.65f, cx - h * 0.18f, cy + h * 0.65f, pFill)
            }
        }
    }

    internal fun eqBars(c: Canvas, x: Float, baseline: Float, color: Int, n: Int, paused: Boolean, hMax: Float) {
        val phase = (System.currentTimeMillis() % 900) / 900f
        for (i in 0 until n) {
            val hh = if (paused) hMax * 0.3f else hMax * (0.35f + 0.65f * abs(sin((phase + i * 0.22f) * Math.PI).toFloat()))
            pFill.style = Paint.Style.FILL
            pFill.color = color
            c.drawRoundRect(x + i * 5.5f, baseline - hh, x + i * 5.5f + 3.2f, baseline, 1.6f, 1.6f, pFill)
        }
    }

    internal fun tuner(c: Canvas, x: Float, baseY: Float, w: Float, maxH: Float, percent: Int, isMuted: Boolean) {
        val n = 17
        val activeIndex = ((percent / 100f) * (n - 1)).roundToInt()
        val slot = w / n
        for (i in 0 until n) {
            val major = i % 4 == 0
            val active = i == activeIndex
            val before = i < activeIndex
            val hh = if (active) maxH else if (major) maxH * 0.74f else maxH * 0.44f
            val bw = if (active) 4f else 3f
            val color = when {
                isMuted -> if (active) RED else 0x40FF453A
                active -> GREEN
                before -> 0x8C30D158.toInt()
                else -> 0x38FFFFFF
            }
            pFill.style = Paint.Style.FILL
            pFill.color = color
            val cx = x + slot * i + slot / 2f
            c.drawRoundRect(cx - bw / 2f, baseY - hh, cx + bw / 2f, baseY, bw / 2f, bw / 2f, pFill)
        }
    }

    internal fun drawBtn(c: Canvas, rect: RectF, label: String, size: Float, focused: Boolean, primary: Boolean = false, active: Boolean = false, accent: Int = CYAN, enabled: Boolean = true) {
        val fill = if (active) withAlpha(accent, 0.2f) else 0xFF1C1C1E.toInt()
        val stroke = when {
            focused -> WHITE
            active -> accent
            else -> 0xFF2A2A30.toInt()
        }
        rr(c, rect.left, rect.top, rect.right, rect.bottom, 12f, fill, stroke, if (focused) 2.5f else 1.2f)
        val tcol = when {
            active -> accent
            !enabled -> MUTED
            primary -> WHITE
            else -> TEXT2
        }
        txt(c, label, rect.centerX(), rect.centerY() + size * 0.36f, size, tcol, true, Paint.Align.CENTER, rect.width() - 8f)
    }

    internal fun drawCircleIcon(c: Canvas, r: RectF, kind: String, focused: Boolean) {
        val rad = min(r.width(), r.height()) / 2f
        pFill.style = Paint.Style.FILL
        pFill.color = if (focused) 0x33FFFFFF else 0x1AFFFFFF
        c.drawCircle(r.centerX(), r.centerY(), rad, pFill)
        if (focused) {
            pStroke.style = Paint.Style.STROKE
            pStroke.strokeWidth = 2.5f
            pStroke.color = WHITE
            c.drawCircle(r.centerX(), r.centerY(), rad + 2f, pStroke)
        }
        icon(c, kind, r.centerX(), r.centerY(), rad * 0.85f, WHITE)
    }

    // ---------- cápsula ----------
    internal fun buildHandleItems() {
        items.add(Item("ledge", 770f, 0f, 1088f, 56f, true))
        items.add(Item("close", 1088f, 6f, 1132f, 50f, true))
    }

    internal fun drawHandle(c: Canvas, up: Boolean) {
        val focused = focusId == "ledge"
        val path = Path()
        path.addRoundRect(RectF(770f, -40f, 1150f, 56f), floatArrayOf(0f, 0f, 0f, 0f, 24f, 24f, 24f, 24f), Path.Direction.CW)
        pFill.style = Paint.Style.FILL
        pFill.color = if (focused) 0xFF09090B.toInt() else BLACK
        c.drawPath(path, pFill)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = if (focused) 2.5f else 1f
        pStroke.color = if (focused) WHITE else LINE
        c.drawPath(path, pStroke)
        // chevron
        pFill.style = Paint.Style.FILL
        pFill.color = 0x1AFFFFFF
        c.drawCircle(798f, 28f, 14f, pFill)
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2.6f
        pStroke.color = WHITE
        val ch = Path()
        if (up) {
            ch.moveTo(791f, 31f); ch.lineTo(798f, 24f); ch.lineTo(805f, 31f)
        } else {
            ch.moveTo(791f, 25f); ch.lineTo(798f, 32f); ch.lineTo(805f, 25f)
        }
        c.drawPath(ch, pStroke)
        // LIVE
        rr(c, 824f, 15f, 888f, 41f, 13f, AMBER)
        txt(c, "LIVE", 856f, 35.5f, 17f, BLACK, true, Paint.Align.CENTER)
        // equalizador
        val live = isPlaying && !muted
        val hs = floatArrayOf(9f, 14f, 8f, 12f)
        val phase = (System.currentTimeMillis() % 900) / 900f
        for (i in 0 until 4) {
            val hh = if (live) hs[i] * (0.35f + 0.65f * abs(sin((phase + i * 0.18f) * Math.PI).toFloat())) else hs[i] * 0.3f
            pFill.style = Paint.Style.FILL
            pFill.color = if (live) AMBER else 0x66FF9F0A
            c.drawRoundRect(898f + i * 6f, 36f - hh, 901f + i * 6f, 36f, 1.5f, 1.5f, pFill)
        }
        // relógio
        txt(c, clockStr(), 1082f, 36f, 20f, WHITE, true, Paint.Align.RIGHT)
        // fechar
        val cf = focusId == "close"
        pFill.style = Paint.Style.FILL
        pFill.color = if (cf) RED else 0x1FFFFFFF
        c.drawCircle(1110f, 28f, 14f, pFill)
        if (cf) {
            pStroke.style = Paint.Style.STROKE
            pStroke.strokeWidth = 2f
            pStroke.color = WHITE
            c.drawCircle(1110f, 28f, 16f, pStroke)
        }
        pStroke.style = Paint.Style.STROKE
        pStroke.strokeWidth = 2.2f
        pStroke.color = WHITE
        c.drawLine(1105f, 23f, 1115f, 33f, pStroke)
        c.drawLine(1115f, 23f, 1105f, 33f, pStroke)
    }

    // ---------- desenho principal ----------
    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (!expanded) {
            val s2 = min(w / 380f, h / 56f)
            c.save()
            c.translate((w - 380f * s2) / 2f - 770f * s2, (h - 56f * s2) / 2f)
            c.scale(s2, s2)
            items = ArrayList()
            buildHandleItems()
            drawHandle(c, up = false)
            c.restore()
            return
        }
        val sc = min(w / W, h / H)
        val sx = (w - W * sc) / 2f
        c.save()
        c.translate(sx, 0f)
        c.scale(sc, sc)
        pFill.style = Paint.Style.FILL
        pFill.color = 0x99000000.toInt()
        c.drawRect(0f, 0f, W, H, pFill)
        items = ArrayList()
        buildHandleItems()
        if (detail == Detail.NONE) drawOverview(c) else drawDetail(c)
        drawHandle(c, up = true)
        if (items.none { it.id == focusId }) {
            val f = items.firstOrNull { it.nav }
            if (f != null) focusId = f.id
        }
        c.restore()
    }

    // ---------- entrada: rato, teclado, comando ----------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val p = toDesign(event.x, event.y)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val it = hit(p[0], p[1]) ?: return false
                focusId = it.id
                downId = it.id
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val it = hit(p[0], p[1])
                if (it != null && focusId != it.id) {
                    focusId = it.id
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val h = hit(p[0], p[1])
                val id = downId
                downId = null
                if (h != null && id != null && h.id == id) {
                    focusId = id
                    activate(id)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                downId = null
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_HOVER_ENTER || event.actionMasked == MotionEvent.ACTION_HOVER_MOVE) {
            val p = toDesign(event.x, event.y)
            val it = hit(p[0], p[1])
            if (it != null && focusId != it.id) {
                focusId = it.id
                invalidate()
            }
            return true
        }
        return super.onHoverEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_SCROLL) {
            val v = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
            val h = event.getAxisValue(MotionEvent.AXIS_HSCROLL)
            if (abs(v) >= abs(h)) moveFocus(if (v < 0f) 3 else 2) else moveFocus(if (h > 0f) 1 else 0)
            return true
        }
        if (event.action == MotionEvent.ACTION_BUTTON_PRESS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (event.actionButton == MotionEvent.BUTTON_SECONDARY) {
                goBack()
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> { moveFocus(0); return true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { moveFocus(1); return true }
            KeyEvent.KEYCODE_DPAD_UP -> { moveFocus(2); return true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { moveFocus(3); return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_SPACE -> { activate(focusId); return true }
            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> return goBack()
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlay(); invalidate(); return true }
            KeyEvent.KEYCODE_M -> { expanded = !expanded; invalidate(); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    fun handleBack(): Boolean = goBack()

    // ---------- visão geral: cartões ----------

    // ---------- vistas de detalhe ----------

}
