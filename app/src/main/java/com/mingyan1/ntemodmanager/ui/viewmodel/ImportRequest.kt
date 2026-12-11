package com.mingyan1.ntemodmanager.ui.viewmodel

import android.net.Uri
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * 外部（打开方式 / 分享）送进来的 zip。
 *
 * 用 Channel 而不是「一个可空的 State » 值：
 * 一是先发再收也会缓冲住，不会丢；
 * 二是应用已经开着时再分享进来，同样能收到并处理。
 */
object ImportRequest {

    private val channel = Channel<Uri>(Channel.BUFFERED)
    val flow: Flow<Uri> = channel.receiveAsFlow()

    fun send(uri: Uri) {
        channel.trySend(uri)
    }
}
