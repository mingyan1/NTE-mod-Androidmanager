package com.mingyan1.ntemodmanager.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mingyan1.ntemodmanager.shell.ModRepository
import com.mingyan1.ntemodmanager.shell.ShellExecutor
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
    /** 首次检测是否已经跑过，未跑过时界面不显示「未授权」。 */
    val checked: Boolean = false,
) {
    /** 有任意一种提权就可以读写模组目录。 */
    val serviceRunning: Boolean get() = rootGranted || shizukuGranted
}

class ServiceViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ServiceUiState())
    val uiState: StateFlow<ServiceUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    private fun publish(state: ServiceUiState) {
        // readState() 读的是真实结果，走到这里说明首轮检测已完成
        _uiState.value = state.copy(checked = true)
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    init {
        runCatching { Shizuku.addRequestPermissionResultListener(permissionListener) }
        // 进入应用就先算一次，避免首页短暂显示「服务未启动」
        ShellExecutor.warmUp()
        refresh()
    }

    override fun onCleared() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        super.onCleared()
    }

    /**
     * [showLoading] 只有手动下拉刷新才置 true，这样从别的页面切回来不会闪刷新动画。
     * [onDone] 在刷新动画收起之后再回调，界面据此出「刷新成功」提示。
     */
    fun refresh(
        showLoading: Boolean = false,
        onDone: (() -> Unit)? = null,
    ) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (showLoading) {
                _uiState.value = _uiState.value.copy(loading = true)
            }
            val state = withContext(Dispatchers.IO) { readState() }
            publish(state.copy(loading = false, checked = true))
            if (onDone != null) {
                // 等下拉刷新的收录动画走完再提示
                delay(450)
                onDone()
            }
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

    /**
     * 等提权就绪：启动瞬间 Shizuku 的 binder 可能还没连上，
     * 直接读状态会误判成「没授权」，所以这里轮询几秒。
     */
    suspend fun awaitAuthorization(timeoutMs: Long = 2000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val ok = withContext(Dispatchers.IO) {
                ShellExecutor.hasRoot() || ShellExecutor.shizukuGranted()
            }
            if (ok) {
                refresh()
                return true
            }
            // Shizuku 已运行但本应用还没被授权时，顺手发起申请
            runCatching {
                if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != 0) {
                    Shizuku.requestPermission(REQUEST_CODE)
                }
            }
            delay(150)
        }
        refresh()
        return false
    }

    fun disableMod(name: String) = mutate { ModRepository.disable(name) }

    fun enableMod(name: String) = mutate { ModRepository.enable(name) }

    fun deleteMod(name: String, enabled: Boolean) = mutate { ModRepository.delete(name, enabled) }

    fun importMod(uri: Uri, onDone: (ModRepository.ImportResult) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true)
            val result = withContext(Dispatchers.IO) { ModRepository.importZip(uri) }
            publish(withContext(Dispatchers.IO) { readState() })
            // 这里只同步状态，不通知模组页刷新：
            // 刷新要等备注弹窗关掉（保存或取消）之后再做，
            // 由 handleImportResult 在弹窗关闭回调里触发。
            onDone(result)
        }
    }

    /**
     * 处理同名冲突：[replace] 为 true 时用新导入的文件覆盖，否则直接启用未启用的那份。
     *
     * 替换必须「先导入、成功了再删旧 zip」：反过来的话导入一失败就白丢一份模组。
     */
    private fun mutate(block: () -> Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true)
            withContext(Dispatchers.IO) { block() }
            publish(withContext(Dispatchers.IO) { readState() })
        }
    }

    fun setNote(name: String, note: String) {
        notes.edit().putString(name, note).apply()
        viewModelScope.launch {
            publish(withContext(Dispatchers.IO) { readState() })
        }
    }

    fun noteOf(name: String): String = notes.getString(name, "").orEmpty()

    private val notes by lazy {
        templateApp.getSharedPreferences("mod_notes", Context.MODE_PRIVATE)
    }

    /** 有备注的排在前面，其余按名字排。 */
    private fun entries(list: List<Pair<String, Long>>): List<ModEntry> =
        list.map { (name, size) -> ModEntry(name = name, size = size, note = noteOf(name)) }
            .sortedWith(
                compareByDescending<ModEntry> { it.note.isNotBlank() }
                    .thenBy { it.name.lowercase() }
            )

    private fun readState(): ServiceUiState {
        val root = ShellExecutor.hasRoot()
        val alive = ShellExecutor.shizukuAlive()
        val granted = ShellExecutor.shizukuGranted()
        val authorized = root || granted
        return ServiceUiState(
            rootGranted = root,
            shizukuInstalled = installed(ShizukuManagerPackage) || alive,
            shizukuGranted = granted,
            enabledMods = if (authorized) entries(ModRepository.listEnabled()) else emptyList(),
            disabledMods = if (authorized) entries(ModRepository.listDisabled()) else emptyList(),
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
