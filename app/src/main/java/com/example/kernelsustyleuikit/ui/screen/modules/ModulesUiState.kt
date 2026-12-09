package com.example.kernelsustyleuikit.ui.screen.modules

import androidx.compose.runtime.Immutable

/**
 * 一个模组条目。真实项目里这些字段应该来自你的数据源
 * （本地目录扫描、root shell、远程接口等），这里只是模板占位。
 */
@Immutable
data class ModuleInfo(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val author: String,
    val enabled: Boolean,
)

@Immutable
data class ModulesUiState(
    val modules: List<ModuleInfo> = emptyList(),
    val isLoading: Boolean = false,
)

@Immutable
data class ModulesScreenActions(
    val onToggleModule: (String, Boolean) -> Unit,
    val onRefresh: () -> Unit,
)
