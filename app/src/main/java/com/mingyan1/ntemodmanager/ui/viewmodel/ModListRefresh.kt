package com.mingyan1.ntemodmanager.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 「模组列表该重新读一遍了」的进程级信号。
 *
 * 不能放在 ServiceViewModel 里：主界面（处理外部导入）和模组页各自处在
 * 不同的 ViewModelStoreOwner 下，拿到的是两个不同的实例，
 * 主界面自增的计数模组页根本看不到——表现就是外部导入成功后列表不刷新。
 * 这里用单例，谁导入成功都自增，模组页订阅同一个计数。
 */
object ModListRefresh {

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    fun notifyChanged() {
        _version.value += 1
    }
}
