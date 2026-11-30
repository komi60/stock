package com.komi.stockmap

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 보유 자산 1줄.
 * - 시세 있는 종목: s=코드(국내 6자리/미국 티커), n=이름, q=수량, a=평단(선택)
 * - 현금성(시세 없음): s="KRW", n=이름, q=원화 금액, k=종류(cash/deposit/fund/etc), d=기준일(yyyy-MM-dd)
 */
data class Holding(val s: String, val n: String, val q: Double, val a: Double?,
                   val k: String? = null, val d: String? = null) {
    val isCash: Boolean get() = s == "KRW"
    /** 현금성 종류 (s=KRW 인데 k 가 없으면 이름으로 추정) */
    val kind: String? get() = if (!isCash) null else k ?: guessKind(n)

    fun toJson(): JSONObject = JSONObject().put("s", s).put("q", q).apply {
        if (n.isNotBlank()) put("n", n)
        if (a != null) put("a", a)
        if (k != null) put("k", k)
        if (d != null) put("d", d)
    }

    companion object {
        val KINDS = listOf("cash" to "현금", "deposit" to "예금·적금", "fund" to "펀드", "etc" to "기타")
        fun kindLabel(k: String?) = KINDS.firstOrNull { it.first == k }?.second ?: "기타"

        fun guessKind(name: String): String = when {
            Regex("예금|적금|저축").containsMatchIn(name) -> "deposit"
            Regex("TDF|펀드|투자신탁|채권|채|퀄리티|증권").containsMatchIn(name) -> "fund"
            Regex("현금|CMA|MMF|예수금|RP").containsMatchIn(name) -> "cash"
            else -> "etc"
        }

        fun fromJson(o: JSONObject) = Holding(
            s = o.optString("s").trim().uppercase(),
            n = o.optString("n", ""),
            q = o.optDouble("q", 0.0),
            a = if (o.has("a") && !o.isNull("a")) o.optDouble("a") else null,
            k = o.optString("k", "").ifBlank { null },
            d = o.optString("d", "").ifBlank { null },
        )

        /** 국내 코드(6자리 숫자, 또는 0101N0 같은 신규 영숫자 코드)는 시장(.KS/.KQ)을 서버가 판별하도록 .KR 로 */
        fun normSymbol(raw: String): String {
            val s = raw.trim().uppercase()
            val kr = Regex("^\\d[0-9A-Z]{4}\\d$").matches(s) && Regex("\\d{2}").containsMatchIn(s)
            return if (kr) "$s.KR" else s
        }
    }
}

object HoldingsStore {
    private fun sp(c: Context) = c.getSharedPreferences("stockmap", Context.MODE_PRIVATE)

    /** 아직 한 번도 저장 안 했으면 null (→ 서버 목록으로 채움) */
    fun load(c: Context): List<Holding>? {
        val raw = sp(c).getString("holdings", null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Holding.fromJson(arr.getJSONObject(it)) }
        }.getOrNull()
    }

    /** edited=true: 사용자가 편집 화면에서 저장한 목록 (서버 목록이 바뀌어도 덮어쓰지 않음) */
    fun save(c: Context, list: List<Holding>, edited: Boolean) {
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        sp(c).edit().putString("holdings", arr.toString()).putBoolean("user_edited", edited).apply()
    }

    fun userEdited(c: Context): Boolean = sp(c).getBoolean("user_edited", false)

    fun resetToServer(c: Context) = sp(c).edit().remove("holdings").putBoolean("user_edited", false).apply()
}

object Net {
    fun get(url: String): String {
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

    /** https://host/p/<토큰> → https://host */
    fun origin(pageUrl: String): String? {
        val i = pageUrl.indexOf("/p/")
        return if (pageUrl.startsWith("https://") && i > 0) pageUrl.substring(0, i) else null
    }

    /** 서버에 넣어 둔 종목 목록 (편집 화면 초기값) */
    fun fetchServerHoldings(pageUrl: String): List<Holding> {
        val api = (Api.dataUrl(pageUrl) ?: error("주소 형식 오류")) + "/holdings"
        val arr = JSONObject(get(api)).getJSONArray("holdings")
        return (0 until arr.length()).map { Holding.fromJson(arr.getJSONObject(it)) }
    }

    /** 공개 시세로 내 종목의 원화 평가금액·등락을 계산 → 위젯이 그리는 JSON 형식 */
    fun computePortfolioJson(pageUrl: String, holdings: List<Holding>): String {
        val base = origin(pageUrl) ?: error("주소 형식 오류")
        val syms = holdings.map { Holding.normSymbol(it.s) }.filter { it.isNotBlank() }.distinct()
        if (syms.isEmpty()) {
            return JSONObject().put("items", JSONArray()).put("total_krw", 0).put("day_pl_krw", 0)
                .put("updated_at", System.currentTimeMillis() / 1000).toString()
        }
        val data = JSONObject(get("$base/api/quotes?s=" + URLEncoder.encode(syms.joinToString(","), "UTF-8")))
        return portfolioFromQuotes(holdings, data)
    }

    /** /api/quotes 응답 + 내 종목 → 위젯 JSON (네트워크 없음, 테스트 가능) */
    fun portfolioFromQuotes(holdings: List<Holding>, data: JSONObject): String {
        val out = JSONObject()
        val quotes = data.getJSONObject("quotes")
        val fx = data.getJSONObject("fx")
        var total = 0.0
        var dayPl = 0.0
        val items = holdings.map { h ->
            val q = quotes.optJSONObject(Holding.normSymbol(h.s))
            val price = q?.takeUnless { it.isNull("price") }?.optDouble("price")
            val prev = q?.takeUnless { it.isNull("prev_close") }?.optDouble("prev_close")
            val rate = q?.optString("currency")?.let { if (fx.has(it)) fx.getDouble(it) else null }
            val value = if (price != null && rate != null) price * h.q * rate else 0.0
            val pl = if (price != null && prev != null && rate != null) (price - prev) * h.q * rate else 0.0
            total += value; dayPl += pl
            JSONObject()
                .put("kind", h.kind ?: JSONObject.NULL)
                .put("name", h.n.ifBlank { q?.optString("name") ?: h.s })
                .put("value_krw", value)
                .put("change_pct", q?.takeUnless { it.isNull("change_pct") }?.optDouble("change_pct") ?: JSONObject.NULL)
        }.sortedByDescending { it.getDouble("value_krw") }
        val prevTotal = total - dayPl
        return out.put("items", JSONArray(items)).put("total_krw", total).put("day_pl_krw", dayPl)
            .put("day_pl_pct", if (prevTotal != 0.0) dayPl / prevTotal * 100 else JSONObject.NULL)
            .put("updated_at", data.optLong("updated_at", System.currentTimeMillis() / 1000))
            .toString()
    }
}
