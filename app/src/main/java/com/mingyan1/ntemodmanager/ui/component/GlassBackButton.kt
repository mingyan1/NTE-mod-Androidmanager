// 顶栏返回键：液态玻璃圆形按钮，和主页底栏同一套视觉效果。

package com.mingyan1.ntemodmanager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.component.liquid.lens
import com.mingyan1.ntemodmanager.ui.component.liquid.vibrancy
import com.mingyan1.ntemodmanager.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.highlight.BloomStroke
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.highlight.LightPosition
import top.yukonga.miuix.kmp.blur.highlight.LightSource
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val backButtonSpecular: Highlight = Highlight(
    width = 1.dp,
    alpha = 1f,
    style = BloomStroke(
        color = Color.White.copy(alpha = 0.12f),
        innerBlurRadius = 2.0.dp,
        primaryLight = LightSource(
            position = LightPosition(0.5f, -0.3f, -0.05f),
            color = Color.White,
            intensity = 1f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.5f, 0.8f, -0.5f),
            color = Color.White,
            intensity = 0.4f,
        ),
        dualPeak = true,
    ),
)

/**
 * 玻璃返回键。[backdrop] 为空（关掉了模糊或设备不支持）时退化成半透明底色，
 * 不会出现「玻璃里什么都没有」的脏画面。
 *
 * Material 风格下不能再用 Miuix 的配色和 backdrop：Material 主题里没有提供
 * MiuixTheme，取到的是 Miuix 默认的浅色方案，圆形底色会变成一块深灰，
 * 在浅色顶栏上很突兀。这里按当前风格分别取色。
 */
@Composable
fun GlassBackButton(
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color? = null,
    contentDescription: String? = null,
) {
    val isInDark = isInDarkTheme()
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val isMaterial = LocalUiMode.current == UiMode.Material
    val shape = CircleShape
    val containerColor = if (isMaterial) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f)
    } else {
        MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
    }
    val iconTint = tint ?: if (isMaterial) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    // Material 不用玻璃背景板：它的 backdrop 是按 Miuix 的 surface 画的，
    // 深色 Material 下会透出一层白，反而更花。
    val glassBackdrop = if (isMaterial) null else backdrop

    Box(
        modifier = modifier
            .size(size)
            // 和提示条一样：dropShadow 在这台机器上会画成硬边放大的轮廓，
            // 圆形外面多一圈灰方框，改用平台 elevation 阴影。
            .shadow(
                elevation = if (isInDark) 6.dp else 4.dp,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = if (isInDark) 0.20f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (isInDark) 0.20f else 0.10f),
            )
            .then(
                if (glassBackdrop != null) {
                    Modifier.drawBackdrop(
                        backdrop = glassBackdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(4.dp.toPx(), 4.dp.toPx())
                            lens(
                                refractionHeight = 14.dp.toPx(),
                                refractionAmount = 14.dp.toPx(),
                            )
                        },
                        highlight = { backButtonSpecular.copy(alpha = 0.75f) },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                } else {
                    Modifier.background(containerColor, shape)
                }
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { if (!isLtr) scaleX = -1f },
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = contentDescription,
            tint = iconTint,
        )
    }
}
