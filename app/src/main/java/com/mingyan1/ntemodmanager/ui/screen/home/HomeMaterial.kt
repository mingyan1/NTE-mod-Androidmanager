package com.mingyan1.ntemodmanager.ui.screen.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.permission.PermissionState
import com.mingyan1.ntemodmanager.ui.component.WarningLevel
import com.mingyan1.ntemodmanager.ui.component.dialog.rememberConfirmDialog
import com.mingyan1.ntemodmanager.ui.component.material.TonalCard
import com.mingyan1.ntemodmanager.ui.component.material.SegmentedColumn
import com.mingyan1.ntemodmanager.ui.component.material.SegmentedListItem

import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceViewModel
import androidx.compose.runtime.getValue
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceUiState
import androidx.compose.material3.OutlinedButton
@Composable
fun HomePagerMaterial(
    state: HomeUiState,
    permissionState: PermissionState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    Scaffold(
        topBar = { TopBar() },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val serviceViewModel = viewModel<ServiceViewModel>()
        val serviceState by serviceViewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { serviceViewModel.refresh() }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Keep the theme settings preview in sync whenever this home layout changes.
            if (state.checkUpdateEnabled) {
                UpdateCard(state, actions)
            }
            ServiceStatusCard(serviceState, onClick = actions.onPermissionsClick)
            PermissionCard(serviceState, actions.onPermissionsClick)
            InfoCard(systemInfo = state.systemInfo)
            Spacer(Modifier.height(bottomInnerPadding))
        }
    }
}

@Composable
private fun UpdateCard(state: HomeUiState, actions: HomeActions) {
    val newVersion = state.latestVersionInfo
    val title = stringResource(R.string.update_changelog)
    val updateText = stringResource(R.string.update)

    AnimatedVisibility(
        visible = state.hasUpdate,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { actions.onOpenUrl(newVersion.downloadUrl) })
        WarningCard(
            message = stringResource(R.string.new_version_available, newVersion.displayVersion),
            level = WarningLevel.Notice,
            onClick = {
                if (newVersion.changelog.isEmpty()) {
                    actions.onOpenUrl(newVersion.downloadUrl)
                } else {
                    updateDialog.showConfirm(
                        title = title,
                        content = newVersion.changelog,
                        markdown = true,
                        confirm = updateText,
                    )
                }
            },
        )
    }
}

@Composable
private fun TopBar() {
    // 大标题顶栏，scrollBehavior = null 时为固定展开状态：不随下拉放大 / 上滑收起
    LargeFlexibleTopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface
        ),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    )
}

@Composable
private fun PermissionCard(
    service: ServiceUiState,
    onClick: () -> Unit,
) {
    val containerColor =
        if (service.serviceRunning) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.errorContainer
    val contentColor = MaterialTheme.colorScheme.contentColorFor(containerColor)
    val title = currentModeText(service)

    // 与 Miuix 的授权大卡片同尺寸：22sp 主标题 + 右侧大图标
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        color = containerColor,
        contentColor = contentColor,
        shape = MaterialTheme.shapes.large,
    ) {
        // 与 Miuix 卡片逐项对齐：22sp 半粗标题 + 右下角 110dp 大图标同偏移
        Box {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(27.dp, 31.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    modifier = Modifier.size(110.dp),
                    imageVector =
                        if (service.serviceRunning) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = title,
                    tint = contentColor,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp, 14.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    text = title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun WarningCard(
    message: String,
    color: Color = MaterialTheme.colorScheme.error,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null
) {
    val containerColor = if (level == WarningLevel.Notice) MaterialTheme.colorScheme.tertiaryContainer else color
    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (level == WarningLevel.Notice) 16.dp else 24.dp,
                    vertical = if (level == WarningLevel.Notice) 12.dp else 24.dp,
                )
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.contentColorFor(containerColor),
            )
        }
    }
    if (onClick != null) {
        TonalCard(containerColor = containerColor, onClick = onClick, content = content)
    } else {
        TonalCard(containerColor = containerColor, content = content)
    }
}

@Composable
private fun LearnMoreCard(onOpenUrl: (String) -> Unit) {
    val url = stringResource(R.string.home_learn_more_url)
    SegmentedColumn(content = listOf {
        SegmentedListItem(
            onClick = { onOpenUrl(url) },
            headlineContent = {
                Text(stringResource(R.string.home_learn_more_title, stringResource(R.string.app_name)))
            },
            supportingContent = { Text(stringResource(R.string.home_learn_more_summary)) },
            leadingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        )
    })
}

@Composable
private fun InfoCard(systemInfo: SystemInfo) {
    // 纯展示，不做成可点击控件：点上去没有任何反馈；两行合并在同一张卡里，中间不留缝
    @Composable
    fun InfoCardItem(icon: ImageVector, label: String, content: String) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = content,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            InfoCardItem(
                Icons.Filled.Smartphone,
                stringResource(R.string.home_device_model),
                systemInfo.deviceModel,
            )
            InfoCardItem(
                Icons.Filled.Android,
                stringResource(R.string.home_android_version),
                systemInfo.androidVersion,
            )
        }
    }
}

@Composable
private fun ServiceStatusCard(service: ServiceUiState, onClick: () -> Unit) {
    val running = service.serviceRunning
    val background = if (running) Color(0xFFDFFAE4) else Color(0xFFF8E2E2)
    val foreground = if (running) Color(0xFF1B7F3B) else Color(0xFFF72727)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = background,
        contentColor = foreground,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = when {
                    running -> stringResource(R.string.service_started)
                    !service.checked -> stringResource(R.string.service_checking)
                    else -> stringResource(R.string.service_not_started)
                },
                color = foreground,
            )
            if (!running) {
                Text(
                    text = stringResource(R.string.service_not_started_summary),
                    color = foreground.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
