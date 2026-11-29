package com.komi.stockmap

import android.content.Context
import org.json.JSONObject

/**
 * 새 버전 알림: 서버의 /dl/<토큰>/version.json 과 설치된 버전을 비교한다.
 * (플레이스토어 앱이 아니라서 자동 업데이트가 없으므로, 알려 주고 내려받기 화면을 연다)
 */
object Updater {
    private fun sp(c: Context) = c.getSharedPreferences("stockmap", Context.MODE_PRIVATE)

    /** https://host/p/<토큰> → https://host/dl/<토큰>/ */
    fun downloadPageUrl(pageUrl: String): String? {
        val u = pageUrl.substringBefore('#').substringBefore('?').trimEnd('/')
        val i = u.indexOf("/p/")
        if (!u.startsWith("https://") || i < 0) return null
        return u.substring(0, i) + "/dl/" + u.substring(i + 3) + "/"
    }

    fun apkUrl(pageUrl: String): String? = downloadPageUrl(pageUrl)?.plus("StockMap.apk")

    /** 서버의 최신 버전 (versionCode, versionName). 실패하면 null */
    fun fetchLatest(pageUrl: String): Pair<Int, String>? = runCatching {
        val o = JSONObject(Net.get(downloadPageUrl(pageUrl)!! + "version.json"))
        o.getInt("versionCode") to o.optString("versionName")
    }.getOrNull()

    /** 확인 결과를 저장. 새 버전이 있으면 그 이름, 없으면 null */
    fun check(c: Context): String? {
        val latest = fetchLatest(Prefs.pageUrl(c)) ?: return availableName(c)
        sp(c).edit().putLong("update_checked_at", System.currentTimeMillis()).apply()
        val newer = latest.first > BuildConfig.VERSION_CODE
        sp(c).edit().putString("update_name", if (newer) latest.second else null).apply()
        return if (newer) latest.second else null
    }

    /** 위젯용: 하루에 한 번 정도만 확인 */
    fun checkIfDue(c: Context) {
        val last = sp(c).getLong("update_checked_at", 0)
        if (System.currentTimeMillis() - last > 12 * 3600_000L) check(c)
    }

    fun availableName(c: Context): String? = sp(c).getString("update_name", null)
}
