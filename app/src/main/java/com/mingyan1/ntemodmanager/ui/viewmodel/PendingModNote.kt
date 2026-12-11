package com.mingyan1.ntemodmanager.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 刚导入、还没起名字的模组。
 *
 * 放在进程级单例里，而不是只塞进 [ServiceUiState]：
 * 导入前发起、导入后才结束的那些刷新会用新读到的状态整体覆盖，
 * 如果只把「复制当时的旧值」写回去，晚到的刷新仍会把它冲掉——表现就是
 * 备注弹窗闪一下就消失。这里单独存一份，谁刷新都不会覆盖它。
 *
 * 另外附带一个「弹窗关闭后要做什么」的回调，
 * 用来保证顺序是：弹窗 → 关闭 → 出提示并跳页。
 */
object PendingModNote {

    private val _name = MutableStateFlow<String?>(null)
    val name: StateFlow<String?> = _name.asStateFlow()

    private var onClosed: (() -> Unit)? = null

    fun set(name: String?, action: (() -> Unit)? = null) {
        _name.value = name
        onClosed = action
    }

    /** 只关指定名字的弹窗，避免旧弹窗关掉时误清掉刚进来的新模组。 */
    fun close(value: String) {
        if (_name.value != value) return
        _name.value = null
        val action = onClosed
        onClosed = null
        action?.invoke()
    }

    /** 用户取消了这次备注，同样算关闭。 */
    fun cancel() {
        _name.value = null
        val action = onClosed
        onClosed = null
        action?.invoke()
    }
}
