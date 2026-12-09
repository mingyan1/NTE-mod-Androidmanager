package com.mingyan1.ntemodmanager.shell

import android.net.Uri
import com.mingyan1.ntemodmanager.templateApp
import java.io.File
import java.util.zip.ZipFile

/**
 * 模组目录读写。
 *
 * 已启用：游戏读取的 ~mods 目录
 * 未启用：/storage/emulated/0/NTE mod/
 *
 * 每个模组由同名的 .pak / .ucas / .utoc 组成，列表里按去掉后缀的名字展示一份。
 */
object ModRepository {

    const val MODS_DIR =
        "/storage/emulated/0/Android/data/com.hottagames.yh.laohu/files/HT/Content/PatchPaks/~mods"

    const val DISABLED_DIR = "/storage/emulated/0/NTE mod"

    private val MOD_EXTENSIONS = listOf("pak", "ucas", "utoc")

    fun listEnabled(): List<String> = list(MODS_DIR)

    fun listDisabled(): List<String> = list(DISABLED_DIR)

    /** 停用：把三个文件挪到 NTE mod。 */
    fun disable(name: String): Boolean = move(MODS_DIR, DISABLED_DIR, name)

    /** 启用：把三个文件挪回 ~mods。 */
    fun enable(name: String): Boolean = move(DISABLED_DIR, MODS_DIR, name)

    fun delete(name: String, enabled: Boolean): Boolean {
        val dir = if (enabled) MODS_DIR else DISABLED_DIR
        val command = MOD_EXTENSIONS.joinToString("; ") { ext ->
            "rm -f \"$dir/$name.$ext\""
        } + "; true"
        return ShellExecutor.exec(command).ok
    }

    /**
     * 从压缩包导入：递归找 pak/ucas/utoc（压缩包里的子目录也会被找到），
     * 按文件名写进 ~mods 目录。
     *
     * @return 成功写入的文件数
     */
    fun importZip(uri: Uri): List<String> {
        val cache = File(templateApp.cacheDir, "mod_import.zip")
        runCatching {
            templateApp.contentResolver.openInputStream(uri)?.use { input ->
                cache.outputStream().use { output -> input.copyTo(output) }
            }
        }.onFailure { return emptyList() }

        val imported = mutableListOf<String>()
        runCatching {
            ZipFile(cache).use { zip ->
                zip.entries().asSequence()
                    .filterNot { it.isDirectory }
                    .filter { entry ->
                        val ext = entry.name.substringAfterLast('.', "").lowercase()
                        ext in MOD_EXTENSIONS
                    }
                    .forEach { entry ->
                        val fileName = entry.name.substringAfterLast('/')
                        if (fileName.isEmpty()) return@forEach
                        zip.getInputStream(entry).use { input ->
                            if (ShellExecutor.writeFile("$MODS_DIR/$fileName", input)) {
                                val base = fileName.substringBeforeLast('.')
                                if (base !in imported) imported.add(base)
                            }
                        }
                    }
            }
        }
        cache.delete()
        return imported
    }

    private fun list(dir: String): List<String> =
        parse(ShellExecutor.exec("ls -1 \"$dir\" 2>/dev/null").output)

    /** 每个模组三个文件的总大小（字节）。 */
    fun sizes(dir: String): Map<String, Long> {
        val command = "cd \"$dir\" 2>/dev/null && for f in *; do [ -f \"\$f\" ] && stat -c \"%n %s\" \"\$f\"; done"
        val output = ShellExecutor.exec(command).output
        val result = mutableMapOf<String, Long>()
        output.lineSequence().forEach { line ->
            val parts = line.trim().split(' ')
            if (parts.size != 2) return@forEach
            val fileName = parts[0]
            val size = parts[1].toLongOrNull() ?: return@forEach
            val dot = fileName.lastIndexOf('.')
            if (dot <= 0) return@forEach
            if (fileName.substring(dot + 1).lowercase() !in MOD_EXTENSIONS) return@forEach
            val base = fileName.substring(0, dot)
            result[base] = (result[base] ?: 0L) + size
        }
        return result
    }

    /** 把 `ls` 输出解析成去重后的模组名。 */
    fun parse(output: String): List<String> =
        output.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { name ->
                val dot = name.lastIndexOf('.')
                if (dot <= 0) {
                    null
                } else {
                    val ext = name.substring(dot + 1).lowercase()
                    if (ext in MOD_EXTENSIONS) name.substring(0, dot) else null
                }
            }
            .distinct()
            .sorted()
            .toList()

    private fun move(from: String, to: String, name: String): Boolean {
        val command = buildString {
            append("mkdir -p \"$to\"; ")
            MOD_EXTENSIONS.forEach { ext ->
                append("[ -f \"$from/$name.$ext\" ] && mv -f \"$from/$name.$ext\" \"$to/\"; ")
            }
            append("true")
        }
        return ShellExecutor.exec(command).ok
    }
}