package com.mingyan1.ntemodmanager.ui.screen.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.core.content.pm.PackageInfoCompat
import com.mingyan1.ntemodmanager.ui.theme.isInDarkTheme

/** 服务状态卡片的配色，两套界面风格共用一套，避免风格之间颜色不一致。 */
@Composable
fun serviceStatusColors(running: Boolean): Pair<Color, Color> {
    val dark = isInDarkTheme()
    return when {
        running && dark -> Color(0xFF16351F) to Color(0xFF6FDD8B)
        running -> Color(0xFFDFFAE4) to Color(0xFF1B7F3B)
        dark -> Color(0xFF3A1D1D) to Color(0xFFFF8A8A)
        else -> Color(0xFFF8E2E2) to Color(0xFFF72727)
    }
}

/** 授权大卡片的配色，同样两套风格共用，保证颜色完全一致。 */
@Composable
fun authCardColors(granted: Boolean): Pair<Color, Color> = serviceStatusColors(granted)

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
