package com.mingyan1.ntemodmanager.ui.util

data class LatestVersionInfo(
    val versionCode: Int = 0,
    val downloadUrl: String = "",
    val changelog: String = "",
    val versionName: String = "",
) {
    /** 有版本名就显示版本名，否则退回版本代码。 */
    val displayVersion: String
        get() = versionName.ifBlank { versionCode.toString() }
}
