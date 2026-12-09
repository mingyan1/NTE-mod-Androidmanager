package com.mingyan1.ntemodmanager.shell

import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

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

    fun hasRoot(): Boolean {
        val result = rootExec("id") ?: return false
        return result.ok && result.output.contains("uid=0")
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
}