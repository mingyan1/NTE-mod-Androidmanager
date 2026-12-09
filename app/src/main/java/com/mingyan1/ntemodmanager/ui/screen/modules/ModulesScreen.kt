package com.mingyan1.ntemodmanager.ui.screen.modules

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.ui.LocalUiMode
import com.mingyan1.ntemodmanager.ui.UiMode
import com.mingyan1.ntemodmanager.ui.navigation3.Navigator
import com.mingyan1.ntemodmanager.ui.theme.LocalEnableBlur
import com.mingyan1.ntemodmanager.ui.theme.isInDarkTheme
import com.mingyan1.ntemodmanager.ui.util.BlurredBar
import com.mingyan1.ntemodmanager.ui.util.rememberBlurBackdrop
import com.mingyan1.ntemodmanager.ui.viewmodel.ModEntry
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceUiState
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceViewModel
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ModRowHeight = 88.dp

/** 弹窗要显示哪一层。 */
private data class ModDialogState(
    val name: String,
    val enabled: Boolean,
    val noteOnly: Boolean,
)

@Composable
fun ModulesPager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
) {
    val viewModel = viewModel<ServiceViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 0 = 已启用，1 = 未启用
    var category by rememberSaveable { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf<ModDialogState?>(null) }

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val importLauncher = rememberLauncherForActivityResultCompat { uri ->
        if (uri != null) {
            Toast.makeText(context, R.string.mod_import_running, Toast.LENGTH_SHORT).show()
            viewModel.importMod(uri) { imported ->
                val message = if (imported.isNotEmpty()) {
                    context.getString(R.string.mod_import_done, imported.size)
                } else {
                    context.getString(R.string.mod_import_empty)
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                if (imported.isNotEmpty()) {
                    category = 0
                    dialog = ModDialogState(imported.first(), enabled = true, noteOnly = true)
                }
            }
        }
    }
    val onImport = { importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }

    val list = if (category == 0) state.enabledMods else state.disabledMods
    val onRefresh = {
        viewModel.refresh()
        Toast.makeText(context, R.string.modules_refresh_done, Toast.LENGTH_SHORT).show()
    }

    when (LocalUiMode.current) {
        UiMode.Miuix -> ModulesScaffoldMiuix(onRefresh = onRefresh) {
            ModulesBody(
                state = state,
                category = category,
                list = list,
                onSelectCategory = { category = it },
                onRefresh = onRefresh,
                onImport = onImport,
                onItemClick = { mod -> dialog = ModDialogState(mod.name, category == 0, noteOnly = false) },
                bottomInnerPadding = bottomInnerPadding,
            )
        }

        UiMode.Material -> ModulesScaffoldMaterial(onRefresh = onRefresh) {
            ModulesBody(
                state = state,
                category = category,
                list = list,
                onSelectCategory = { category = it },
                onRefresh = onRefresh,
                onImport = onImport,
                onItemClick = { mod -> dialog = ModDialogState(mod.name, category == 0, noteOnly = false) },
                bottomInnerPadding = bottomInnerPadding,
            )
        }
    }

    dialog?.let { current ->
        ModDialogBox(
            state = current,
            initialNote = viewModel.noteOf(current.name),
            onDismiss = { dialog = null },
            onSaveNote = { note ->
                dialog = null
                viewModel.setNote(current.name, note)
            },
            onToggle = {
                dialog = null
                if (current.enabled) viewModel.disableMod(current.name) else viewModel.enableMod(current.name)
            },
            onDelete = {
                dialog = null
                viewModel.deleteMod(current.name, current.enabled)
            },
        )
    }
}

@Composable
private fun rememberLauncherForActivityResultCompat(
    onResult: (android.net.Uri?) -> Unit,
): androidx.activity.compose.ManagedActivityResultLauncher<Array<String>, android.net.Uri?> {
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> onResult(uri) }
    return launcher
}

@Composable
private fun ModulesScaffoldMiuix(onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val barColor = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    MiuixScaffold(
        topBar = {
            Box {
                BlurredBar(backdrop) {
                    MiuixTopAppBar(
                        title = stringResource(R.string.modules),
                        color = barColor,
                        scrollBehavior = scrollBehavior,
                    )
                }
                RefreshButton(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp),
                    dark = isInDarkTheme(),
                    onClick = onRefresh,
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) { content() }
    }
}

@Composable
private fun ModulesScaffoldMaterial(onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.modules)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior,
                actions = {
                    RefreshButton(
                        modifier = Modifier.padding(end = 12.dp),
                        dark = isInDarkTheme(),
                        onClick = onRefresh,
                    )
                },
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) { content() }
    }
}

@Composable
private fun ModulesBody(
    state: ServiceUiState,
    category: Int,
    list: List<ModEntry>,
    onSelectCategory: (Int) -> Unit,
    onRefresh: () -> Unit,
    onImport: () -> Unit,
    onItemClick: (ModEntry) -> Unit,
    bottomInnerPadding: Dp,
) {
    val dark = isInDarkTheme()
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryChip(
                text = "${stringResource(R.string.mods_enabled)} ${state.enabledMods.size}",
                selected = category == 0,
                dark = dark,
                onClick = { onSelectCategory(0) },
            )
            Spacer(Modifier.size(8.dp))
            CategoryChip(
                text = "${stringResource(R.string.mods_disabled)} ${state.disabledMods.size}",
                selected = category == 1,
                dark = dark,
                onClick = { onSelectCategory(1) },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onImport)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FileDownload,
                contentDescription = null,
                tint = if (dark) Color(0xFF9FB4FF) else Color(0xFF3B6FF5),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.mod_import),
                color = if (dark) Color(0xFF9FB4FF) else Color(0xFF3B6FF5),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        if (list.isEmpty()) {
            EmptyHint(
                text = stringResource(
                    when {
                        !state.serviceRunning -> R.string.modules_empty_unauthorized
                        category == 0 -> R.string.modules_empty
                        else -> R.string.mods_disabled_empty
                    }
                ),
                dark = dark,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomInnerPadding),
            ) {
                items(list, key = { it.name }) { mod ->
                    ModRow(mod = mod, active = category == 0, dark = dark, onClick = { onItemClick(mod) })
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(text: String, selected: Boolean, dark: Boolean, onClick: () -> Unit) {
    val bg = when {
        selected -> if (dark) Color(0xFF33518F) else Color(0xFF3B6FF5)
        else -> if (dark) Color(0xFF26262A) else Color(0xFFEFEFF4)
    }
    val fg = when {
        selected -> Color.White
        else -> if (dark) Color(0xFFC9C9CF) else Color(0xFF4A4A4F)
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = text, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** 右上角刷新：和底栏一样的圆形模糊按钮。 */
@Composable
private fun RefreshButton(modifier: Modifier = Modifier, dark: Boolean, onClick: () -> Unit) {
    val bg = if (dark) Color(0x33FFFFFF) else Color(0x1F000000)
    val tint = if (dark) Color(0xFFE6E6EA) else Color(0xFF3B3B3F)
    Box(
        modifier = modifier
            .size(52.dp)
            .background(bg, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.modules_refresh),
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun EmptyHint(text: String, dark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 72.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Extension,
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            tint = if (dark) Color(0xFF6E6E76) else Color(0x66000000),
        )
        Text(
            text = text,
            modifier = Modifier.padding(top = 10.dp),
            color = if (dark) Color(0xFF9A9AA2) else Color(0x99000000),
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun ModRow(mod: ModEntry, active: Boolean, dark: Boolean, onClick: () -> Unit) {
    val titleColor = if (dark) Color(0xFFEDEDF0) else Color(0xFF1B1B1B)
    val secondaryColor = if (dark) Color(0xFF9A9AA2) else Color(0xFF6B6B70)
    val successColor = if (dark) Color(0xFF7BD88F) else Color(0xFF1B7F3B)
    val accent = if (dark) Color(0xFF9FB4FF) else Color(0xFF5B5BD6)

    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ModRowHeight)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Extension,
                contentDescription = null,
                tint = accent,
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mod.title,
                    color = titleColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (mod.note.isNotBlank()) {
                    Text(
                        text = mod.name,
                        color = secondaryColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(text = formatSize(mod.size), color = secondaryColor, fontSize = 12.sp)
            }
            Spacer(Modifier.size(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (active) R.string.mod_active else R.string.mods_disabled),
                    color = if (active) successColor else secondaryColor,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.size(4.dp))
                Icon(
                    imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (active) successColor else secondaryColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (LocalUiMode.current == UiMode.Miuix) {
        MiuixCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 5.dp),
            onClick = onClick,
            showIndication = true,
        ) { content() }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 5.dp),
            onClick = onClick,
        ) { content() }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MiB"
    val mib = bytes / 1024.0 / 1024.0
    return if (mib >= 1024) String.format("%.2f GiB", mib / 1024) else String.format("%.1f MiB", mib)
}

@Composable
private fun ModDialogBox(
    state: ModDialogState,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    var note by remember(state.name) { mutableStateOf(initialNote) }
    val dark = isInDarkTheme()
    val surface = if (dark) Color(0xFF1E1E22) else Color.White
    val onSurface = if (dark) Color(0xFFEDEDF0) else Color(0xFF1B1B1B)
    val hint = if (dark) Color(0xFF9A9AA2) else Color(0xFF6B6B70)
    val accent = if (dark) Color(0xFF9FB4FF) else Color(0xFF5B5BD6)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(surface, RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.mod_dialog_title),
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = state.name,
                modifier = Modifier.padding(top = 10.dp),
                color = onSurface,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(if (state.enabled) R.string.mod_active else R.string.mods_disabled),
                modifier = Modifier.padding(top = 6.dp),
                color = hint,
                fontSize = 13.sp,
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.mod_note_hint)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = onSurface,
                    unfocusedTextColor = onSurface,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = hint.copy(alpha = 0.5f),
                    cursorColor = accent,
                ),
            )

            Spacer(Modifier.height(10.dp))
            DialogButton(
                text = stringResource(R.string.mod_note_save),
                background = if (dark) Color(0xFF2A2A38) else Color(0xFFEDEAFF),
                contentColor = accent,
                onClick = { onSaveNote(note.trim()) },
            )

            if (!state.noteOnly) {
                Spacer(Modifier.height(14.dp))
                DialogButton(
                    text = stringResource(if (state.enabled) R.string.mod_disable else R.string.mod_enable),
                    background = accent,
                    contentColor = Color.White,
                    onClick = onToggle,
                )
                Spacer(Modifier.height(10.dp))
                DialogButton(
                    text = stringResource(R.string.mod_delete),
                    background = if (dark) Color(0xFF3A2225) else Color(0xFFFFE8E6),
                    contentColor = if (dark) Color(0xFFFF9C93) else Color(0xFFD93025),
                    onClick = onDelete,
                )
            }

            Spacer(Modifier.height(10.dp))
            DialogButton(
                text = stringResource(R.string.mod_cancel),
                background = Color.Transparent,
                contentColor = hint,
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun DialogButton(
    text: String,
    background: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = contentColor, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}