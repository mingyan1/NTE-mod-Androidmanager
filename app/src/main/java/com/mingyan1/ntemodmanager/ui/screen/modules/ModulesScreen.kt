package com.mingyan1.ntemodmanager.ui.screen.modules

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.navigation3.Navigator
import com.mingyan1.ntemodmanager.ui.navigation3.Route
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceViewModel

@Composable
fun ModulesPager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
) {
    val viewModel = viewModel<ServiceViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val onOpenAuth = { navigator.push(Route.Permissions) }

    when (LocalUiMode.current) {
        UiMode.Miuix -> ModulesPagerMiuix(uiState, onOpenAuth, viewModel::refresh, bottomInnerPadding)
        UiMode.Material -> ModulesPagerMaterial(uiState, onOpenAuth, viewModel::refresh, bottomInnerPadding)
    }
}