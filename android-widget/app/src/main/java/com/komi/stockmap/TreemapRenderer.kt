package com.komi.stockmap

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** 위젯 비트맵 그리기: 상단 합계 + 트리맵 (크기=평가금액, 색=오늘 등락, 빨강 상승/파랑 하락) */
object TreemapRenderer {
    private val UP = intArrayOf(0xFFF4505A.toInt(), 0xFFD32F3C.toInt(), 0xFFB4202D.toInt(), 0xFF8A1421.toInt())
    private val DOWN = intArrayOf(0xFF4C9BFF.toInt(), 0xFF2F78E6.toInt(), 0xFF1D58C0.toInt(), 0xFF123E8F.toInt())
    private const val FLAT = 0xFF5D6573.toInt()
    private const val BG_RGB = 0x101216

    fun color(pct: Double?): Int {
        if (pct == null) return 0xFF141618.toInt()  // 현금·예금·펀드(시세 없음): 검은색
        val a = abs(pct)
        if (a < 0.005) return FLAT
        val lv = when { a < 1 -> 0; a < 3 -> 1; a < 5 -> 2; else -> 3 }
        return if (pct > 0) UP[lv] else DOWN[lv]
    }

    data class Rect(val item: Item, val x: Float, val y: Float, val w: Float, val h: Float)

    /** Squarified treemap (Bruls et al.) */
    /**
     * 화면에 그릴 넓이 비중. 작은 종목도 이름이 보이도록 최소 비중(minShare)을 보장하고,
     * 늘어난 만큼은 큰 종목들에서 비례해서 덜어낸다 (최소 비중 합은 최대 60%).
     */
    fun displayWeights(values: List<Double>, minShare: Double): List<Double> {
        val total = values.sum()
        if (total <= 0) return values.map { 0.0 }
        val n = values.size
        val floor = minOf(minShare, 0.6 / n)
        val share = values.map { it / total }
        // 바닥값 아래인 종목들을 floor 로 올리고, 나머지는 남은 비중을 원래 비율대로 나눔
        var small = share.map { it < floor }
        repeat(n) {  // 다시 나누면 바닥 아래로 내려가는 종목이 생길 수 있어 수렴할 때까지
            val fixed = small.count { it } * floor
            val bigSum = share.filterIndexed { i, _ -> !small[i] }.sum()
            val next = share.mapIndexed { i, v -> small[i] || (bigSum > 0 && v / bigSum * (1 - fixed) < floor) }
            if (next == small) return share.mapIndexed { i, v -> if (small[i]) floor else v / bigSum * (1 - fixed) }
            small = next
        }
        return share
    }

    fun squarify(items: List<Item>, x0: Float, y0: Float, w0: Float, h0: Float, minShare: Double = 0.0): List<Rect> {
        val list = items.filter { it.valueKrw > 0 }.sortedByDescending { it.valueKrw }
        if (list.isEmpty() || w0 <= 0 || h0 <= 0) return emptyList()
        val weights = displayWeights(list.map { it.valueKrw }, minShare)
        val area = w0 * h0
        var rest = list.mapIndexed { i, it -> it to (weights[i] * area).toFloat() }
            .sortedByDescending { it.second }
        var x = x0; var y = y0; var w = w0; var h = h0
        val out = mutableListOf<Rect>()
        fun worst(row: List<Pair<Item, Float>>, len: Float): Float {
            val s = row.sumOf { it.second.toDouble() }.toFloat()
            val mx = row.maxOf { it.second }; val mn = row.minOf { it.second }
            return max(len * len * mx / (s * s), (s * s) / (len * len * mn))
        }
        while (rest.isNotEmpty()) {
            val len = min(w, h)
            val row = mutableListOf(rest[0]); var i = 1
            while (i < rest.size && worst(row + rest[i], len) <= worst(row, len)) { row.add(rest[i]); i++ }
            rest = rest.drop(i)
            val s = row.sumOf { it.second.toDouble() }.toFloat()
            if (w >= h) {
                val cw = s / h; var cy = y
                for ((it, a) in row) { val rh = a / cw; out.add(Rect(it, x, cy, cw, rh)); cy += rh }
                x += cw; w -= cw
            } else {
                val rh = s / w; var cx = x
                for ((it, a) in row) { val rw = a / rh; out.add(Rect(it, cx, y, rw, rh)); cx += rw }
                y += rh; h -= rh
            }
        }
        return out
    }

    private fun signed(v: Double?, d: Int = 1): String =
        if (v == null) "—" else (if (v > 0) "+" else "") + String.format(Locale.US, "%.${d}f%%", v)

    private fun won(v: Double): String = NumberFormat.getIntegerInstance(Locale.KOREA).format(Math.round(v)) + "원"

    /** 2.28억 / 6,266만 / 27만 / 478원 */
    fun shortWon(v: Double): String {
        val a = abs(v)
        return when {
            a >= 1e8 -> String.format(Locale.US, if (a >= 1e10) "%.0f억" else "%.2f억", v / 1e8).replace(".00억", "억")
            a >= 1e4 -> NumberFormat.getIntegerInstance(Locale.KOREA).format(Math.round(v / 1e4)) + "만"
            else -> NumberFormat.getIntegerInstance(Locale.KOREA).format(Math.round(v)) + "원"
        }
    }

    /** bgOpacity: 배경 0~100(0=완전 투명), tileOpacity: 종목 칸 30~100 */
    fun render(p: Portfolio?, widthPx: Int, heightPx: Int, density: Float, message: String? = null,
               bgOpacity: Int = 25, tileOpacity: Int = 85,
               outerRadiusPx: Float = 18 * density, innerRadiusPx: Float = 5 * density,
               hideTotal: Boolean = false, ticker: List<Pair<String, Double?>>? = null): Bitmap {
        val bmp = Bitmap.createBitmap(max(widthPx, 1), max(heightPx, 1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val dp = density
        val bgAlpha = (bgOpacity.coerceIn(0, 100) * 255 / 100)
        if (bgAlpha > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (bgAlpha shl 24) or BG_RGB }
            c.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), outerRadiusPx, outerRadiusPx, bgPaint)
        }
        val tileAlpha = tileOpacity.coerceIn(30, 100) * 255 / 100

        // 배경이 비치므로 글자에 옅은 그림자
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(3 * dp, 0f, 1 * dp, 0x99000000.toInt())
        }
        val pad = 8 * dp
        if (p == null || p.items.isEmpty()) {
            text.textSize = 13 * dp
            text.textAlign = Paint.Align.CENTER
            c.drawText(message ?: "데이터 없음", widthPx / 2f, heightPx / 2f, text)
            return bmp
        }

        // 상단: 총액 · 오늘 손익 · 시각
        val headerH = 30 * dp
        text.textSize = 15 * dp
        text.textAlign = Paint.Align.LEFT
        // 총액 숨기기: 금액은 가리고 등락률만 보여 줌
        val totalLabel = if (hideTotal) "••••••원" else won(p.totalKrw)
        c.drawText(totalLabel, pad + 2 * dp, pad + 15 * dp, text)
        val totalW = text.measureText(totalLabel)
        val pl = Paint(text).apply {
            textSize = 11.5f * dp
            color = when { p.dayPlKrw > 0 -> 0xFFFF6B74.toInt(); p.dayPlKrw < 0 -> 0xFF6AA8FF.toInt(); else -> Color.LTGRAY }
        }
        val plLabel = if (hideTotal) "오늘 ${signed(p.dayPlPct, 2)}"
            else "${if (p.dayPlKrw > 0) "+" else ""}${won(p.dayPlKrw)} (${signed(p.dayPlPct, 2)})"
        c.drawText(plLabel, pad + totalW + 10 * dp, pad + 15 * dp, pl)
        if (p.separateCashKrw > 0) {  // 현금을 지도에서 뺀 경우 머리줄에 따로
            val cashP = Paint(text).apply { textSize = 10.5f * dp; typeface = Typeface.DEFAULT; color = 0xFFD0D5DB.toInt() }
            val x = pad + totalW + 10 * dp + pl.measureText(plLabel) + 10 * dp
            c.drawText("현금 " + (if (hideTotal) "••" else shortWon(p.separateCashKrw)), x, pad + 14 * dp, cashP)
        }
        val time = Paint(text).apply { textSize = 10 * dp; color = 0xFFD0D5DB.toInt(); typeface = Typeface.DEFAULT; textAlign = Paint.Align.RIGHT }
        val t = SimpleDateFormat("HH:mm", Locale.KOREA).format(Date(p.updatedAt * 1000))
        c.drawText(message ?: t, widthPx - pad - 34 * dp, pad + 14 * dp, time)

        // 미국장 티커 줄: "S&P선물 +0.41%  나스닥선물 +0.62%  NVDA 애프터 -0.46% …" (넘치면 잘림)
        var tickerH = 0f
        if (!ticker.isNullOrEmpty()) {
            tickerH = 16 * dp
            val y = pad + headerH + 9 * dp
            val nameP = Paint(text).apply { textSize = 10.5f * dp; typeface = Typeface.DEFAULT; color = 0xFFD0D5DB.toInt() }
            val pctP = Paint(nameP).apply { typeface = Typeface.DEFAULT_BOLD }
            var x = pad + 2 * dp
            val maxX = widthPx - pad
            for ((label, v) in ticker) {
                val event = label.startsWith("📅")  // 일정: 등락률 없이 글자만 (주황)
                val pctText = if (event) "" else signed(v, 2)
                val w = nameP.measureText("$label ") + pctP.measureText(pctText)
                if (x + w > maxX) break
                val nc = nameP.color
                if (event) nameP.color = 0xFFFFB84D.toInt()
                c.drawText("$label ", x, y, nameP); x += nameP.measureText("$label ")
                nameP.color = nc
                pctP.color = when { v == null -> 0xFFD0D5DB.toInt(); v > 0 -> 0xFFFF6B74.toInt(); v < 0 -> 0xFF6AA8FF.toInt(); else -> 0xFFD0D5DB.toInt() }
                c.drawText(pctText, x, y, pctP); x += pctP.measureText(pctText) + 10 * dp
            }
        }

        // 트리맵
        val gap = 3 * dp
        val top = pad + headerH + tickerH
        val mapW = widthPx - 2 * pad
        val mapH = heightPx - top - pad
        // 최소 칸 크기 ≈ 48dp × 34dp (이름 + 등락률이 들어가는 정도)
        val minShare = if (mapW > 0 && mapH > 0) (48 * dp * 34 * dp / (mapW * mapH)).toDouble() else 0.0
        val rects = squarify(p.items, pad, top, mapW, mapH, minShare)
        val tile = Paint(Paint.ANTI_ALIAS_FLAG)
        val name = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
            setShadowLayer(2 * dp, 0f, 1 * dp, 0x66000000)
        }
        val pct = Paint(name).apply { typeface = Typeface.DEFAULT; alpha = 235 }
        for (r in rects) {
            val rf = RectF(r.x + gap / 2, r.y + gap / 2, r.x + r.w - gap / 2, r.y + r.h - gap / 2)
            if (rf.width() <= 0 || rf.height() <= 0) continue
            tile.color = color(r.item.changePct)
            tile.alpha = tileAlpha
            // 큰 칸은 위젯과 같은 곡률, 작은 칸은 크기에 비례해 줄여서 알약 모양이 되지 않게
            val rr = minOf(innerRadiusPx, minOf(rf.width(), rf.height()) * 0.18f)
            if (rr <= 0f) c.drawRect(rf, tile) else c.drawRoundRect(rf, rr, rr, tile)
            val fs = (sqrt(rf.width() * rf.height()) / 6.5f).coerceIn(7 * dp, 20 * dp)
            if (rf.height() < fs * 1.2f || rf.width() < fs * 1.4f) continue
            // 이름이 칸보다 길면: ① 글자를 최대 35% 줄이고 ② 그래도 넘치면 두 줄로 ③ 그래도 넘치면 …
            val maxW = rf.width() - 4 * dp
            name.textSize = fs
            val full = name.measureText(r.item.name)
            if (full > maxW) name.textSize = maxOf(fs * 0.65f, 6.5f * dp, fs * maxW / full)
            val lineH = name.textSize * 1.1f
            var lines = listOf(r.item.name)
            if (name.measureText(r.item.name) > maxW) {
                val two = splitTwo(r.item.name, name, maxW)
                val pctRoom = if (rf.height() > lineH * 2 + fs * 1.4f) fs * 1.05f else 0f
                if (two != null && rf.height() > lineH * 2 + pctRoom * 0.5f) lines = two
            }
            lines = lines.map { ellipsize(it, name, maxW) }
            val blockH = lineH * lines.size
            val showPct = rf.height() > blockH + fs * 1.3f
            val pctH = if (showPct) fs * 1.05f else 0f
            var y = rf.centerY() - (blockH + pctH) / 2 + name.textSize * 0.9f
            for (line in lines) { c.drawText(line, rf.centerX(), y, name); y += lineH }
            if (showPct) {
                pct.textSize = fs * 0.8f
                // 시세 없는 자산(현금·예금·펀드)은 등락률 대신 금액 (총액 숨기기면 가림)
                val second = if (r.item.kind != null) (if (hideTotal) "••" else shortWon(r.item.valueKrw))
                    else signed(r.item.changePct, if (abs(r.item.changePct ?: 0.0) < 0.1) 2 else 1)
                c.drawText(second, rf.centerX(), y - lineH + fs * 1.05f, pct)
            }
        }
        return bmp
    }

    /** 이름을 두 줄로: 영문/숫자↔한글 경계나 가운데에서 나눠 두 줄 모두 들어가면 반환 */
    private fun splitTwo(s: String, p: Paint, maxW: Float): List<String>? {
        if (s.length < 4) return null
        val mid = s.length / 2
        val candidates = (1 until s.length).sortedBy { i ->
            val boundary = (s[i - 1].isLetterOrDigit() && s[i - 1].code < 128) != (s[i].code < 128)
            kotlin.math.abs(i - mid) - if (boundary || s[i] == ' ') 3 else 0
        }
        for (i in candidates.take(6)) {
            val a = s.substring(0, i).trim(); val b = s.substring(i).trim()
            if (p.measureText(a) <= maxW && p.measureText(b) <= maxW) return listOf(a, b)
        }
        return null
    }

    private fun ellipsize(s: String, p: Paint, maxW: Float): String {
        if (p.measureText(s) <= maxW) return s
        var end = s.length
        while (end > 1 && p.measureText(s.substring(0, end) + "…") > maxW) end--
        return s.substring(0, end) + "…"
    }
}
