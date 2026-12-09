package com.mingyan1.ntemodmanager.ui.screen.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.content.pm.PackageInfoCompat

@Immutable
data class AppVersion(
    val versionName: String,
    val versionCode: Long
)

@Immutable
data class SystemInfo(
    val appVersion: String,
    val deviceModel: String,
    val androidVersion: String,
)

fun getAppVersion(context: Context): AppVersion {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return AppVersion(
        versionName = packageInfo.versionName!!,
        versionCode = versionCode
    )
}

/** 首页卡片标题：当前生效的提权方式。 */
@androidx.compose.runtime.Composable
fun currentModeText(service: com.mingyan1.ntemodmanager.ui.viewmodel.ServiceUiState): String =
    when {
        service.rootGranted -> androidx.compose.ui.res.stringResource(
            com.mingyan1.ntemodmanager.R.string.current_mode_root
        )
        service.shizukuGranted -> androidx.compose.ui.res.stringResource(
            com.mingyan1.ntemodmanager.R.string.current_mode_shizuku
        )
        else -> androidx.compose.ui.res.stringResource(
            com.mingyan1.ntemodmanager.R.string.service_not_started
        )
    }
