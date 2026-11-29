package com.komi.stockmap

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Item(val name: String, val valueKrw: Double, val changePct: Double?)

data class Portfolio(
    val items: List<Item>,
    val totalKrw: Double,
    val dayPlKrw: Double,
    val dayPlPct: Double?,
    val updatedAt: Long,
) {
    companion object {
        fun parse(json: String): Portfolio {
            val o = JSONObject(json)
            val arr = o.getJSONArray("items")
            val items = (0 until arr.length()).map {
                val i = arr.getJSONObject(it)
                Item(
                    name = i.optString("name"),
                    valueKrw = i.optDouble("value_krw", 0.0),
                    changePct = if (i.isNull("change_pct")) null else i.optDouble("change_pct"),
                )
            }
            return Portfolio(
                items = items,
                totalKrw = o.optDouble("total_krw", 0.0),
                dayPlKrw = o.optDouble("day_pl_krw", 0.0),
                dayPlPct = if (o.isNull("day_pl_pct")) null else o.optDouble("day_pl_pct"),
                updatedAt = o.optLong("updated_at"),
            )
        }
    }
}

object Prefs {
    private const val NAME = "stockmap"
    private fun sp(c: Context) = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** 개인 주소 (https://.../p/<토큰>). 빌드 때 넣은 기본값 → 앱에서 바꾼 값 순. */
    fun pageUrl(c: Context): String = sp(c).getString("url", null) ?: BuildConfig.DEFAULT_URL
    fun setPageUrl(c: Context, url: String) = sp(c).edit().putString("url", url.trim()).apply()

    fun lastJson(c: Context): String? = sp(c).getString("last_json", null)
    fun setLastJson(c: Context, json: String) = sp(c).edit().putString("last_json", json).apply()
}

object Api {
    /** 페이지 주소 /p/<토큰> → 위젯용 데이터 주소 /api/p/<토큰> */
    fun dataUrl(pageUrl: String): String? {
        val u = pageUrl.substringBefore('#').substringBefore('?').trimEnd('/')
        val i = u.indexOf("/p/")
        if (!u.startsWith("https://") || i < 0) return null
        return u.substring(0, i) + "/api/p/" + u.substring(i + 3)
    }

    fun fetch(pageUrl: String): String {
        val url = dataUrl(pageUrl) ?: error("주소 형식 오류 (https://…/p/… 이어야 함)")
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("Accept", "application/json")
        try {
            val code = conn.responseCode
            if (code != 200) error("서버 응답 $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
