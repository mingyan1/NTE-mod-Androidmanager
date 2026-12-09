package com.mingyan1.ntemodmanager.ui.screen.permission

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.permission.PermissionManager
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.navigation3.LocalNavigator
import com.mingyan1.ntemodmanager.ui.theme.LocalEnableBlur
import com.mingyan1.ntemodmanager.ui.util.BlurredBar
import com.mingyan1.ntemodmanager.ui.util.rememberBlurBackdrop
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceUiState
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceViewModel
import top.yukonga.miuix.kmp.basic.BasicComponent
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

@Composable
fun PermissionScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val manager = remember(context) { PermissionManager(context) }
    val permissionState by manager.state.collectAsStateWithLifecycle()

    val serviceViewModel = viewModel<ServiceViewModel>()
    val serviceState by serviceViewModel.uiState.collectAsStateWithLifecycle()

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { manager.refresh() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { manager.refresh() }

    LifecycleResumeEffect(manager) {
        manager.refresh()
        serviceViewModel.refresh()
        onPauseOrDispose { }
    }

    val actions = AuthActions(
        onRoot = serviceViewModel::checkRoot,
        onShizuku = serviceViewModel::requestShizukuPermission,
        onStorage = { settingsLauncher.launch(manager.storageSettingsIntent()) },
        onNotification = {
            manager.notificationRuntimePermission()?.let(permissionLauncher::launch)
                ?: settingsLauncher.launch(manager.notificationSettingsIntent())
        },
    )
    val onBack = dropUnlessResumed { navigator.pop() }

    when (LocalUiMode.current) {
        UiMode.Miuix -> AuthScreenMiuix(permissionState.storage, permissionState.notification, serviceState, actions, onBack)
        UiMode.Material -> AuthScreenMaterial(permissionState.storage, permissionState.notification, serviceState, actions, onBack)
    }
}

private data class AuthActions(
    val onRoot: () -> Unit,
    val onShizuku: () -> Unit,
    val onStorage: () -> Unit,
    val onNotification: () -> Unit,
)

@Composable
private fun AuthScreenMiuix(
    storage: Boolean,
    notification: Boolean,
    service: ServiceUiState,
    actions: AuthActions,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val blurBackdrop = rememberBlurBackdrop(enableBlur)
    val barColor = if (blurBackdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    MiuixScaffold(
        topBar = {
            BlurredBar(blurBackdrop) {
                MiuixTopAppBar(
                    title = stringResource(R.string.permission_section),
                    color = barColor,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        MiuixIconButton(onClick = onBack) {
                            MiuixIcon(
                                imageVector = MiuixIcons.Back,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onBackground,
                            )
                        }
                    },
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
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
                    val ready = service.serviceRunning
                    BasicComponent(
                        title = stringResource(
                            if (ready) R.string.permission_status_ready_title else R.string.permission_status_missing_title
                        ),
                        summary = stringResource(
                            if (ready) R.string.service_started else R.string.service_not_started
                        ),
                        startAction = {
                            MiuixIcon(
                                imageVector = if (ready) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (ready) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error,
                            )
                        },
                    )
                }
            }
            item {
                MiuixCard(modifier = Modifier.padding(top = 12.dp).fillMaxWidth()) {
                    ArrowPreference(
                        title = stringResource(R.string.auth_root),
                        summary = rootSummary(service),
                        startAction = {
                            MiuixIcon(Icons.Default.Security, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        },
                        endActions = {
                            MiuixText(
                                text = grantText(service.rootGranted),
                                color = if (service.rootGranted) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        onClick = actions.onRoot,
                        holdDownState = false,
                    )
                    ArrowPreference(
                        title = stringResource(R.string.auth_shizuku),
                        summary = shizukuSummary(service),
                        startAction = {
                            MiuixIcon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        },
                        endActions = {
                            MiuixText(
                                text = grantText(service.shizukuGranted),
                                color = if (service.shizukuGranted) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                        onClick = actions.onShizuku,
                        holdDownState = false,
                    )
                }
            }
            item {
                MiuixCard(modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth()) {
                    AuthRowMiuix(
                        title = stringResource(R.string.permission_storage),
                        granted = storage,
                        icon = Icons.Default.Folder,
                        onClick = actions.onStorage,
                    )
                    AuthRowMiuix(
                        title = stringResource(R.string.permission_notification),
                        granted = notification,
                        icon = Icons.Default.Notifications,
                        onClick = actions.onNotification,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthRowMiuix(
    title: String,
    granted: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val grantText = stringResource(if (granted) R.string.permission_granted else R.string.permission_grant_action)
    ArrowPreference(
        title = title,
        summary = stringResource(if (granted) R.string.permission_granted else R.string.auth_not_granted),
        startAction = {
            MiuixIcon(icon, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
        },
        endActions = {
            MiuixText(
                text = grantText,
                color = if (granted) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontWeight = FontWeight.Medium,
            )
        },
        onClick = onClick,
        holdDownState = false,
    )
}

@Composable
private fun AuthScreenMaterial(
    storage: Boolean,
    notification: Boolean,
    service: ServiceUiState,
    actions: AuthActions,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(Unit) {
        scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit
    }

    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.permission_section)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (service.serviceRunning) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.errorContainer
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(
                                if (service.serviceRunning) R.string.permission_status_ready_title
                                else R.string.permission_status_missing_title
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                if (service.serviceRunning) R.string.service_started else R.string.service_not_started
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        AuthRowMaterial(
                            title = stringResource(R.string.auth_root),
                            summary = rootSummary(service),
                            granted = service.rootGranted,
                            icon = Icons.Default.Security,
                            onClick = actions.onRoot,
                        )
                        AuthRowMaterial(
                            title = stringResource(R.string.auth_shizuku),
                            summary = shizukuSummary(service),
                            granted = service.shizukuGranted,
                            icon = Icons.Default.Tune,
                            onClick = actions.onShizuku,
                        )
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRowMaterial(
                            stringResource(R.string.permission_storage),
                            storage,
                            true,
                            Icons.Default.Folder,
                            actions.onStorage,
                        )
                        PermissionRowMaterial(
                            stringResource(R.string.permission_notification),
                            notification,
                            true,
                            Icons.Default.Notifications,
                            actions.onNotification,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthRowMaterial(
    title: String,
    summary: String,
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
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (granted) {
            AssistChip(
                onClick = { },
                label = { Text(stringResource(R.string.permission_granted)) },
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
            )
        } else {
            OutlinedButton(onClick = onClick) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Text(stringResource(R.string.permission_grant_action))
            }
        }
    }
}

@Composable
private fun rootSummary(service: ServiceUiState): String = stringResource(
    if (service.rootGranted) R.string.permission_granted else R.string.auth_not_granted
)

@Composable
private fun shizukuSummary(service: ServiceUiState): String = when {
    service.shizukuGranted -> stringResource(R.string.permission_granted)
    !service.shizukuInstalled -> stringResource(R.string.auth_shizuku_missing)
    else -> stringResource(R.string.auth_not_granted)
}

@Composable
private fun grantText(granted: Boolean): String =
    stringResource(if (granted) R.string.permission_granted else R.string.permission_grant_action)

@Composable
private fun PermissionRowMaterial(
    title: String,
    granted: Boolean,
    required: Boolean,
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
        if (granted) {
            AssistChip(
                onClick = { },
                label = { Text(stringResource(R.string.permission_granted)) },
                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
            )
        } else {
            OutlinedButton(onClick = onClick) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                Text(stringResource(R.string.permission_grant_action))
            }
        }
    }
}