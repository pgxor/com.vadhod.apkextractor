package com.vadhod.apkextractor.data.extract

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentPickerTest {

    @Test
    fun no_handler_means_no_picker() = assertFalse(DocumentPicker.isRealPicker(null))

    @Test
    fun tv_placeholder_is_not_a_picker() =
        assertFalse(DocumentPicker.isRealPicker("com.android.tv.frameworkpackagestubs"))

    @Test
    fun documentsui_is_a_picker() {
        assertTrue(DocumentPicker.isRealPicker("com.android.documentsui"))
        assertTrue(DocumentPicker.isRealPicker("com.google.android.documentsui"))
    }
}
