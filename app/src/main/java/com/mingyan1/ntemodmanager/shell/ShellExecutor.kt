package com.mingyan1.ntemodmanager.shell

import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.InputStream

data class ShellResult(
    val code: Int,
    val output: String,
) {
    val ok: Boolean get() = code == 0
}

/**
 * 统一的 shell 执行入口：优先用 root，其次用 Shizuku。
 *
 * 访问 /Android/data/<其它应用>/files 需要提权，普通权限拿不到。
 */
object ShellExecutor {

    /** 依次尝试 root、Shizuku，谁通用谁。 */
    fun exec(command: String): ShellResult {
        rootExec(command)?.let { if (it.ok) return it }
        shizukuExec(command)?.let { return it }
        return ShellResult(-1, "")
    }

    /** 上一次确认的结果缓存，避免每次进页面都跑 su 造成 1 秒闪烁。 */
    @Volatile
    private var cachedRoot: Boolean? = null
    @Volatile
    private var cachedRootAt = 0L

    fun hasRoot(): Boolean {
        val now = System.currentTimeMillis()
        cachedRoot?.let { if (now - cachedRootAt < 60_000) return it }
        val granted = runCatching {
            val result = rootExec("id") ?: return@runCatching false
            result.ok && result.output.contains("uid=0")
        }.getOrDefault(false)
        cachedRoot = granted
        cachedRootAt = now
        return granted
    }

    /** 启动时预检一次 root，界面就能立刻拿到结果。 */
    fun warmUp() {
        kotlin.concurrent.thread(isDaemon = true) { runCatching { hasRoot() } }
    }

    fun invalidateCache() {
        cachedRoot = null
    }

    fun shizukuAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (t: Throwable) {
        false
    }

    fun shizukuGranted(): Boolean = try {
        shizukuAlive() && Shizuku.checkSelfPermission() == 0
    } catch (t: Throwable) {
        false
    }

    private fun rootExec(command: String): ShellResult? = try {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        ShellResult(process.waitFor(), output)
    } catch (t: Throwable) {
        null
    }

    private fun shizukuExec(command: String): ShellResult? = try {
        if (!Shizuku.pingBinder()) {
            null
        } else {
            val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
            val process = service.newProcess(arrayOf("sh", "-c", command), null, null)
            val output = ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
                .bufferedReader()
                .use { it.readText() }
            ShellResult(process.waitFor(), output)
        }
    } catch (t: Throwable) {
        null
    }

    /**
     * 把 [input] 写到 [dest]，用于导入模组。
     *
     * 目标在别的应用数据目录里，普通写文件权限做不到，
     * 所以交给 root/Shizuku 起的 `cat > 文件` 进程，边读边写，避免整个文件进内存。
     */
    fun writeFile(dest: String, input: InputStream): Boolean {
        val command = "cat > \"$dest\""
        rootWrite(command, input)?.let { return it }
        return shizukuWrite(command, input) ?: false
    }

    private fun rootWrite(command: String, input: InputStream): Boolean? {
        val process = try {
            ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        } catch (t: Throwable) {
            return null
        }
        return try {
            input.copyTo(process.outputStream)
            process.outputStream.close()
            process.waitFor() == 0
        } catch (t: Throwable) {
            false
        } finally {
            runCatching { process.destroy() }
        }
    }

    private fun shizukuWrite(command: String, input: InputStream): Boolean? = try {
        if (!Shizuku.pingBinder()) {
            null
        } else {
            val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
            val process = service.newProcess(arrayOf("sh", "-c", command), null, null)
            ParcelFileDescriptor.AutoCloseOutputStream(process.outputStream).use { output ->
                input.copyTo(output)
            }
            process.waitFor() == 0
        }
    } catch (t: Throwable) {
        false
    }

    /** 以流的方式读取文件内容，用于打包模组。 */
    fun openRead(path: String): InputStream? {
        val root = try {
            ProcessBuilder("su", "-c", "cat \"$path\" 2>/dev/null").start()
        } catch (t: Throwable) {
            null
        }
        if (root != null) return root.inputStream

        return try {
            if (!Shizuku.pingBinder()) {
                null
            } else {
                val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
                val process = service.newProcess(arrayOf("sh", "-c", "cat \"$path\" 2>/dev/null"), null, null)
                ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
            }
        } catch (t: Throwable) {
            null
        }
    }

    /** 文件大小（字节），拿不到返回 null。 */
    fun fileSize(path: String): Long? =
        exec("stat -c %s \"$path\" 2>/dev/null").output.trim().toLongOrNull()
}
