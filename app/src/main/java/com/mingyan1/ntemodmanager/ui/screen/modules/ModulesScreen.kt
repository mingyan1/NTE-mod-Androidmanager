package com.mingyan1.ntemodmanager.ui.screen.modules

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.OutlinedTextField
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
import com.mingyan1.ntemodmanager.ui.util.BlurredBar
import com.mingyan1.ntemodmanager.ui.util.rememberBlurBackdrop
import com.mingyan1.ntemodmanager.ui.viewmodel.ModEntry
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceUiState
import com.mingyan1.ntemodmanager.ui.viewmodel.ServiceViewModel
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val ModRowHeight = 88.dp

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
    var actionTarget by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            Toast.makeText(context, R.string.mod_import_running, Toast.LENGTH_SHORT).show()
            viewModel.importMod(uri) { imported ->
                val message = if (imported.isNotEmpty()) {
                    context.getString(R.string.mod_import_done, imported.size)
                } else {
                    context.getString(R.string.mod_import_empty)
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                // 导入成功后直接让用户给第一个模组起个名字
                if (imported.isNotEmpty()) {
                    category = 0
                    actionTarget = imported.first() to true
                }
            }
        }
    }
    val onImport = { importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }

    val list = if (category == 0) state.enabledMods else state.disabledMods

    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            CategoryRow(
                category = category,
                enabledCount = state.enabledMods.size,
                disabledCount = state.disabledMods.size,
                onSelect = { category = it },
            )
            ImportRow(onClick = onImport)
            if (list.isEmpty()) {
                EmptyHint(
                    text = stringResource(
                        when {
                            !state.serviceRunning -> R.string.modules_empty_unauthorized
                            category == 0 -> R.string.modules_empty
                            else -> R.string.mods_disabled_empty
                        }
                    ),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomInnerPadding),
                ) {
                    items(list, key = { it.name }) { mod ->
                        ModRow(
                            mod = mod,
                            active = category == 0,
                            onClick = { actionTarget = mod.name to (category == 0) },
                        )
                    }
                }
            }
        }
    }

    when (LocalUiMode.current) {
        UiMode.Miuix -> ModulesMiuix(state, content)
        UiMode.Material -> ModulesMaterial(state, content)
    }

    actionTarget?.let { (name, enabled) ->
        ModActionDialog(
            name = name,
            enabled = enabled,
            initialNote = viewModel.noteOf(name),
            onDismiss = { actionTarget = null },
            onSaveNote = { note ->
                actionTarget = null
                viewModel.setNote(name, note)
            },
            onDelete = {
                actionTarget = null
                viewModel.deleteMod(name, enabled)
            },
            onToggle = {
                actionTarget = null
                if (enabled) viewModel.disableMod(name) else viewModel.enableMod(name)
            },
        )
    }
}

@Composable
private fun ModulesMiuix(state: ServiceUiState, content: @Composable () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val barColor = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface

    MiuixScaffold(
        topBar = {
            BlurredBar(backdrop) {
                MiuixTopAppBar(
                    title = stringResource(R.string.modules),
                    color = barColor,
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            content()
        }
    }
}

@Composable
private fun ModulesMaterial(state: ServiceUiState, content: @Composable () -> Unit) {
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
            )
        },
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            content()
        }
    }
}

@Composable
private fun CategoryRow(
    category: Int,
    enabledCount: Int,
    disabledCount: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CategoryChip(
            text = "${stringResource(R.string.mods_enabled)} $enabledCount",
            selected = category == 0,
            onClick = { onSelect(0) },
        )
        CategoryChip(
            text = "${stringResource(R.string.mods_disabled)} $disabledCount",
            selected = category == 1,
            onClick = { onSelect(1) },
        )
    }
}

@Composable
private fun CategoryChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) Color(0xFF3B6FF5) else Color(0x14000000)
    val fg = if (selected) Color.White else Color(0xFF333333)
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = text, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun ImportRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.FileDownload,
            contentDescription = null,
            tint = Color(0xFF3B6FF5),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.mod_import),
            color = Color(0xFF3B6FF5),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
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
            tint = Color(0x66000000),
        )
        Text(
            text = text,
            modifier = Modifier.padding(top = 10.dp),
            color = Color(0x99000000),
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun ModRow(mod: ModEntry, active: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        onClick = onClick,
    ) {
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
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mod.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                if (mod.note.isNotBlank()) {
                    Text(
                        text = mod.name,
                        fontSize = 12.sp,
                        color = Color(0x99000000),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatSize(mod.size),
                    fontSize = 12.sp,
                    color = Color(0x99000000),
                )
            }
            Spacer(Modifier.size(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (active) R.string.mod_active else R.string.mods_disabled),
                    color = if (active) Color(0xFF1B7F3B) else Color(0x99000000),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.size(4.dp))
                Icon(
                    imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (active) Color(0xFF1B7F3B) else Color(0x66000000),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MiB"
    val mib = bytes / 1024.0 / 1024.0
    return if (mib >= 1024) {
        String.format("%.2f GiB", mib / 1024)
    } else {
        String.format("%.1f MiB", mib)
    }
}

@Composable
private fun ModActionDialog(
    name: String,
    enabled: Boolean,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
) {
    var note by remember { mutableStateOf(initialNote) }
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.mod_dialog_title),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = name,
                    modifier = Modifier.padding(top = 10.dp),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(if (enabled) R.string.mod_active else R.string.mods_disabled),
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.mod_note_hint)) },
                    singleLine = true,
                )
                Spacer(Modifier.height(10.dp))
                DialogButton(
                    text = stringResource(R.string.mod_note_save),
                    background = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { onSaveNote(note.trim()) },
                )

                Spacer(Modifier.height(16.dp))

                DialogButton(
                    text = stringResource(if (enabled) R.string.mod_disable else R.string.mod_enable),
                    background = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    onClick = onToggle,
                )
                Spacer(Modifier.height(10.dp))
                DialogButton(
                    text = stringResource(R.string.mod_delete),
                    background = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = onDelete,
                )
                Spacer(Modifier.height(10.dp))
                DialogButton(
                    text = stringResource(R.string.mod_cancel),
                    background = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onDismiss,
                )
            }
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