package com.mingyan1.ntemodmanager.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mingyan1.ntemodmanager.shell.ModRepository
import com.mingyan1.ntemodmanager.shell.ShellExecutor
import com.mingyan1.ntemodmanager.templateApp
import rikka.shizuku.Shizuku

data class ServiceUiState(
    val rootGranted: Boolean = false,
    val shizukuInstalled: Boolean = false,
    val shizukuGranted: Boolean = false,
    val loading: Boolean = false,
    val modules: List<String> = emptyList(),
) {
    /** 有任意一种提权就可以读模组目录。 */
    val serviceRunning: Boolean get() = rootGranted || shizukuGranted
}

class ServiceViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ServiceUiState())
    val uiState: StateFlow<ServiceUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    init {
        runCatching { Shizuku.addRequestPermissionResultListener(permissionListener) }
    }

    override fun onCleared() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        super.onCleared()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true)
            val state = withContext(Dispatchers.IO) { readState() }
            _uiState.value = state.copy(loading = false)
        }
    }

    /** 向 Shizuku 申请授权；Shizuku 没运行时会自行弹提示。 */
    fun requestShizukuPermission() {
        runCatching {
            if (!Shizuku.pingBinder()) return@runCatching
            if (Shizuku.checkSelfPermission() == 0) {
                refresh()
            } else {
                Shizuku.requestPermission(REQUEST_CODE)
            }
        }.onFailure { refresh() }
    }

    /** root 授权由系统 su 弹窗完成，这里只是重新检测。 */
    fun checkRoot() = refresh()

    private fun readState(): ServiceUiState {
        val root = ShellExecutor.hasRoot()
        val alive = ShellExecutor.shizukuAlive()
        val granted = ShellExecutor.shizukuGranted()
        val modules = if (root || granted) ModRepository.listModules() else emptyList()
        return ServiceUiState(
            rootGranted = root,
            shizukuInstalled = installed(ShizukuManagerPackage) || alive,
            shizukuGranted = granted,
            modules = modules,
        )
    }

    private fun installed(pkg: String): Boolean = runCatching {
        templateApp.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    private companion object {
        const val REQUEST_CODE = 1001
        const val ShizukuManagerPackage = "moe.shizuku.manager"
    }
}