package com.mingyan1.ntemodmanager.ui.util

import android.content.Context
import android.net.Uri
import com.mingyan1.ntemodmanager.R
import com.mingyan1.ntemodmanager.shell.ModRepository
import com.mingyan1.ntemodmanager.ui.viewmodel.ModListRefresh
import com.mingyan1.ntemodmanager.ui.viewmodel.PageRequest
import com.mingyan1.ntemodmanager.ui.viewmodel.PendingModNote

/** 把导入结果翻译成一句提示。 */
fun importResultMessage(context: Context, result: ModRepository.ImportResult): String = when {
    result.failed -> context.getString(R.string.mod_import_broken)

    result.imported.isNotEmpty() && result.duplicates.isNotEmpty() ->
        context.getString(R.string.mod_import_done, result.imported.size) +
            "，" + context.getString(R.string.mod_import_duplicate)

    result.imported.isNotEmpty() -> context.getString(R.string.mod_import_done, result.imported.size)

    result.duplicates.isNotEmpty() -> context.getString(R.string.mod_import_duplicate_all)

    else -> context.getString(R.string.mod_import_empty)
}

/**
 * 统一的导入收尾：
 * 有新模组就先弹备注框，等用户关掉（保存或取消）再刷新模组页、出提示并跳页；
 * 全是重复文件就直接提示，不弹框也不跳页。
 *
 * 刷新必须放在弹窗关闭之后：导入一结束就刷，会和弹窗同时发生，
 * 用户还没点保存列表就已经跳了一次，看起来像两件事在抢。
 */
fun handleImportResult(context: Context, uri: Uri, result: ModRepository.ImportResult) {
    val message = importResultMessage(context, result)
    val first = result.imported.firstOrNull()
    if (first != null) {
        PendingModNote.set(first) {
            ModListRefresh.notifyChanged()
            AppToast.show(message)
            PageRequest.to(1)
        }
    } else {
        ModListRefresh.notifyChanged()
        AppToast.show(message)
    }
}
