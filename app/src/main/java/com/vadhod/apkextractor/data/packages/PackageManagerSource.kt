package com.vadhod.apkextractor.data.packages

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.vadhod.apkextractor.core.model.AppEntry
import com.vadhod.apkextractor.core.util.DispatcherProvider
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Reads installed apps from [PackageManager] and maps them to the pure-domain [AppEntry]
 * (architecture.md §7.1). All work runs on [DispatcherProvider.io] — enumeration + label loading is
 * blocking (rules.md §C-15). No Android types escape past this boundary.
 */
class PackageManagerSource(
    private val packageManager: PackageManager,
    private val dispatchers: DispatcherProvider,
) {
    suspend fun loadAll(): List<AppEntry> = withContext(dispatchers.io) {
        @Suppress("DEPRECATION", "QueryPermissionsNeeded")
        packageManager.getInstalledPackages(0).mapNotNull { it.toAppEntry() }
    }

    /**
     * The system's package-change sequence number, or [since] itself when nothing was installed,
     * updated or removed after [since]. Lets the list reload only when it is actually stale, with
     * no broadcast receiver and no extra permission.
     */
    suspend fun changeSequence(since: Int): Int = withContext(dispatchers.io) {
        packageManager.getChangedPackages(since)?.sequenceNumber ?: since
    }

    private fun PackageInfo.toAppEntry(): AppEntry? {
        val ai = applicationInfo ?: return null
        val base = ai.sourceDir ?: return null
        val splits = ai.splitSourceDirs?.toList().orEmpty()
        val totalSize = (listOf(base) + splits).sumOf { path ->
            runCatching { File(path).length() }.getOrDefault(0L)
        }
        return AppEntry(
            packageName = packageName,
            // A broken or empty label must not hide the app or fail the whole list.
            label = runCatching { ai.loadLabel(packageManager).toString() }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: packageName,
            versionName = versionName,
            versionCode = longVersionCode,
            isSystem = (ai.flags and SYSTEM_FLAGS) != 0,
            baseApkPath = base,
            splitApkPaths = splits,
            totalSizeBytes = totalSize,
            firstInstallTime = firstInstallTime,
            lastUpdateTime = lastUpdateTime,
            minSdk = ai.minSdkVersion,
            targetSdk = ai.targetSdkVersion,
            isEnabled = ai.enabled,
        )
    }

    private companion object {
        const val SYSTEM_FLAGS = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
    }
}
