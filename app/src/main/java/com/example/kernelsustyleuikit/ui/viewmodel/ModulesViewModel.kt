package com.example.kernelsustyleuikit.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.example.kernelsustyleuikit.ui.screen.modules.ModuleInfo
import com.example.kernelsustyleuikit.ui.screen.modules.ModulesUiState

class ModulesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ModulesUiState(modules = demoModules()))
    val uiState: StateFlow<ModulesUiState> = _uiState.asStateFlow()

    fun setModuleEnabled(id: String, enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                modules = state.modules.map { module ->
                    if (module.id == id) module.copy(enabled = enabled) else module
                }
            )
        }
    }

    /**
     * 接入真实数据源时在这里重新加载，例如：
     *   viewModelScope.launch { val list = withContext(Dispatchers.IO) { repository.load() }; ... }
     */
    fun refresh() = Unit

    /** 演示数据，换成你自己的模组列表即可。 */
    private fun demoModules(): List<ModuleInfo> = listOf(
        ModuleInfo(
            id = "system_tweaks",
            name = "System Tweaks",
            description = "Tune kernel parameters for smoother scrolling.",
            version = "1.2.0",
            author = "example",
            enabled = true,
        ),
        ModuleInfo(
            id = "audio_boost",
            name = "Audio Boost",
            description = "Raise the output volume ceiling.",
            version = "0.9.3",
            author = "example",
            enabled = false,
        ),
        ModuleInfo(
            id = "ad_blocker",
            name = "Ad Blocker",
            description = "Filter ad domains through a local hosts file.",
            version = "2.0.1",
            author = "example",
            enabled = true,
        ),
    )
}
