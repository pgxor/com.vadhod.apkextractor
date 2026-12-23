package com.vadhod.apkextractor.data.extract

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.IOException
import java.io.OutputStream

/**
 * Fallback for devices with no system folder picker, such as Google TV (GitHub issue #3). Writes to
 * [FOLDER] through MediaStore, which needs no permission for an app's own files on Android 10+.
 * Only used when SAF is unavailable; [SafApkSink] stays the normal path (rules.md §A-4).
 */
class MediaStoreApkSink(private val context: Context) : ApkSink {

    /** MediaStore resolves name collisions itself, so the final name is read back from the row. */
    override fun create(desiredName: String, mimeType: String): SinkFile {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, desiredName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER)
            // Hidden from other apps until commit(), so nobody can open a half-written APK.
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create \"$desiredName\" in $FOLDER")
        return MediaStoreSinkFile(context, uri, desiredName)
    }

    private class MediaStoreSinkFile(
        private val context: Context,
        private val uri: Uri,
        private val desiredName: String,
    ) : SinkFile {
        override val displayName: String
            get() = runCatching {
                context.contentResolver
                    .query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull() ?: desiredName

        override fun openOutputStream(): OutputStream =
            context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Could not open output stream for $desiredName")

        override fun commit() {
            val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (context.contentResolver.update(uri, values, null, null) == 0) {
                throw IOException("Could not finish saving $desiredName")
            }
        }

        override fun delete() {
            runCatching { context.contentResolver.delete(uri, null, null) }
        }
    }

    companion object {
        /** Relative to shared storage; also shown to the user as the save location. */
        val FOLDER = "${Environment.DIRECTORY_DOWNLOADS}/Vadhod"
    }
}
