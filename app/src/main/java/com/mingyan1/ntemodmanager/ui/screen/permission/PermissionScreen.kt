package com.mingyan1.ntemodmanager.ui.screen.permission

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.permission.PermissionManager
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.component.GlassBackButton
import com.mingyan1.ntemodmanager.ui.navigation3.LocalNavigator
import com.mingyan1.ntemodmanager.ui.theme.LocalEnableBlur
import com.mingyan1.ntemodmanager.ui.util.BlurredBar
import com.mingyan1.ntemodmanager.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Spacer
@Composable
fun PermissionScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val manager = remember(context) { PermissionManager(context) }
    val state by manager.state.collectAsStateWithLifecycle()

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { manager.refresh() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { manager.refresh() }

    LifecycleResumeEffect(manager) {
        manager.refresh()
        onPauseOrDispose { }
    }

    val onStorage = { settingsLauncher.launch(manager.storageSettingsIntent()) }
    val onNotification = {
        manager.notificationRuntimePermission()?.let(permissionLauncher::launch)
            ?: settingsLauncher.launch(manager.notificationSettingsIntent())
    }
    val onBack = dropUnlessResumed { navigator.pop() }

    when (LocalUiMode.current) {
        UiMode.Miuix -> PermissionScreenMiuix(state.storage, state.notification, onStorage, onNotification, onBack)
        UiMode.Material -> PermissionScreenMaterial(state.storage, state.notification, onStorage, onNotification, onBack)
    }
}

@Composable
private fun PermissionScreenMiuix(
    storage: Boolean,
    notification: Boolean,
    onStorage: () -> Unit,
    onNotification: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val barColor = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    MiuixScaffold(
        topBar = {
            BlurredBar(backdrop) {
                MiuixTopAppBar(
                    title = stringResource(R.string.permission_section),
                    color = barColor,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        GlassBackButton(
                            onClick = onBack,
                            backdrop = backdrop,
                            modifier = Modifier.padding(start = 6.dp),
                            tint = MiuixTheme.colorScheme.onBackground,
                        )
                    },
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        // 和「服务」页一样：backdrop 必须挂到内容上，否则顶栏玻璃返回键采样到空图层，
        // 40% 的浅色底压上去会变成一块深灰圆饼。
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    MiuixCard(modifier = Modifier.padding(top = 12.dp).fillMaxWidth()) {
                        PermissionRowMiuix(
                            title = stringResource(R.string.permission_storage),
                            granted = storage,
                            icon = Icons.Default.Folder,
                            onClick = onStorage,
                        )
                        PermissionRowMiuix(
                            title = stringResource(R.string.permission_notification),
                            granted = notification,
                            icon = Icons.Default.Notifications,
                            onClick = onNotification,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRowMiuix(
    title: String,
    granted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        summary = stringResource(if (granted) R.string.permission_granted else R.string.auth_not_granted),
        startAction = {
            MiuixIcon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        },
        endActions = {
            MiuixText(
                text = stringResource(if (granted) R.string.permission_granted else R.string.permission_grant_action),
                color = if (granted) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontWeight = FontWeight.Medium,
            )
        },
        onClick = onClick,
        holdDownState = false,
    )
}

@Composable
private fun PermissionScreenMaterial(
    storage: Boolean,
    notification: Boolean,
    onStorage: () -> Unit,
    onNotification: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    LaunchedEffect(Unit) {
        scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit
    }

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.permission_section)) },
                navigationIcon = {
                    GlassBackButton(
                        onClick = onBack,
                        backdrop = backdrop,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PermissionRowMaterial(
                        stringResource(R.string.permission_storage),
                        storage,
                        Icons.Default.Folder,
                        onStorage,
                    )
                    PermissionRowMaterial(
                        stringResource(R.string.permission_notification),
                        notification,
                        Icons.Default.Notifications,
                        onNotification,
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRowMaterial(
    title: String,
    granted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(if (granted) R.string.permission_granted else R.string.auth_not_granted),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onClick,
            modifier = Modifier
                .height(40.dp)
                .widthIn(min = 116.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(
                text = stringResource(
                    if (granted) R.string.permission_granted else R.string.permission_grant_action
                ),
                maxLines = 1,
            )
        }
    }
}