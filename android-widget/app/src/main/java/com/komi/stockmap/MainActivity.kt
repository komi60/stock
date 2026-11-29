package com.komi.stockmap

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** 설정 화면: 위젯에 표시할 보유 종목 편집 (휴대폰에 저장) */
class MainActivity : Activity() {
    private lateinit var rows: LinearLayout
    private lateinit var status: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "보유 종목 설정"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        root.addView(TextView(this).apply {
            text = "국내는 6자리 코드(예: 005930), 미국은 티커(예: AAPL). 현금·예금·펀드는 코드에 KRW, 수량에 금액. " +
                "이름을 비우면 자동으로 채워요. 평단은 선택. 여기서 저장하면 서버 목록 대신 이 목록을 씁니다."
            textSize = 13f
            alpha = 0.7f
            setPadding(0, 0, 0, dp(10))
        })
        root.addView(rowView(header = true))
        rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(rows) },
            LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        status = TextView(this).apply { textSize = 12f; alpha = 0.7f; setPadding(0, dp(6), 0, dp(6)) }
        root.addView(status)

        // 위젯 투명도: 움직이면 바로 위젯에 반영 (네트워크 없이 다시 그림)
        root.addView(slider("위젯 배경", 0, 100, Prefs.bgOpacity(this),
            { v -> if (v == 0) "완전 투명" else "불투명 $v%" }) { Prefs.setBgOpacity(this, it) })
        root.addView(slider("종목 칸", 30, 100, Prefs.tileOpacity(this),
            { v -> if (v == 100) "불투명" else "불투명 $v%" }) { Prefs.setTileOpacity(this, it) })
        root.addView(Switch(this).apply {
            text = "총액 숨기기 (위젯에 금액 대신 ••••••, 등락률만 표시)"
            textSize = 13f
            isChecked = Prefs.hideTotal(this@MainActivity)
            setPadding(0, dp(4), 0, dp(4))
            setOnCheckedChangeListener { _, on ->
                Prefs.setHideTotal(this@MainActivity, on)
                StockMapWidget.drawAll(this@MainActivity)
            }
        })

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(Button(this).apply {
            text = "+ 종목 추가"
            setOnClickListener { addRow(null).let { r -> (r.getChildAt(0) as EditText).requestFocus() } }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        buttons.addView(Button(this).apply {
            text = "저장"
            setOnClickListener { save() }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
        root.addView(buttons)
        setContentView(root)
        // 안드로이드 15+ 전체화면 모드 대비: 상태바·내비게이션 바·키보드에 가리지 않도록 안쪽 여백
        if (android.os.Build.VERSION.SDK_INT >= 35) root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or
                android.view.WindowInsets.Type.displayCutout())
            val ime = insets.getInsets(android.view.WindowInsets.Type.ime())
            val decorTop = IntArray(2).also { v.getLocationInWindow(it) }[1]
            v.setPadding(dp(16) + bars.left, dp(12) + maxOf(0, bars.top - decorTop),
                dp(16) + bars.right, dp(12) + maxOf(bars.bottom, ime.bottom))
            insets
        }
        if (android.os.Build.VERSION.SDK_INT >= 35) root.post { root.requestApplyInsets() }

        StockMapWidget.schedulePeriodic(this)
        if (Api.dataUrl(Prefs.pageUrl(this)) == null) askUrl() else loadList()
    }

    private fun slider(label: String, min: Int, max: Int, value: Int,
                       describe: (Int) -> String, onChange: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(2))
        }
        val name = TextView(this).apply { text = label; textSize = 13f }
        val valueText = TextView(this).apply { textSize = 12f; alpha = 0.7f; text = describe(value); gravity = Gravity.END }
        val bar = SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            contentDescription = "$label 투명도"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                    valueText.text = describe(p + min)
                    if (fromUser) { onChange(p + min); StockMapWidget.drawAll(this@MainActivity) }
                }
                override fun onStartTrackingTouch(sb: SeekBar) {}
                override fun onStopTrackingTouch(sb: SeekBar) {}
            })
        }
        row.addView(name, LinearLayout.LayoutParams(dp(72), WRAP_CONTENT))
        row.addView(bar, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(valueText, LinearLayout.LayoutParams(dp(84), WRAP_CONTENT))
        return row
    }

    // ─── 목록 ───────────────────────────────────────────────

    private fun loadList() {
        val local = HoldingsStore.load(this)
        if (local != null && HoldingsStore.userEdited(this)) {
            show(local); status.text = "직접 저장한 목록 (${local.size}종목) · 메뉴에서 서버 목록으로 되돌릴 수 있어요"; return
        }
        status.text = "서버에서 목록 불러오는 중…"
        Thread {
            val r = runCatching { Net.fetchServerHoldings(Prefs.pageUrl(this)) }
            runOnUiThread {
                r.onSuccess { show(it); status.text = "서버 목록 (${it.size}종목) · 자동 갱신 중. 고쳐서 저장하면 이 목록으로 고정" }
                 .onFailure { show(emptyList()); status.text = "목록을 못 불러왔어요: ${it.message}" }
            }
        }.start()
    }

    private fun show(list: List<Holding>) {
        rows.removeAllViews()
        if (list.isEmpty()) addRow(null) else list.forEach { addRow(it) }
    }

    private fun field(hint: String, numeric: Boolean, weight: Float) = EditText(this).apply {
        this.hint = hint
        textSize = 14f
        setSingleLine()
        inputType = if (numeric) InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, weight)
    }

    private fun rowView(header: Boolean = false): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        if (header) {
            listOf("코드" to 1.1f, "이름" to 1.4f, "수량" to 0.9f, "평단" to 1f).forEach { (t, w) ->
                addView(TextView(context).apply { text = t; textSize = 12f; alpha = 0.6f },
                    LinearLayout.LayoutParams(0, WRAP_CONTENT, w))
            }
            addView(View(context), LinearLayout.LayoutParams(dp(40), 1))
        }
    }

    private fun addRow(h: Holding?): LinearLayout {
        val row = rowView()
        row.addView(field("005930", false, 1.1f).apply { setText(h?.s ?: "") })
        row.addView(field("자동", false, 1.4f).apply {
            inputType = InputType.TYPE_CLASS_TEXT; setText(h?.n ?: "")
        })
        row.addView(field("0", true, 0.9f).apply { setText(h?.q?.let(::fmt) ?: "") })
        row.addView(field("선택", true, 1f).apply { setText(h?.a?.let(::fmt) ?: "") })
        row.addView(ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_delete)
            background = null
            contentDescription = "삭제"
            setOnClickListener { rows.removeView(row) }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        rows.addView(row)
        return row
    }

    private fun fmt(v: Double): String =
        if (v == Math.floor(v) && v < 1e15) v.toLong().toString() else v.toString()

    private fun readRows(): Pair<List<Holding>, List<String>> {
        val list = mutableListOf<Holding>()
        val problems = mutableListOf<String>()
        for (i in 0 until rows.childCount) {
            val r = rows.getChildAt(i) as LinearLayout
            val code = (r.getChildAt(0) as EditText).text.toString().trim().uppercase()
            val name = (r.getChildAt(1) as EditText).text.toString().trim()
            val qty = (r.getChildAt(2) as EditText).text.toString().replace(",", "").toDoubleOrNull()
            val avg = (r.getChildAt(3) as EditText).text.toString().replace(",", "").toDoubleOrNull()
            if (code.isEmpty() && qty == null) continue  // 빈 줄
            if (code.isEmpty() || !code.matches(Regex("[A-Z0-9.\\-=^]{1,20}"))) { problems += "${i + 1}번째 줄 코드"; continue }
            if (qty == null || qty <= 0) { problems += "${i + 1}번째 줄 수량"; continue }
            list += Holding(code, name, qty, avg?.takeIf { it > 0 })
        }
        return list to problems
    }

    private fun save() {
        val (list, problems) = readRows()
        if (problems.isNotEmpty()) {
            Toast.makeText(this, "확인해 주세요: " + problems.joinToString(", "), Toast.LENGTH_LONG).show()
            return
        }
        HoldingsStore.save(this, list, edited = true)
        StockMapWidget.drawAll(this, message = "갱신 중…")
        StockMapWidget.refreshNow(this)
        status.text = "저장했어요 (${list.size}종목). 위젯에 곧 반영됩니다."
        Toast.makeText(this, "저장했어요", Toast.LENGTH_SHORT).show()
    }

    // ─── 새 버전 알림 ───────────────────────────────────────

    override fun onResume() {
        super.onResume()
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
