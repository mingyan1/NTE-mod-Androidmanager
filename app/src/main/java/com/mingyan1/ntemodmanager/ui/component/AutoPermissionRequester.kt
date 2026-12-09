package com.mingyan1.ntemodmanager.ui.component

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.mingyan1.ntemodmanager.permission.PermissionManager

/**
 * 启动时自动检查权限，缺什么就依次向系统申请。
 *
 * 顺序：
 *  1. 通知权限（Android 13+），直接弹系统授权框
 *  2. 所有文件访问权限，跳系统设置页让用户打开开关
 *
 * 每个流程只会自动触发一次（跨进程重启用 rememberSaveable 记录），
 * 用户拒绝后不会反复弹窗；之后可以在「授权状态」页手动再申请。
 */
@Composable
fun AutoPermissionRequester() {
    val context = LocalContext.current
    val manager = remember(context) { PermissionManager(context) }

    // 已自动申请过的标记，避免每次回到首页都弹
    var notificationRequested by rememberSaveable { mutableStateOf(false) }
    var storageRequested by rememberSaveable { mutableStateOf(false) }

    val needsNotification = manager.notificationRuntimePermission() != null &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { manager.refresh() }

    val storageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { manager.refresh() }

    // 第一步：通知
    LaunchedEffect(Unit) {
        if (needsNotification && !notificationRequested) {
            notificationRequested = true
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // 第二步：存储（通知处理完再申请，避免两个系统页叠在一起）
    LaunchedEffect(notificationRequested) {
        if (!notificationRequested) return@LaunchedEffect
        if (storageRequested) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !manager.state.value.storage) {
            storageRequested = true
            storageLauncher.launch(manager.storageSettingsIntent())
        }
    }
}
