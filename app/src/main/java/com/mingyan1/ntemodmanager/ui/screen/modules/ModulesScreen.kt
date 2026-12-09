package com.mingyan1.ntemodmanager.ui.screen.modules

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.viewmodel.ModulesViewModel

@Composable
fun ModulesPager(
    bottomInnerPadding: Dp,
) {
    val viewModel = viewModel<ModulesViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val actions = ModulesScreenActions(
        onToggleModule = viewModel::setModuleEnabled,
        onRefresh = viewModel::refresh,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> ModulesPagerMiuix(uiState, actions, bottomInnerPadding)
        UiMode.Material -> ModulesPagerMaterial(uiState, actions, bottomInnerPadding)
    }
}
