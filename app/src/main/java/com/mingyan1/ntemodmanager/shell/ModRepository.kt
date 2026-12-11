package com.mingyan1.ntemodmanager.shell

import android.net.Uri
import com.mingyan1.ntemodmanager.templateApp
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * 模组目录读写。
 *
 * 已启用：游戏读取的 ~mods 目录，里面是散放的 pak/ucas/utoc。
 * 未启用：/storage/emulated/0/NTE mod/，每个模组是一个 <名字>.zip 压缩包。
 *
 * 停用 = 三个文件压成一个 zip 再删除原文件；启用 = 解压回游戏目录。
 */
object ModRepository {

    const val MODS_DIR =
        "/storage/emulated/0/Android/data/com.hottagames.yh.laohu/files/HT/Content/PatchPaks/~mods"

    const val DISABLED_DIR = "/storage/emulated/0/NTE mod"

    private val MOD_EXTENSIONS = listOf("pak", "ucas", "utoc")

    /** 已启用的模组：名字 + 三个文件合计大小。 */
    fun listEnabled(): List<Pair<String, Long>> = entries(MODS_DIR, zipped = false)

    /** 未启用的模组：名字 + zip 大小。 */
    fun listDisabled(): List<Pair<String, Long>> = entries(DISABLED_DIR, zipped = true)

    /** 停用：把三个文件打包成 <名字>.zip 放到 NTE mod，然后删掉原文件。 */
    fun disable(name: String): Boolean {
        val target = File(DISABLED_DIR)
        if (!target.exists()) target.mkdirs()
        val zipFile = File(target, "$name.zip")

        var written = 0
        runCatching {
            ZipOutputStream(BufferedOutputStream(zipFile.outputStream())).use { zip ->
                zip.setLevel(Deflater.NO_COMPRESSION)
                MOD_EXTENSIONS.forEach { ext ->
                    val path = "$MODS_DIR/$name.$ext"
                    val input = ShellExecutor.openRead(path) ?: return@forEach
                    input.use {
                        zip.putNextEntry(ZipEntry("$name.$ext"))
                        it.copyTo(zip)
                        zip.closeEntry()
                        written++
                    }
                }
            }
        }.onFailure {
            zipFile.delete()
            return false
        }

        if (written == 0) {
            zipFile.delete()
            return false
        }

        ShellExecutor.exec(buildString {
            MOD_EXTENSIONS.forEach { ext -> append("rm -f \"$MODS_DIR/$name.$ext\"; ") }
            append("true")
        })
        return true
    }

    /** 启用：解压 <名字>.zip 回游戏目录，成功后删掉压缩包。 */
    fun enable(name: String): Boolean {
        val zipFile = File(DISABLED_DIR, "$name.zip")
        if (!zipFile.exists()) return false

        var ok = true
        runCatching {
            ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val fileName = entry.name.substringAfterLast('/')
                        val ext = fileName.substringAfterLast('.', "").lowercase()
                        if (ext in MOD_EXTENSIONS && fileName.isNotEmpty()) {
                            if (!ShellExecutor.writeFile("$MODS_DIR/$fileName", zip)) ok = false
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }.onFailure { return false }

        if (ok) zipFile.delete()
        return ok
    }

    fun delete(name: String, enabled: Boolean): Boolean {
        val command = if (enabled) {
            MOD_EXTENSIONS.joinToString("; ") { ext -> "rm -f \"$MODS_DIR/$name.$ext\"" } + "; true"
        } else {
            "rm -f \"$DISABLED_DIR/$name.zip\"; true"
        }
        return ShellExecutor.exec(command).ok
    }

    /**
     * 导入结果：[imported] 是写进游戏目录的模组名，[duplicates] 是写文件失败、没能落地的。
     * [failed] 表示压缩包本身读不了（不是标准 zip、损坏、或 uri 权限已失效），
     * 这种情况不能报成「里面没有 pak/ucas/utoc」，否则用户会以为文件丢了。
     */
    data class ImportResult(
        val imported: List<String> = emptyList(),
        val duplicates: List<String> = emptyList(),
        val failed: Boolean = false,
    )

    /**
     * 从压缩包导入：递归找 pak/ucas/utoc（压缩包里的子目录也会被找到），
     * 按文件名写进 ~mods 目录。
     *
     * 同名一律直接覆盖：已启用目录里的旧文件被新文件替换；如果「未启用」目录里
     * 还有同名 zip，也一并删掉，避免留下一个旧版本在列表里重复出现。
     */
    fun importZip(uri: Uri): ImportResult {
        val cache = File(templateApp.cacheDir, "mod_import.zip")
        cache.delete()
        runCatching {
            templateApp.contentResolver.openInputStream(uri)?.use { input ->
                cache.outputStream().use { output -> input.copyTo(output) }
            } ?: error("openInputStream returned null")
        }.onFailure {
            cache.delete()
            return ImportResult(failed = true)
        }

        val disabled = listDisabled().map { it.first }.toSet()
        val imported = mutableListOf<String>()
        val duplicates = mutableListOf<String>()

        var broken = false
        runCatching {
            ZipFile(cache).use { zip ->
                // 先按模组名分组，才能判断整组文件是否都还没装
                val groups = linkedMapOf<String, MutableList<ZipEntry>>()
                zip.entries().asSequence()
                    .filterNot { it.isDirectory }
                    .filter { entry ->
                        val ext = entry.name.substringAfterLast('.', "").lowercase()
                        ext in MOD_EXTENSIONS
                    }
                    .forEach { entry ->
                        val fileName = entry.name.substringAfterLast('/')
                        if (fileName.isEmpty()) return@forEach
                        val base = fileName.substringBeforeLast('.')
                        if (base.isEmpty()) return@forEach
                        groups.getOrPut(base) { mutableListOf() }.add(entry)
                    }

                groups.forEach { (base, entries) ->
                    var any = false
                    entries.forEach { entry ->
                        val fileName = entry.name.substringAfterLast('/')
                        zip.getInputStream(entry).use { input ->
                            if (ShellExecutor.writeFile("$MODS_DIR/$fileName", input)) any = true
                        }
                    }
                    if (any) {
                        // 新文件已经落地，旧的未启用副本就没用了，删掉免得列表里出现两份
                        if (base in disabled) delete(base, enabled = false)
                        imported.add(base)
                    } else {
                        duplicates.add(base)
                    }
                }
            }
        }.onFailure { broken = true }
        cache.delete()
        return ImportResult(
            imported = imported,
            duplicates = duplicates,
            failed = broken,
        )
    }

    /** 读取目录里的模组：zipped=true 时按 <名字>.zip 解析，否则按文件后缀聚合。 */
    private fun entries(dir: String, zipped: Boolean): List<Pair<String, Long>> {
        val command = "cd \"$dir\" 2>/dev/null && for f in *; do [ -f \"\$f\" ] && stat -c \"%n %s\" \"\$f\"; done"
        val output = ShellExecutor.exec(command).output
        val result = linkedMapOf<String, Long>()

        output.lineSequence().forEach { line ->
            val parts = line.trim().split(' ')
            if (parts.size != 2) return@forEach
            val fileName = parts[0]
            val size = parts[1].toLongOrNull() ?: return@forEach
            if (zipped) {
                if (!fileName.endsWith(".zip", ignoreCase = true)) return@forEach
                result[fileName.dropLast(4)] = size
            } else {
                val dot = fileName.lastIndexOf('.')
                if (dot <= 0) return@forEach
                if (fileName.substring(dot + 1).lowercase() !in MOD_EXTENSIONS) return@forEach
                val base = fileName.substring(0, dot)
                result[base] = (result[base] ?: 0L) + size
            }
        }
        return result.map { it.key to it.value }
    }
}