package com.mingyan1.ntemodmanager.ui.viewmodel

import android.net.Uri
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
import android.content.Context
import com.mingyan1.ntemodmanager.templateApp
import rikka.shizuku.Shizuku

/** 一条模组记录：目录里的名字、三个文件的合计大小、用户备注。 */
data class ModEntry(
    val name: String,
    val size: Long = 0L,
    val note: String = "",
) {
    val title: String get() = note.ifBlank { name }
}

data class ServiceUiState(
    val rootGranted: Boolean = false,
    val shizukuInstalled: Boolean = false,
    val shizukuGranted: Boolean = false,
    val loading: Boolean = false,
    val enabledMods: List<ModEntry> = emptyList(),
    val disabledMods: List<ModEntry> = emptyList(),
    val busy: Boolean = false,
) {
    /** 有任意一种提权就可以读写模组目录。 */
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

    fun disableMod(name: String) = mutate { ModRepository.disable(name) }

    fun enableMod(name: String) = mutate { ModRepository.enable(name) }

    fun deleteMod(name: String, enabled: Boolean) = mutate { ModRepository.delete(name, enabled) }

    fun importMod(uri: Uri, onDone: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true)
            val imported = withContext(Dispatchers.IO) { ModRepository.importZip(uri) }
            _uiState.value = readState()
            onDone(imported)
        }
    }

    private fun mutate(block: () -> Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true)
            withContext(Dispatchers.IO) { block() }
            _uiState.value = readState()
        }
    }

    fun setNote(name: String, note: String) {
        notes.edit().putString(name, note).apply()
        _uiState.value = readState()
    }

    fun noteOf(name: String): String = notes.getString(name, "").orEmpty()

    private val notes by lazy {
        templateApp.getSharedPreferences("mod_notes", Context.MODE_PRIVATE)
    }

    private fun entries(dir: String): List<ModEntry> {
        val names = ModRepository.parse(ShellExecutor.exec("ls -1 \"$dir\" 2>/dev/null").output)
        val sizes = ModRepository.sizes(dir)
        return names.map { name ->
            ModEntry(name = name, size = sizes[name] ?: 0L, note = noteOf(name))
        }
    }

    private fun readState(): ServiceUiState {
        val root = ShellExecutor.hasRoot()
        val alive = ShellExecutor.shizukuAlive()
        val granted = ShellExecutor.shizukuGranted()
        val authorized = root || granted
        return ServiceUiState(
            rootGranted = root,
            shizukuInstalled = installed(ShizukuManagerPackage) || alive,
            shizukuGranted = granted,
            enabledMods = if (authorized) entries(ModRepository.MODS_DIR) else emptyList(),
            disabledMods = if (authorized) entries(ModRepository.DISABLED_DIR) else emptyList(),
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
