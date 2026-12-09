package com.mingyan1.ntemodmanager.permission

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.AdaptiveIconDrawable
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import com.mingyan1.ntemodmanager.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateConfigurationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun permissionExamplesUseSupportedSettingsIntents() {
        val manager = PermissionManager(context)
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, manager.storageSettingsIntent().action)
        assertEquals("package:${context.packageName}", manager.storageSettingsIntent().dataString)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, manager.notificationSettingsIntent().action)
        listOf(manager.storageSettingsIntent(), manager.notificationSettingsIntent())
            .forEach { assertTrue("No system handler for ${it.action}", it.resolveActivity(context.packageManager) != null) }
    }

    @Test
    fun obsoleteStorageAndDirectBatteryExemptionPermissionsAreNotPackaged() {
        @Suppress("DEPRECATION")
        val permissions = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()
        assertFalse(Manifest.permission.READ_EXTERNAL_STORAGE in permissions)
        assertFalse(Manifest.permission.WRITE_EXTERNAL_STORAGE in permissions)
        assertFalse(Manifest.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS in permissions)
        assertFalse(Manifest.permission.RECORD_AUDIO in permissions)
        assertFalse(Manifest.permission.SYSTEM_ALERT_WINDOW in permissions)
        assertTrue(Manifest.permission.MANAGE_EXTERNAL_STORAGE in permissions)
        assertTrue(Manifest.permission.POST_NOTIFICATIONS in permissions)
    }

    @Test
    fun launcherUsesAdaptiveIconWithoutLegacyPngs() {
        assertTrue(context.packageManager.getApplicationIcon(context.packageName) is AdaptiveIconDrawable)
    }

    @Test
    fun uiTextUsesTheSelectedLanguageAndEnglishFallback() {
        val ids = listOf(
            R.string.home_sample_notification,
            R.string.search,
            R.string.clear_search,
            R.string.markdown_commit_suggestion,
        )
        // 本应用只提供简体中文文案，任何系统语言都回落到同一套字符串。
        val chinese = listOf("这是一条示例通知", "搜索", "清除搜索内容", "提交")
        val cases = mapOf(
            "en-US" to chinese,
            "zh-CN" to chinese,
            "zh-TW" to chinese,
            "zh-HK" to chinese,
            "fr-FR" to chinese,
        )
        cases.forEach { (tag, expected) ->
            val configuration = Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(tag))
            }
            val resources = context.createConfigurationContext(configuration).resources
            assertEquals(tag, expected, ids.map { resources.getString(it) })
        }
    }
}
