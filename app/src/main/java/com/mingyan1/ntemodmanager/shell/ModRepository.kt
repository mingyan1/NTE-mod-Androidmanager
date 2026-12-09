package com.mingyan1.ntemodmanager.shell

/**
 * 模组目录扫描。
 *
 * 游戏把模组放在这个目录里，每个模组由同名的 .pak / .ucas / .utoc 三个文件组成，
 * 列表里只按去掉后缀的名字展示一份。
 */
object ModRepository {

    const val MODS_DIR =
        "/storage/emulated/0/Android/data/com.hottagames.yh.laohu/files/HT/Content/PatchPaks/~mods"

    private val MOD_EXTENSIONS = setOf("pak", "ucas", "utoc")

    /** 列出目录里的模组名（不含后缀），失败时返回空列表。 */
    fun listModules(): List<String> {
        val result = ShellExecutor.exec("ls -1 \"$MODS_DIR\" 2>/dev/null")
        return parse(result.output)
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
}