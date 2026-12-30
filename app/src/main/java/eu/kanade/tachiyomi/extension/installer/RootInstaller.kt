package eu.kanade.tachiyomi.extension.installer

import android.app.Service
import eu.kanade.tachiyomi.extension.model.InstallStep
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import java.io.File

class RootInstaller(private val service: Service) : Installer(service) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override var ready = true

    override fun processEntry(entry: Entry) {
        super.processEntry(entry)
        scope.launch {
            val tempApk = File(service.cacheDir, "root_install_${entry.downloadId}.apk")
            try {
                val inputStream = service.contentResolver.openInputStream(entry.uri)
                    ?: throw IllegalStateException("Cannot open input stream for ${entry.uri}")
                inputStream.use { input ->
                    tempApk.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                service.contentResolver.delete(entry.uri, null, null)

                val fileSize = tempApk.length()
                if (fileSize <= 0L) {
                    throw IllegalStateException("APK file is empty: ${tempApk.absolutePath}")
                }

                // Escape single quotes so paths with apostrophes stay valid inside the shell command
                val escapedPath = tempApk.absolutePath.replace("'", "'\\''")
                val command = "cat '$escapedPath' | pm install -r -d -S $fileSize"

                val process = ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
                val exitCode = process.waitFor()

                if (exitCode == 0 && output.contains("Success", ignoreCase = true)) {
                    continueQueue(InstallStep.Installed)
                } else {
                    logcat(LogPriority.ERROR) {
                        "Root failed to install ${entry.downloadId} (exit=$exitCode): $output"
                    }
                    if (output.isEmpty() || exitCode == 127 || exitCode == 13) {
                        withContext(Dispatchers.Main) {
                            service.toast(MR.strings.ext_installer_root_failed)
                        }
                    }
                    if (getActiveEntry() == entry) continueQueue(InstallStep.Error)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Failed to install extension ${entry.downloadId} ${entry.uri}" }
                withContext(Dispatchers.Main) {
                    service.toast(MR.strings.ext_installer_root_failed)
                }
                if (getActiveEntry() == entry) continueQueue(InstallStep.Error)
            } finally {
                tempApk.delete()
            }
        }
    }

    // Don't cancel if entry is already started installing
    override fun cancelEntry(entry: Entry): Boolean = getActiveEntry() != entry

    override fun onDestroy() {
        logcat { "RootInstaller destroy" }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isRootAvailable(): Boolean {
            return try {
                val process = ProcessBuilder("su", "-c", "id")
                    .redirectErrorStream(true)
                    .start()
                process.inputStream.bufferedReader().use { it.readText() }
                process.waitFor() == 0
            } catch (_: Exception) {
                false
            }
        }
    }
}
