package com.komi.stockmap

import android.content.Context
import org.json.JSONObject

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

    /** 배경 불투명도 0~100 (0 = 완전 투명). 기본 25 */
    fun bgOpacity(c: Context): Int = sp(c).getInt("bg_opacity", 25)
    fun setBgOpacity(c: Context, v: Int) = sp(c).edit().putInt("bg_opacity", v.coerceIn(0, 100)).apply()

    /** 종목 칸 불투명도 30~100. 기본 85 */
    fun tileOpacity(c: Context): Int = sp(c).getInt("tile_opacity", 85)
    fun setTileOpacity(c: Context, v: Int) = sp(c).edit().putInt("tile_opacity", v.coerceIn(30, 100)).apply()

    /** true = 모서리 각지게, false = 휴대폰 위젯 곡률에 맞춤 */
    fun squareCorners(c: Context): Boolean = sp(c).getBoolean("square_corners", false)
    fun setSquareCorners(c: Context, v: Boolean) = sp(c).edit().putBoolean("square_corners", v).apply()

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
}
