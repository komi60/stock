package com.komi.stockmap

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * 설정 화면 (v2.1): 토스처럼 국내 / 해외·기타 / 현금·예금·펀드 구역별 카드 목록.
 * 줄을 누르면 종류에 맞는 편집 창(종목: 코드·수량·평단, 현금성: 종류·이름·금액)이 뜨고, 저장하면 바로 위젯에 반영된다.
 */
class MainActivity : Activity() {
    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private lateinit var applyButton: Button
    @Volatile internal var applying = false
    private var holdings: MutableList<Holding> = mutableListOf()
    private val stale = 30L  // 이 일수가 지난 현금성 금액은 "업데이트 필요"

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val num = NumberFormat.getIntegerInstance(Locale.KOREA)
    private fun won(v: Double) = num.format(Math.round(v)) + "원"
    private fun fmt(v: Double): String =
        if (v == Math.floor(v) && v < 1e15) v.toLong().toString() else v.toString()
    private fun themeColor(attr: Int): Int {
        val tv = TypedValue(); theme.resolveAttribute(attr, tv, true)
        return if (tv.resourceId != 0) getColor(tv.resourceId) else tv.data
    }
    // 토스 계열 색: 밝은/어두운 모드
    private val night get() = (resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
    private val pageBg get() = if (night) 0xFF101216.toInt() else 0xFFF2F4F6.toInt()
    private val cardBg get() = if (night) 0xFF1E2025.toInt() else 0xFFFFFFFF.toInt()
    private val ink get() = if (night) 0xFFF2F4F6.toInt() else 0xFF191F28.toInt()
    private val up = 0xFFE5414C.toInt()
    private val down = 0xFF2F78E6.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "내 자산"
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(24))
        }
        val scroll = ScrollView(this).apply { addView(content); isFillViewport = true; setBackgroundColor(pageBg) }
        applyButton = Button(this).apply {
            text = "위젯에 반영"; textSize = 16f; isAllCaps = false; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0xFF3182F6.toInt()) }
            contentDescription = "지금 목록과 최신 시세로 위젯 다시 그리기"
            setOnClickListener { applyToWidget(showResult = true) }
        }
        val bottom = LinearLayout(this).apply {
            setPadding(dp(16), dp(8), dp(16), dp(10)); setBackgroundColor(pageBg)
            addView(applyButton, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(pageBg)
            addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(bottom, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        setContentView(root)
        // 안드로이드 15+ 전체화면 모드 대비: 상태바·내비게이션 바·키보드에 가리지 않도록
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener { v, insets ->
                val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or
                    android.view.WindowInsets.Type.displayCutout())
                val ime = insets.getInsets(android.view.WindowInsets.Type.ime())
                val decorTop = IntArray(2).also { v.getLocationInWindow(it) }[1]
                v.setPadding(bars.left, maxOf(0, bars.top - decorTop), bars.right, maxOf(bars.bottom, ime.bottom))
                insets
            }
            root.post { root.requestApplyInsets() }
        }
        status = TextView(this).apply { textSize = 12f; alpha = 0.6f }

        StockMapWidget.schedulePeriodic(this)
        AutoRefresh.scheduleNext(this)
        if (Api.dataUrl(Prefs.pageUrl(this)) == null) askUrl() else loadList()
    }

    // ─── 목록 불러오기 ──────────────────────────────────────

    private fun loadList() {
        val local = HoldingsStore.load(this)
        if (local != null && HoldingsStore.userEdited(this)) {
            holdings = local.toMutableList()
            status.text = "직접 고친 목록 · 메뉴에서 서버 목록으로 되돌릴 수 있어요"
            render(); return
        }
        holdings = (local ?: emptyList()).toMutableList()
        status.text = "서버 목록 불러오는 중…"
        render()
        Thread {
            val r = runCatching { Net.fetchServerHoldings(Prefs.pageUrl(this)) }
            runOnUiThread {
                r.onSuccess { holdings = it.toMutableList(); status.text = "서버 목록 · 자동 갱신 중 (고치면 이 목록으로 고정)" }
                 .onFailure { status.text = "목록을 못 불러왔어요: ${it.message}" }
                render()
            }
        }.start()
    }

    /** 위젯이 마지막으로 받은 시세 (이름 → 평가금액·등락률) */
    private fun lastValues(): Map<String, Item> =
        Prefs.lastJson(this)?.let { runCatching { Portfolio.parse(it) }.getOrNull() }
            ?.items?.associateBy { it.name } ?: emptyMap()

    // ─── 화면 그리기 ────────────────────────────────────────

    /** 테스트에서도 쓰는 구역 나누기: 국내 / 해외·기타 시세 / 현금·예금·펀드 */
    internal fun sections(list: List<Holding>): List<Pair<String, List<Pair<Int, Holding>>>> {
        val idx = list.withIndex().map { it.index to it.value }
        val kr = idx.filter { !it.second.isCash && Holding.normSymbol(it.second.s).endsWith(".KR") }
        val cash = idx.filter { it.second.isCash }
        val other = idx.filter { it !in kr && it !in cash }
        return listOf("국내 주식·ETF" to kr, "해외·기타 시세" to other, "현금·예금·펀드" to cash)
    }

    internal fun render() {
        content.removeAllViews()
        val values = lastValues()
        val hide = Prefs.hideTotal(this)
        fun valueOf(h: Holding): Double? = if (h.isCash) h.q else values[h.n]?.valueKrw

        // 요약 카드 (+ 현금 제외 버튼)
        val excl = Prefs.excludeCash(this)
        val cashSum = holdings.filter { it.isCash && it.kind != "fund" }.sumOf { it.q }
        val total = holdings.sumOf { valueOf(it) ?: 0.0 } - if (excl) cashSum else 0.0
        content.addView(card().apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                addView(label(if (excl) "투자 자산 (현금 제외)" else "총 자산", 13f, alpha = 0.6f),
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(toggleChip(if (excl) "현금 제외 중" else "현금 제외", excl) {
                    Prefs.setExcludeCash(this@MainActivity, !excl)
                    StockMapWidget.drawAll(this@MainActivity); render()
                })
            })
            addView(label(if (hide) "••••••원" else won(total), 24f, bold = true))
            addView(label(when {
                    hide -> "투자 •• · 현금·예금 ••"
                    excl -> "현금·예금 ${TreemapRenderer.shortWon(cashSum)}은 위젯과 총액에서 빠져 있어요"
                    else -> "투자 ${TreemapRenderer.shortWon(total - cashSum)} · 현금·예금 ${TreemapRenderer.shortWon(cashSum)}"
                }, 13f, alpha = 0.7f).apply { setPadding(0, dp(4), 0, 0) })
        })
        content.addView(status.also { (it.parent as? LinearLayout)?.removeView(it); it.setPadding(dp(4), dp(6), 0, dp(4)) })

        // 미국장: 선물 + 보유·연관 종목의 프리/애프터 등락, 관련 뉴스
        Market.load(this)?.let { m -> addMarketSection(m) }

        for ((title, rows) in sections(holdings)) {
            if (rows.isEmpty()) continue
            val sum = rows.sumOf { valueOf(it.second) ?: 0.0 }
            content.addView(sectionHeader(title, if (hide) "" else TreemapRenderer.shortWon(sum)))
            val box = card().apply { setPadding(0, dp(4), 0, dp(4)) }
            rows.forEachIndexed { n, (i, h) ->
                if (n > 0) box.addView(divider())
                box.addView(if (h.isCash) cashRow(i, h, hide) else stockRow(i, h, values[h.n], hide))
            }
            content.addView(box)
        }

        // 추가 버튼
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(14), 0, dp(6))
            addView(pill("+ 종목 추가") { editStock(null) }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(pill("+ 현금·예금 추가") { editCash(null) },
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
        })

        // 표시 설정
        content.addView(sectionHeader("위젯 표시", ""))
        content.addView(card().apply {
            setPadding(dp(14), dp(10), dp(14), dp(10))
            addView(label("현금·예금", 13f, bold = true))
            addView(RadioGroup(this@MainActivity).apply {
                orientation = RadioGroup.HORIZONTAL
                val opts = listOf(Portfolio.CASH_EACH to "따로", Portfolio.CASH_GROUP to "한 칸으로", Portfolio.CASH_SEPARATE to "지도에서 빼기")
                for ((v, t) in opts) addView(RadioButton(this@MainActivity).apply {
                    id = 1000 + v; text = t; textSize = 13f; isChecked = Prefs.cashMode(this@MainActivity) == v
                })
                setOnCheckedChangeListener { _, id ->
                    Prefs.setCashMode(this@MainActivity, id - 1000); StockMapWidget.drawAll(this@MainActivity)
                }
            })
            addView(label("펀드는 투자자산이라 항상 따로 표시돼요. '지도에서 빼기'는 총액엔 포함하고 위쪽에 현금 금액만, " +
                "맨 위 '현금 제외' 버튼은 총액에서도 완전히 뺍니다.",
                11.5f, alpha = 0.55f).apply { setPadding(0, 0, 0, dp(8)) })
            addView(slider("위젯 배경", 0, 100, Prefs.bgOpacity(this@MainActivity),
                { v -> if (v == 0) "완전 투명" else "불투명 $v%" }) { Prefs.setBgOpacity(this@MainActivity, it) })
            addView(slider("종목 칸", 30, 100, Prefs.tileOpacity(this@MainActivity),
                { v -> if (v == 100) "불투명" else "불투명 $v%" }) { Prefs.setTileOpacity(this@MainActivity, it) })
            addView(Switch(this@MainActivity).apply {
                text = "미국장 티커 줄 (선물·프리·애프터)"
                textSize = 13f
                isChecked = Prefs.showTicker(this@MainActivity)
                setPadding(0, dp(6), 0, dp(2))
                setOnCheckedChangeListener { _, on ->
                    Prefs.setShowTicker(this@MainActivity, on); StockMapWidget.drawAll(this@MainActivity)
                }
            })
            addView(Switch(this@MainActivity).apply {
                text = "총액 숨기기 (금액 대신 ••••••)"
                textSize = 13f
                isChecked = Prefs.hideTotal(this@MainActivity)
                setPadding(0, dp(6), 0, dp(2))
                setOnCheckedChangeListener { _, on ->
                    Prefs.setHideTotal(this@MainActivity, on); StockMapWidget.drawAll(this@MainActivity); render()
                }
            })
        })

        // 자동 갱신 상태 + 배터리 제한 해제
        content.addView(sectionHeader("자동 갱신", ""))
        content.addView(card().apply {
            setPadding(dp(14), dp(10), dp(14), dp(10))
            val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            fun t(ms: Long) = if (ms <= 0) "—" else java.time.Instant.ofEpochMilli(ms)
                .atZone(java.time.ZoneId.systemDefault()).format(hm)
            val open = AutoRefresh.isMarketOpen()
            addView(label("장중(한국·미국) ${AutoRefresh.MARKET_MINUTES}분 · 그 외 ${AutoRefresh.IDLE_MINUTES}분마다", 13f, bold = true))
            addView(label("지금 ${if (open) "장중" else "장 마감"} · 마지막 갱신 ${t(AutoRefresh.lastRefreshAt(this@MainActivity))}" +
                " · 다음 예정 ${t(AutoRefresh.nextRefreshAt(this@MainActivity))}", 12.5f, alpha = 0.65f)
                .apply { setPadding(0, dp(4), 0, dp(6)) })
            val pm = getSystemService(android.os.PowerManager::class.java)
            val unrestricted = pm?.isIgnoringBatteryOptimizations(packageName) == true
            if (unrestricted) {
                addView(label("배터리 제한 없음 ✓ — 대기 중에도 제때 갱신돼요", 12.5f).apply { setTextColor(0xFF1E9E5A.toInt()) })
            } else {
                addView(label("갤럭시 절전 기능이 자동 갱신을 늦출 수 있어요. 아래 버튼으로 이 앱만 제한을 풀어 주세요.",
                    12f, alpha = 0.65f).apply { setPadding(0, 0, 0, dp(6)) })
                addView(pill("배터리 제한 해제") {
                    runCatching {
                        startActivity(Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")))
                    }.onFailure {
                        startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                })
            }
        })
    }

    private fun pctText(v: Double?) = v?.let { (if (it > 0) "+" else "") + String.format(Locale.US, "%.2f%%", it) } ?: "—"
    private fun pctColor(v: Double?) = v?.let { if (it > 0) up else if (it < 0) down else null }

    private fun ago(epochSec: Long): String {
        val m = (System.currentTimeMillis() / 1000 - epochSec) / 60
        return when { m < 1 -> "방금"; m < 60 -> "${m}분 전"; m < 1440 -> "${m / 60}시간 전"; else -> "${m / 1440}일 전" }
    }

    private fun addMarketSection(m: Market) {
        val sess = (m.stocks.firstOrNull()?.sessionLabel ?: "")
        content.addView(sectionHeader("미국장", if (sess.isNotEmpty()) "$sess · ${ago(m.updatedAt)} 기준" else ""))
        val box = card().apply { setPadding(0, dp(4), 0, dp(4)) }
        (m.futures + m.stocks).forEachIndexed { n, q ->
            if (n > 0) box.addView(divider())
            val sub = when (q.session) {
                "futures" -> "${q.symbol} · 24시간 거래"
                "pre", "post" -> "${q.symbol} · ${q.sessionLabel} (정규장 ${pctText(q.regularPct)})"
                else -> "${q.symbol} · ${q.sessionLabel}"
            }
            box.addView(row(q.name, sub, pctText(q.pct), "", null) {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://finance.yahoo.com/quote/${Uri.encode(q.symbol)}")))
            }.also { r ->  // 등락률 색
                ((r.getChildAt(1) as LinearLayout).getChildAt(0) as TextView).apply {
                    pctColor(q.pct)?.let { setTextColor(it) }; typeface = Typeface.DEFAULT_BOLD
                }
            })
            q.issue?.let { iss ->  // 주요 이슈: 이 종목의 최신 헤드라인 (Toss 'AI 시그널'처럼 왜 움직였는지 단서)
                box.addView(label("💬 ${iss.title}", 12.5f, alpha = 0.8f).apply {
                    maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(dp(16), 0, dp(16), dp(10))
                    isClickable = true
                    setOnClickListener { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(iss.link))) } }
                })
            }
        }
        content.addView(box)

        // 주요 일정 (Stock Events 방식: 실적·배당락·배당 지급, D-day)
        if (m.events.isNotEmpty()) {
            content.addView(sectionHeader("주요 일정", "실적·배당 · 미국 현지 날짜"))
            val eb = card().apply { setPadding(0, dp(4), 0, dp(4)) }
            m.events.take(8).forEachIndexed { n, ev ->
                if (n > 0) eb.addView(divider())
                val date = java.time.Instant.ofEpochSecond(ev.time).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                val soon = ev.dDay() in 0..7
                eb.addView(row("${ev.name} ${ev.typeLabel}", "${ev.symbol} · ${date.monthValue}월 ${date.dayOfMonth}일 (${date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.KOREAN)})",
                    ev.dDayText(), "", null) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://finance.yahoo.com/quote/${Uri.encode(ev.symbol)}")))
                }.also { r ->
                    ((r.getChildAt(1) as LinearLayout).getChildAt(0) as TextView).apply {
                        typeface = Typeface.DEFAULT_BOLD; if (soon) setTextColor(0xFFE08A00.toInt())
                    }
                })
            }
            content.addView(eb)
        }

        if (m.news.isNotEmpty()) {
            val ko = m.news.filter { it.lang == "ko" }; val en = m.news.filter { it.lang != "ko" }
            content.addView(sectionHeader("관련 뉴스", "한글 ${ko.size} · 영문 ${en.size} · 누르면 원문"))
            val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 0, 0, dp(6)) }
            val nb = card().apply { setPadding(0, dp(4), 0, dp(4)) }
            fun fill(list: List<UsNews>) {
                nb.removeAllViews()
                list.take(10).forEachIndexed { n, item -> if (n > 0) nb.addView(divider()); nb.addView(newsRow(item)) }
                if (list.isEmpty()) nb.addView(label("기사가 없어요", 13f, alpha = 0.55f).apply { setPadding(dp(16), dp(12), dp(16), dp(12)) })
            }
            val opts = listOf("전체" to m.news, "한글" to ko, "영문" to en)
            val chips = mutableListOf<TextView>()
            opts.forEachIndexed { i, (t, list) ->
                val c = toggleChip(t, i == newsTab) { }
                c.setOnClickListener { newsTab = i; chips.forEachIndexed { j, x -> styleChip(x, j == i) }; fill(list) }
                chips += c
                tabs.addView(c, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(6) })
            }
            content.addView(tabs)
            fill(opts[newsTab.coerceIn(0, 2)].second)
            content.addView(nb)
        }
    }

    private var newsTab = 0

    private fun newsRow(item: UsNews) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(10), dp(16), dp(10))
        val tv = TypedValue(); theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
        setBackgroundResource(tv.resourceId)
        isClickable = true
        setOnClickListener { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link))) } }
        addView(label(item.title, 14f).apply { maxLines = 2; ellipsize = android.text.TextUtils.TruncateAt.END })
        val tag = if (item.lang == "ko") "한글" else "EN"
        addView(label("$tag · ${item.tickers.joinToString(" ")} · ${item.publisher} · ${ago(item.time)}", 12f, alpha = 0.55f)
            .apply { setPadding(0, dp(3), 0, 0) })
    }

    private fun stockRow(index: Int, h: Holding, v: Item?, hide: Boolean) = row(
        title = h.n.ifBlank { h.s },
        sub = "${h.s} · ${fmt(h.q)}${if (h.s == "GC=F") "온스" else "주"}",
        right = if (v == null) "—" else if (hide) "••" else won(v.valueKrw),
        right2 = v?.changePct?.let { (if (it > 0) "+" else "") + String.format(Locale.US, "%.2f%%", it) } ?: "",
        right2Color = v?.changePct?.let { if (it > 0) up else if (it < 0) down else null },
    ) { editStock(index) }

    private fun cashRow(index: Int, h: Holding, hide: Boolean): View {
        val days = h.d?.let { runCatching { ChronoUnit.DAYS.between(LocalDate.parse(it), LocalDate.now()) }.getOrNull() }
        val when_ = when { days == null -> "기준일 없음"; days == 0L -> "오늘 기준"; else -> "${days}일 전 기준" }
        val old = days == null || days > stale
        return row(
            title = h.n.ifBlank { Holding.kindLabel(h.kind) },
            sub = "${Holding.kindLabel(h.kind)} · $when_",
            right = if (hide) "••" else won(h.q),
            right2 = if (old) "업데이트 필요" else "",
            right2Color = if (old) 0xFFE08A00.toInt() else null,
        ) { editCash(index) }
    }

    // ─── 편집 창 ────────────────────────────────────────────

    /** 목록 변경을 저장하고 위젯에 반영 (index=null 이면 추가, holding=null 이면 삭제) */
    internal fun applyEdit(index: Int?, holding: Holding?) {
        when {
            index == null && holding != null -> holdings.add(holding)
            index != null && holding == null -> holdings.removeAt(index)
            index != null && holding != null -> holdings[index] = holding
        }
        HoldingsStore.save(this, holdings, edited = true)
        status.text = "저장했어요 (${holdings.size}개)"
        render()
        applyToWidget(showResult = false)
    }

    /**
     * '위젯에 반영': 백그라운드 작업 대기열(배터리 절약으로 늦어질 수 있음)을 거치지 않고
     * 지금 목록 + 최신 시세로 바로 계산해서 위젯을 다시 그린다.
     */
    internal fun applyToWidget(showResult: Boolean) {
        if (applying) return
        applying = true
        applyButton.isEnabled = false
        applyButton.text = "반영 중…"
        StockMapWidget.drawAll(this, message = "갱신 중…")
        val list = holdings.toList()
        val url = Prefs.pageUrl(this)
        Thread {
            val r = runCatching {
                val json = Net.computePortfolioJson(url, list)
                Portfolio.parse(json)  // 형식 확인
                Prefs.setLastJson(this, json)
                Market.refresh(this, url, list)
                getSharedPreferences("stockmap", MODE_PRIVATE).edit()
                    .putLong("last_refresh_at", System.currentTimeMillis()).apply()
            }
            runOnUiThread {
                applying = false
                applyButton.isEnabled = true
                applyButton.text = "위젯에 반영"
                if (isFinishing) return@runOnUiThread
                val d = StockMapWidget.drawAll(this, message = if (r.isFailure) "연결 실패" else null)
                val now = java.time.LocalTime.now().toString().substring(0, 5)
                r.onSuccess {
                    val msg = when {
                        d.widgets == 0 -> "홈 화면에 위젯이 없어요. 홈 화면 길게 누르기 → 위젯 → 내 종목 맵을 추가해 주세요"
                        d.updated == 0 -> "위젯 갱신 실패: ${d.error}"
                        else -> "위젯 ${d.updated}개에 반영했어요 ($now)"
                    }
                    status.text = msg
                    if (showResult || d.updated == 0) Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                }.onFailure {
                    status.text = "반영 실패: 인터넷 연결을 확인해 주세요"
                    Toast.makeText(this, "반영 실패: ${it.message}", Toast.LENGTH_LONG).show()
                }
                render()
            }
        }.start()
    }

    private fun form(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(8), dp(20), 0)
    }

    private fun field(parent: LinearLayout, title: String, value: String, hint: String, numeric: Boolean,
                      caps: Boolean = false): EditText {
        parent.addView(label(title, 12f, alpha = 0.6f).apply { setPadding(0, dp(10), 0, 0) })
        return EditText(this).apply {
            setText(value); this.hint = hint; textSize = 16f; setSingleLine()
            inputType = when {
                numeric -> InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                caps -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                else -> InputType.TYPE_CLASS_TEXT
            }
            parent.addView(this)
        }
    }

    internal fun editStock(index: Int?) {
        val h = index?.let { holdings[it] }
        val f = form()
        val code = field(f, "종목 코드", h?.s ?: "", "국내 6자리 (005930) · 미국 티커 (AAPL)", false, caps = true)
        val name = field(f, "이름 (비우면 자동)", h?.n ?: "", "삼성전자", false)
        val qty = field(f, "수량", h?.q?.let(::fmt) ?: "", "0", true)
        val avg = field(f, "평균 단가 (선택)", h?.a?.let(::fmt) ?: "", "국내는 원, 해외는 달러", true)
        val dlg = AlertDialog.Builder(this)
            .setTitle(if (h == null) "종목 추가" else "종목 편집")
            .setView(ScrollView(this).apply { addView(f) })
            .setPositiveButton("저장", null)
            .setNegativeButton("취소", null)
            .apply { if (index != null) setNeutralButton("삭제") { _, _ -> confirmDelete(index) } }
            .show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val c = code.text.toString().trim().uppercase()
            val q = qty.text.toString().replace(",", "").toDoubleOrNull()
            when {
                c.isEmpty() || !c.matches(Regex("[A-Z0-9.\\-=^]{1,20}")) || c == "KRW" -> code.error = "코드를 확인해 주세요"
                q == null || q <= 0 -> qty.error = "수량을 넣어 주세요"
                else -> {
                    applyEdit(index, Holding(c, name.text.toString().trim(), q,
                        avg.text.toString().replace(",", "").toDoubleOrNull()?.takeIf { it > 0 }))
                    dlg.dismiss()
                }
            }
        }
    }

    internal fun editCash(index: Int?) {
        val h = index?.let { holdings[it] }
        val f = form()
        f.addView(label("종류", 12f, alpha = 0.6f).apply { setPadding(0, dp(10), 0, dp(2)) })
        val kinds = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        Holding.KINDS.forEachIndexed { i, (k, t) ->
            kinds.addView(RadioButton(this).apply { id = 2000 + i; text = t; textSize = 13f; tag = k
                isChecked = (h?.kind ?: "cash") == k })
        }
        f.addView(kinds)
        val name = field(f, "이름", h?.n ?: "", "예: NH 현금성자산, 고려저축은행 정기예금", false)
        val amount = field(f, "금액 (원)", h?.q?.let { num.format(Math.round(it)) } ?: "", "0", false)
        amount.inputType = InputType.TYPE_CLASS_NUMBER
        amount.addTextChangedListener(commaWatcher(amount))
        val hint = label("", 12f, alpha = 0.6f)
        f.addView(hint)
        amount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val v = s.toString().replace(",", "").toDoubleOrNull()
                hint.text = if (v == null) "" else "= ${TreemapRenderer.shortWon(v)} · 저장하면 기준일이 오늘로 바뀌어요"
            }
        })
        amount.setText(amount.text.toString())  // 안내 문구 채우기
        val dlg = AlertDialog.Builder(this)
            .setTitle(if (h == null) "현금·예금 추가" else "현금·예금 편집")
            .setView(ScrollView(this).apply { addView(f) })
            .setPositiveButton("저장", null)
            .setNegativeButton("취소", null)
            .apply { if (index != null) setNeutralButton("삭제") { _, _ -> confirmDelete(index) } }
            .show()
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val v = amount.text.toString().replace(",", "").toDoubleOrNull()
            val k = kinds.findViewById<RadioButton>(kinds.checkedRadioButtonId)?.tag as? String ?: "cash"
            if (v == null || v < 0) { amount.error = "금액을 넣어 주세요"; return@setOnClickListener }
            applyEdit(index, Holding("KRW", name.text.toString().trim().ifBlank { Holding.kindLabel(k) }, v, null,
                k = k, d = LocalDate.now().toString()))
            dlg.dismiss()
        }
    }

    private fun confirmDelete(index: Int) {
        val h = holdings[index]
        AlertDialog.Builder(this).setMessage("'${h.n.ifBlank { h.s }}' 을(를) 지울까요?")
            .setPositiveButton("삭제") { _, _ -> applyEdit(index, null) }
            .setNegativeButton("취소", null).show()
    }

    /** 금액 입력 중 천 단위 쉼표 자동 */
    private fun commaWatcher(e: EditText) = object : TextWatcher {
        private var busy = false
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (busy) return
            val digits = s.toString().filter { it.isDigit() }.trimStart('0')
            val out = if (digits.isEmpty()) "" else num.format(digits.toBigInteger())
            if (out != s.toString()) { busy = true; e.setText(out); e.setSelection(out.length); busy = false }
        }
    }

    // ─── 작은 화면 조각들 ───────────────────────────────────

    private fun label(t: String, size: Float, bold: Boolean = false, alpha: Float = 1f) = TextView(this).apply {
        text = t; textSize = size; this.alpha = alpha; setTextColor(ink); if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(cardBg)
        }
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) }
    }

    private fun sectionHeader(title: String, right: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(dp(4), dp(18), dp(4), dp(0))
        addView(label(title, 15f, bold = true), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(label(right, 13f, alpha = 0.6f))
    }

    private fun divider() = View(this).apply {
        setBackgroundColor(0x1F888888)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 1).apply { marginStart = dp(16); marginEnd = dp(16) }
    }

    private fun row(title: String, sub: String, right: String, right2: String, right2Color: Int?,
                    onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(12))
        val tv = TypedValue(); theme.resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
        setBackgroundResource(tv.resourceId)
        isClickable = true
        setOnClickListener { onClick() }
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(title, 15.5f, bold = true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
            addView(label(sub, 12.5f, alpha = 0.55f).apply { maxLines = 1 })
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.END
            addView(label(right, 15f).apply { gravity = Gravity.END })
            if (right2.isNotEmpty()) addView(label(right2, 12.5f).apply {
                gravity = Gravity.END; right2Color?.let { setTextColor(it) } ?: run { alpha = 0.55f }
            })
        })
    }

    private fun toggleChip(text: String, on: Boolean, onClick: () -> Unit) = TextView(this).apply {
        this.text = text; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(12), dp(6), dp(12), dp(6))
        styleChip(this, on)
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun styleChip(v: TextView, on: Boolean) {
        v.setTextColor(if (on) Color.WHITE else 0xFF3182F6.toInt())
        v.background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat(); setColor(if (on) 0xFF3182F6.toInt() else 0x1A3182F6)
        }
        v.contentDescription = "${v.text} ${if (on) "켜짐" else "꺼짐"}"
    }

    private fun pill(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text; textSize = 14f; isAllCaps = false
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat(); setColor(0x1A3182F6)
        }
        setTextColor(0xFF3182F6.toInt())
        setOnClickListener { onClick() }
    }

    private fun slider(label: String, min: Int, max: Int, value: Int,
                       describe: (Int) -> String, onChange: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        val valueText = TextView(this).apply { textSize = 12f; alpha = 0.7f; text = describe(value); gravity = Gravity.END }
        val bar = SeekBar(this).apply {
            this.max = max - min; progress = value - min; contentDescription = "$label 투명도"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                    valueText.text = describe(p + min)
                    if (fromUser) { onChange(p + min); StockMapWidget.drawAll(this@MainActivity) }
                }
                override fun onStartTrackingTouch(sb: SeekBar) {}
                override fun onStopTrackingTouch(sb: SeekBar) {}
            })
        }
        row.addView(TextView(this).apply { text = label; textSize = 13f }, LinearLayout.LayoutParams(dp(68), WRAP_CONTENT))
        row.addView(bar, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(valueText, LinearLayout.LayoutParams(dp(84), WRAP_CONTENT))
        return row
    }

    // ─── 새 버전 알림 ───────────────────────────────────────

    override fun onResume() {
        super.onResume()
        if (::content.isInitialized && holdings.isNotEmpty()) render()
        Thread {
            val name = runCatching { Updater.check(this) }.getOrNull() ?: return@Thread
            runOnUiThread { if (!isFinishing) showUpdateDialog(name) }
        }.start()
    }

    private fun showUpdateDialog(name: String) {
        val apk = Updater.apkUrl(Prefs.pageUrl(this)) ?: return
        AlertDialog.Builder(this)
            .setTitle("새 버전 v$name 이 있어요")
            .setMessage("지금 버전은 v${BuildConfig.VERSION_NAME} 입니다.\n[업데이트]를 누르면 내려받기가 시작되고, " +
                "다 받은 뒤 알림에서 눌러 설치하면 됩니다. 설정과 종목 목록은 그대로 유지돼요.")
            .setPositiveButton("업데이트") { _, _ -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apk))) }
            .setNegativeButton("나중에", null)
            .show()
    }

    // ─── 메뉴 ───────────────────────────────────────────────

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, 1, 0, "지도 크게 보기")
        menu.add(0, 2, 1, "서버 목록으로 되돌리기")
        menu.add(0, 3, 2, "주소 변경")
        menu.add(0, 4, 3, "업데이트 확인 (v${BuildConfig.VERSION_NAME})")
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Prefs.pageUrl(this))))
            2 -> AlertDialog.Builder(this)
                .setMessage("휴대폰에서 고친 내용을 버리고 서버에 넣어 둔 목록으로 바꿀까요?")
                .setPositiveButton("바꾸기") { _, _ ->
                    HoldingsStore.resetToServer(this)
                    loadList()
                    StockMapWidget.refreshNow(this)
                }
                .setNegativeButton("취소", null).show()
            3 -> askUrl()
            4 -> Thread {
                val name = runCatching { Updater.check(this) }.getOrNull()
                runOnUiThread {
                    if (name != null) showUpdateDialog(name)
                    else Toast.makeText(this, "최신 버전이에요 (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                }
            }.start()
        }
        return true
    }

    private fun askUrl() {
        val input = EditText(this).apply {
            hint = "https://my-stock-map.ample.run/p/…"
            setText(Prefs.pageUrl(this@MainActivity))
            setSingleLine()
        }
        AlertDialog.Builder(this)
            .setTitle("내 주소")
            .setMessage("받으신 개인 주소(…/p/…)를 붙여 넣으세요.")
            .setView(input)
            .setPositiveButton("저장") { _, _ ->
                val url = input.text.toString().trim()
                if (Api.dataUrl(url) == null) {
                    Toast.makeText(this, "주소 형식이 맞지 않아요 (https://…/p/…)", Toast.LENGTH_LONG).show()
                    askUrl()
                } else {
                    Prefs.setPageUrl(this, url)
                    loadList()
                    StockMapWidget.refreshNow(this)
                }
            }
            .setCancelable(false)
            .show()
    }
}
