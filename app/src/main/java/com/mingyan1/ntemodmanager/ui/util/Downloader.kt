package com.mingyan1.ntemodmanager.ui.util

import com.mingyan1.ntemodmanager.templateApp
import okhttp3.Request

private const val REPO = "mingyan1/NTE-mod-Androidmanager"
private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"
private const val ATOM_URL = "https://github.com/$REPO/releases.atom"

/**
 * 检查最新版本。
 *
 * 优先走 GitHub API（能拿到更新日志和 APK 直链）；
 * 未登录的 API 每个 IP 每小时只有 60 次，超了会 403，
 * 这时退回 releases.atom（不限流），至少能提示有新版本并跳到发布页。
 */
fun checkNewVersion(): LatestVersionInfo {
    if (!isNetworkAvailable(templateApp)) return LatestVersionInfo()
    return runCatching { fromApi() }.getOrNull()?.takeIf { it.versionCode > 0 || it.versionName.isNotBlank() }
        ?: runCatching { fromAtom() }.getOrDefault(LatestVersionInfo())
}

private fun fromApi(): LatestVersionInfo? {
    val request = Request.Builder().url(API_URL).build()
    templateApp.okhttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        val json = org.json.JSONObject(response.body.string())
        val changelog = json.optString("body")
        val assets = json.getJSONArray("assets")
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val name = asset.getString("name")
            if (!name.endsWith(".apk")) continue
            val match = Regex("v(.+?)_(\\d+)-").find(name) ?: continue
            return LatestVersionInfo(
                versionCode = match.groupValues[2].toInt(),
                downloadUrl = asset.getString("browser_download_url"),
                changelog = changelog,
                versionName = match.groupValues[1],
            )
        }
    }
    return null
}

/** atom 里没有附件直链，但能拿到 tag 和更新正文。 */
private fun fromAtom(): LatestVersionInfo {
    val request = Request.Builder().url(ATOM_URL).build()
    templateApp.okhttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return LatestVersionInfo()
        val xml = response.body.string()
        val entry = Regex("<entry>[\\s\\S]*?</entry>").find(xml)?.value ?: return LatestVersionInfo()
        // 标题是「发布名」，tag 要从链接里取
        val tag = Regex("/releases/tag/([^\"]+)\"").find(entry)?.groupValues?.get(1)
            ?: return LatestVersionInfo()
        val contentEscaped = Regex("<content type=\"html\">([\\s\\S]*?)</content>")
            .find(entry)?.groupValues?.get(1).orEmpty()
        val changelog = if (contentEscaped.isBlank()) {
            ""
        } else {
            android.text.Html.fromHtml(contentEscaped, android.text.Html.FROM_HTML_MODE_LEGACY)
                .toString().trim()
        }
        return LatestVersionInfo(
            versionCode = 0,
            downloadUrl = "https://github.com/$REPO/releases/tag/$tag",
            changelog = changelog,
            versionName = tag.removePrefix("v").removePrefix("V"),
        )
    }
}

/** 比较 x.y.z 形式的版本名，a 比 b 新返回 true。 */
fun isNewerVersion(a: String, b: String): Boolean {
    val left = a.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val right = b.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(left.size, right.size)) {
        val l = left.getOrElse(i) { 0 }
        val r = right.getOrElse(i) { 0 }
        if (l != r) return l > r
    }
    return false
}
