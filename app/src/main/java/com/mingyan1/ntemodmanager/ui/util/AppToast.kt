package com.mingyan1.ntemodmanager.ui.util

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mingyan1.ntemodmanager.ui.theme.isInDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/** 一条提示消息，[id] 用来区分内容完全相同的连续提示。 */
data class AppMessage(val id: Long, val text: String)

/**
 * 应用内提示条。
 *
 * 不用系统 Toast：Android 12 起系统会在 Toast 前面加上本应用的图标，
 * 而且不同机型样式不一致。这里自己画一个干净的胶囊，只有文字。
 */
object AppToast {

    private val counter = AtomicLong(0)

    private val _message = MutableStateFlow<AppMessage?>(null)
    val message: StateFlow<AppMessage?> = _message.asStateFlow()

    fun show(text: String) {
        if (text.isBlank()) return
        _message.value = AppMessage(counter.incrementAndGet(), text)
    }

    fun dismiss(id: Long) {
        if (_message.value?.id == id) _message.value = null
    }
}

/** 挂在 Activity 顶层，任何页面都能弹。 */
@Composable
fun AppToastHost() {
    val message by AppToast.message.collectAsStateWithLifecycle()
    var lastText by remember { mutableStateOf("") }
    if (message != null) lastText = message!!.text

    // 跟着主题走：浅色模式是白底深字，深色模式才是黑底浅字。
    // 用不透明底色：半透明会让下面的模组名透出来，看着像重影。
    val dark = isInDarkTheme()
    val pill = RoundedCornerShape(24.dp)
    val containerColor = if (dark) Color(0xFF1F1F23) else Color(0xFFFFFFFF)
    val contentColor = if (dark) Color(0xFFF2F2F5) else Color(0xFF1F1F23)
    val borderColor = if (dark) Color(0x1FFFFFFF) else Color(0x1A000000)

    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        delay(2200)
        AppToast.dismiss(current.id)
    }

    Box(
        modifier = Modifier.padding(
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp,
        ),
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    // 不用 dropShadow：它在这台机器上画出来是一块硬边的放大轮廓，
                    // 胶囊外面会多出一层长方形灰底。用平台 elevation 阴影，
                    // 形状跟着胶囊走，边缘是柔的。
                    .shadow(
                        elevation = 6.dp,
                        shape = pill,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.10f),
                        spotColor = Color.Black.copy(alpha = 0.10f),
                    )
                    .background(containerColor, pill)
                    .border(1.dp, borderColor, pill)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = lastText,
                    color = contentColor,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
