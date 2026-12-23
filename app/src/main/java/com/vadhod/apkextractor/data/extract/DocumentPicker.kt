package com.vadhod.apkextractor.data.extract

import android.content.Intent
import android.content.pm.PackageManager

/** Detects whether this device has a real system document picker (GitHub issue #3). */
object DocumentPicker {

    fun canPickFolder(pm: PackageManager): Boolean = resolves(pm, Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))

    fun canCreateDocument(pm: PackageManager, mimeType: String): Boolean =
        resolves(pm, Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mimeType))

    private fun resolves(pm: PackageManager, intent: Intent): Boolean =
        isRealPicker(intent.resolveActivity(pm)?.packageName)

    /**
     * Android TV ships placeholder activities in a "frameworkpackagestubs" package. They accept the
     * intent but only show a "not supported" message, so resolving to one means there is no picker.
     */
    internal fun isRealPicker(packageName: String?): Boolean =
        packageName != null && !packageName.contains("frameworkpackagestubs", ignoreCase = true)
}
