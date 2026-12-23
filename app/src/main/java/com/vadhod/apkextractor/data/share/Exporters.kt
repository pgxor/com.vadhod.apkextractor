package com.vadhod.apkextractor.data.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import com.vadhod.apkextractor.core.model.AppEntry
import com.vadhod.apkextractor.core.util.apkFileName
import com.vadhod.apkextractor.core.util.exportLabel
import com.vadhod.apkextractor.data.extract.ApkSink
import java.io.File
import java.io.OutputStream

/**
 * One-off share / icon-export helpers (architecture.md §7.3–7.4). Sharing copies `base.apk` into the
 * only FileProvider-exposed location (`cacheDir/shared/`, see res/xml/file_paths.xml) before granting
 * a content URI — the real APK path under /data/app is not directly shareable.
 */
object Exporters {

    const val ICON_MIME = "image/png"
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun iconFileName(app: AppEntry): String =
        "${exportLabel(app)}_icon.png"

    /** Renders the app's launcher icon to a PNG at the user-chosen SAF [uri]. Returns success. */
    fun exportIconPng(context: Context, app: AppEntry, uri: Uri): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { writeIconPng(context, app, it) } ?: false
    }.getOrDefault(false)

    /** Same as above, but into [sink], for devices with no system "save as" screen. */
    fun exportIconPng(context: Context, app: AppEntry, sink: ApkSink): Boolean = runCatching {
        val file = sink.create(iconFileName(app), ICON_MIME)
        try {
            check(file.openOutputStream().use { writeIconPng(context, app, it) }) { "PNG encoding failed" }
            file.commit()
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
        true
    }.getOrDefault(false)

    private fun writeIconPng(context: Context, app: AppEntry, out: OutputStream): Boolean =
        context.packageManager.getApplicationIcon(app.packageName).toBitmap()
            .compress(Bitmap.CompressFormat.PNG, 100, out)

    /** Builds an ACTION_SEND intent for the app's base APK via a FileProvider content URI. */
    fun buildApkShareIntent(context: Context, app: AppEntry): Intent {
        val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val staged = File(shareDir, apkFileName(app, "apk"))
        File(app.baseApkPath).copyTo(staged, overwrite = true)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", staged)
        return Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
