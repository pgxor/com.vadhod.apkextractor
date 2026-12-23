package com.vadhod.apkextractor.core.util

import com.vadhod.apkextractor.core.model.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilenamesTest {

    @Test
    fun sanitize_strips_illegal_characters() {
        val result = sanitizeFileName("""My/App:Name*?"<>|""")
        assertFalse(result.any { it in """/\:*?"<>|""" })
    }

    @Test
    fun sanitize_falls_back_when_blank() {
        assertEquals("fallback", sanitizeFileName("///", fallback = "fallback"))
    }

    @Test
    fun apkFileName_uses_label_version_code() {
        val app = AppEntry(
            packageName = "com.example.app",
            label = "Example App",
            versionName = "2.3.1",
            versionCode = 42,
            isSystem = false,
            baseApkPath = "/x/base.apk",
            splitApkPaths = emptyList(),
            totalSizeBytes = 0,
            firstInstallTime = 0,
            lastUpdateTime = 0,
            minSdk = 29,
            targetSdk = 37,
        )
        assertEquals("Example_App_2.3.1_42.apk", apkFileName(app, "apk"))
    }

    /** Android file systems cap a name at 255 bytes, and non-Latin letters take 2-4 bytes each. */
    @Test
    fun apkFileName_fits_the_file_system_limit_and_keeps_its_extension() {
        val labels = listOf("x".repeat(400), "\u0628".repeat(300), "\uD83D\uDE00".repeat(200))
        for (label in labels) {
            val name = apkFileName(entry(label = label, versionName = "9".repeat(300)), "apks")
            // Leave room for a " (n)" collision suffix and MediaStore's ".pending-<time>-" prefix.
            assertTrue("${name.toByteArray().size} bytes", name.toByteArray().size <= 220)
            assertTrue(name.endsWith("_42.apks"))
            assertFalse("cut an emoji in half", name.contains('\uFFFD') || String(name.toByteArray()) != name)
        }
    }

    @Test
    fun sanitize_strips_control_characters_and_keeps_non_latin_letters() {
        assertFalse(sanitizeFileName("a\u0000\n\tb").any { it.isISOControl() })
        assertEquals("\u0627\u0644\u0641", sanitizeFileName("\u0627\u0644\u0641"))
    }

    private fun entry(label: String, versionName: String?) = AppEntry(
        packageName = "com.example.app",
        label = label,
        versionName = versionName,
        versionCode = 42,
        isSystem = false,
        baseApkPath = "/x/base.apk",
        splitApkPaths = emptyList(),
        totalSizeBytes = 0,
        firstInstallTime = 0,
        lastUpdateTime = 0,
        minSdk = 29,
        targetSdk = 37,
    )
}
