package com.mingyan1.ntemodmanager.ui.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 要求主界面切到某一页。
 *
 * 底部 Pager 只在首次创建时读一次 initialPage，之后再改状态推不动它，
 * 所以用这个单向请求让已创建的 Pager 自己滚过去。
 */
object PageRequest {

    private val _page = MutableStateFlow<Int?>(null)
    val page: StateFlow<Int?> = _page.asStateFlow()

    fun to(index: Int) {
        _page.value = index
    }

    fun consume() {
        _page.value = null
    }
}
