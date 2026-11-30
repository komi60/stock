package com.komi.stockmap

import android.content.Context
import org.json.JSONObject

/** kind: null=시세 있는 종목, cash/deposit/fund/etc=시세 없는 자산 */
data class Item(val name: String, val valueKrw: Double, val changePct: Double?, val kind: String? = null) {
    val isCashLike: Boolean get() = kind == "cash" || kind == "deposit"
}

data class Portfolio(
    val items: List<Item>,
    val totalKrw: Double,
    val dayPlKrw: Double,
    val dayPlPct: Double?,
    val updatedAt: Long,
) {
    /** 지도에 그릴 현금 금액 (CASH_SEPARATE 일 때 머리줄에 따로 표시) */
    var separateCashKrw: Double = 0.0
        private set

    /**
     * 현금·예금 표시 방식 (펀드는 투자자산이라 항상 개별 칸)
     * CASH_EACH: 개별 칸, CASH_GROUP: "현금·예금" 한 칸으로, CASH_SEPARATE: 지도에서 빼고 머리줄에 금액만
     */
    /** 현금·예금을 총액과 지도에서 완전히 뺀다 (투자자산만 보기). 펀드는 남김 */
    fun withoutCash(): Portfolio {
        val cash = items.filter { it.isCashLike }
        if (cash.isEmpty()) return this
        val sum = cash.sumOf { it.valueKrw }
        val newTotal = totalKrw - sum
        val prev = newTotal - dayPlKrw
        return copy(items = items.filterNot { it.isCashLike }, totalKrw = newTotal,
            dayPlPct = if (prev != 0.0) dayPlKrw / prev * 100 else null)
    }

    /** 위젯에 그릴 모양: 현금 제외면 완전히 빼고, 아니면 표시 방식(mode) 적용 */
    fun forWidget(mode: Int, excludeCash: Boolean): Portfolio = if (excludeCash) withoutCash() else withCashMode(mode)

    fun withCashMode(mode: Int): Portfolio {
        val cash = items.filter { it.isCashLike }
        if (mode == CASH_EACH || cash.isEmpty()) return this
        val rest = items.filterNot { it.isCashLike }
        val sum = cash.sumOf { it.valueKrw }
        return when (mode) {
            CASH_GROUP -> copy(items = (rest + Item("현금·예금", sum, null, "cash")).sortedByDescending { it.valueKrw })
            else -> copy(items = rest).also { it.separateCashKrw = sum }
        }
    }

    companion object {
        const val CASH_EACH = 0
        const val CASH_GROUP = 1
        const val CASH_SEPARATE = 2

        fun parse(json: String): Portfolio {
            val o = JSONObject(json)
            val arr = o.getJSONArray("items")
            val items = (0 until arr.length()).map {
                val i = arr.getJSONObject(it)
                Item(
                    name = i.optString("name"),
                    valueKrw = i.optDouble("value_krw", 0.0),
                    changePct = if (i.isNull("change_pct")) null else i.optDouble("change_pct"),
                    kind = i.optString("kind", "").ifBlank { null }?.takeIf { it != "null" },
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

    /** true = 위젯 상단 총액·손익 금액을 가림 (등락률만 표시) */
    fun hideTotal(c: Context): Boolean = sp(c).getBoolean("hide_total", false)
    fun setHideTotal(c: Context, v: Boolean) = sp(c).edit().putBoolean("hide_total", v).apply()

    /** 현금·예금 표시 방식 (Portfolio.CASH_*). 기본: 한 칸으로 묶기 */
    fun cashMode(c: Context): Int = sp(c).getInt("cash_mode", Portfolio.CASH_GROUP)
    fun setCashMode(c: Context, v: Int) = sp(c).edit().putInt("cash_mode", v).apply()

    /** true = 현금·예금을 총액·지도에서 모두 제외 (투자자산만) */
    fun excludeCash(c: Context): Boolean = sp(c).getBoolean("exclude_cash", false)
    fun setExcludeCash(c: Context, v: Boolean) = sp(c).edit().putBoolean("exclude_cash", v).apply()

    /** 위젯 위쪽에 미국장 티커 줄 표시 (기본 켬) */
    fun showTicker(c: Context): Boolean = sp(c).getBoolean("show_ticker", true)
    fun setShowTicker(c: Context, v: Boolean) = sp(c).edit().putBoolean("show_ticker", v).apply()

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
