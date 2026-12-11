package com.mingyan1.ntemodmanager.ui.screen.about

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import com.mingyan1.ntemodmanager.BuildConfig
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.navigation3.LocalNavigator
import com.mingyan1.ntemodmanager.ui.util.AppToast

@Composable
fun AboutScreen() {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val state = AboutUiState(
        title = stringResource(R.string.about),
        appName = stringResource(R.string.app_name),
        versionName = BuildConfig.VERSION_NAME,
        links = listOf(
            LinkInfo(
                fullText = stringResource(R.string.about_source_link_text),
                url = SOURCE_URL,
            ),
            LinkInfo(
                fullText = stringResource(R.string.about_qq_group),
                url = QQ_GROUP_URL,
            ),
        ),
    )
    val actions = AboutScreenActions(
        onBack = dropUnlessResumed { navigator.pop() },
        onOpenLink = { url ->
            if (url.startsWith("mqq")) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }.onFailure {
                    AppToast.show(context.getString(R.string.qq_not_installed))
                }
            } else {
                uriHandler.openUri(url)
            }
        },
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> AboutScreenMiuix(state, actions)
        UiMode.Material -> AboutScreenMaterial(state, actions)
    }
}

private const val SOURCE_URL = "https://github.com/mingyan1/NTE-mod-Androidmanager"

/** QQ 群 853789595 的加群卡片。 */
private const val QQ_GROUP_URL =
    "mqqapi://card/show_pslcard?src_type=internal&version=1&uin=853789595&card_type=group&source=qrcode"
