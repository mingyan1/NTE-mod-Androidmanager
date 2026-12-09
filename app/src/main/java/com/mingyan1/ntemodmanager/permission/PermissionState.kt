package com.mingyan1.ntemodmanager.permission

/**
 * 本应用只需要两项运行时 / 特殊权限：
 * - storage：访问所有文件（MANAGE_EXTERNAL_STORAGE）
 * - notification：通知（POST_NOTIFICATIONS）
 */
data class PermissionState(
    val storage: Boolean = false,
    val notification: Boolean = false,
) {
    val requiredGranted: Boolean
        get() = storage && notification
}
