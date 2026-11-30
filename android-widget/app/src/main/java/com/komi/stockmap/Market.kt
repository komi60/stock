package com.komi.stockmap

import android.content.Context
import org.json.JSONObject
import java.net.URLEncoder

/** 미국장 한 줄: 선물 또는 종목. session = futures/pre/regular/post/closed, pct = 지금 세션 기준 등락 */
data class UsQuote(val symbol: String, val name: String, val session: String, val pct: Double?, val regularPct: Double?) {
    val sessionLabel: String get() = when (session) {
        "pre" -> "프리"; "post" -> "애프터"; "regular" -> "장중"; "futures" -> "선물"; else -> "마감"
    }
}

data class UsNews(val title: String, val publisher: String, val time: Long, val link: String, val tickers: List<String>)

data class Market(val futures: List<UsQuote>, val stocks: List<UsQuote>, val news: List<UsNews>, val updatedAt: Long) {
    /** 위젯 티커 줄: 선물 → 보유·연관 종목 (지금 세션 등락) */
    fun tickerItems(): List<Pair<String, Double?>> =
        futures.map { it.name to it.pct } +
            stocks.map { (if (it.symbol.length <= 4) it.symbol else it.name) + (if (it.session == "pre" || it.session == "post") " " + it.sessionLabel else "") to it.pct }

    companion object {
        private fun q(o: JSONObject) = UsQuote(
            o.optString("symbol"), o.optString("name"), o.optString("session"),
            if (o.isNull("pct")) null else o.optDouble("pct"),
            if (o.isNull("regular_pct")) null else o.optDouble("regular_pct"))

        fun parse(json: String): Market {
            val o = JSONObject(json)
            val f = o.optJSONArray("futures"); val s = o.optJSONArray("stocks"); val n = o.optJSONArray("news")
            return Market(
                futures = (0 until (f?.length() ?: 0)).map { q(f!!.getJSONObject(it)) },
                stocks = (0 until (s?.length() ?: 0)).map { q(s!!.getJSONObject(it)) },
                news = (0 until (n?.length() ?: 0)).map {
                    val x = n!!.getJSONObject(it)
                    val t = x.optJSONArray("tickers")
                    UsNews(x.optString("title"), x.optString("publisher"), x.optLong("time"), x.optString("link"),
                        (0 until (t?.length() ?: 0)).map { i -> t!!.getString(i) })
                },
                updatedAt = o.optLong("updated_at"),
            )
        }

        /** 보유 종목 코드로 관련 미국장 정보 받기 (서버가 국내 종목 → 연관 미국 종목을 붙여 줌) */
        fun fetch(pageUrl: String, holdings: List<Holding>): String {
            val base = Net.origin(pageUrl) ?: error("주소 형식 오류")
            val syms = holdings.map { it.s.trim().uppercase() }.distinct().joinToString(",")
            return Net.get("$base/api/market?s=" + URLEncoder.encode(syms, "UTF-8"))
        }

        fun load(c: Context): Market? = c.getSharedPreferences("stockmap", Context.MODE_PRIVATE)
            .getString("last_market", null)?.let { runCatching { parse(it) }.getOrNull() }

        fun save(c: Context, json: String) = c.getSharedPreferences("stockmap", Context.MODE_PRIVATE)
            .edit().putString("last_market", json).apply()

        /** 받아서 저장 (실패해도 지도 갱신은 막지 않음) */
        fun refresh(c: Context, pageUrl: String, holdings: List<Holding>) {
            runCatching { val j = fetch(pageUrl, holdings); parse(j); save(c, j) }
        }
    }
}
