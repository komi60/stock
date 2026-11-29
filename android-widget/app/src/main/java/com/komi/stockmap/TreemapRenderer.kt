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
        if (pct == null) return 0xFF3A3F47.toInt()
        val a = abs(pct)
        if (a < 0.005) return FLAT
        val lv = when { a < 1 -> 0; a < 3 -> 1; a < 5 -> 2; else -> 3 }
        return if (pct > 0) UP[lv] else DOWN[lv]
    }

    data class Rect(val item: Item, val x: Float, val y: Float, val w: Float, val h: Float)

    /** Squarified treemap (Bruls et al.) */
    fun squarify(items: List<Item>, x0: Float, y0: Float, w0: Float, h0: Float): List<Rect> {
        val list = items.filter { it.valueKrw > 0 }.sortedByDescending { it.valueKrw }
        val total = list.sumOf { it.valueKrw }
        if (total <= 0 || w0 <= 0 || h0 <= 0) return emptyList()
        val scale = (w0 * h0) / total
        var rest = list.map { it to (it.valueKrw * scale).toFloat() }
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

    /** bgOpacity: 배경 0~100(0=완전 투명), tileOpacity: 종목 칸 30~100 */
    fun render(p: Portfolio?, widthPx: Int, heightPx: Int, density: Float, message: String? = null,
               bgOpacity: Int = 25, tileOpacity: Int = 85,
               outerRadiusPx: Float = 18 * density, innerRadiusPx: Float = 5 * density): Bitmap {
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
        c.drawText(won(p.totalKrw), pad + 2 * dp, pad + 15 * dp, text)
        val totalW = text.measureText(won(p.totalKrw))
        val pl = Paint(text).apply {
            textSize = 11.5f * dp
            color = when { p.dayPlKrw > 0 -> 0xFFFF6B74.toInt(); p.dayPlKrw < 0 -> 0xFF6AA8FF.toInt(); else -> Color.LTGRAY }
        }
        c.drawText("${if (p.dayPlKrw > 0) "+" else ""}${won(p.dayPlKrw)} (${signed(p.dayPlPct, 2)})",
            pad + totalW + 10 * dp, pad + 15 * dp, pl)
        val time = Paint(text).apply { textSize = 10 * dp; color = 0xFFD0D5DB.toInt(); typeface = Typeface.DEFAULT; textAlign = Paint.Align.RIGHT }
        val t = SimpleDateFormat("HH:mm", Locale.KOREA).format(Date(p.updatedAt * 1000))
        c.drawText(message ?: t, widthPx - pad - 34 * dp, pad + 14 * dp, time)

        // 트리맵
        val gap = 3 * dp
        val top = pad + headerH
        val rects = squarify(p.items, pad, top, widthPx - 2 * pad, heightPx - top - pad)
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
            val fs = (sqrt(rf.width() * rf.height()) / 6.5f).coerceIn(8 * dp, 20 * dp)
            if (rf.height() < fs * 1.3f || rf.width() < fs * 1.6f) continue
            name.textSize = fs
            val label = ellipsize(r.item.name, name, rf.width() - 4 * dp)
            val showPct = rf.height() > fs * 2.5f
            val cy = rf.centerY() + if (showPct) -fs * 0.15f else fs * 0.35f
            c.drawText(label, rf.centerX(), cy, name)
            if (showPct) {
                pct.textSize = fs * 0.8f
                c.drawText(signed(r.item.changePct, if (abs(r.item.changePct ?: 0.0) < 0.1) 2 else 1),
                    rf.centerX(), cy + fs * 1.05f, pct)
            }
        }
        return bmp
    }

    private fun ellipsize(s: String, p: Paint, maxW: Float): String {
        if (p.measureText(s) <= maxW) return s
        var end = s.length
        while (end > 1 && p.measureText(s.substring(0, end) + "…") > maxW) end--
        return s.substring(0, end) + "…"
    }
}
