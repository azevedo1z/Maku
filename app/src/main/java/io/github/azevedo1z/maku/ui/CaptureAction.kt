package io.github.azevedo1z.maku.ui

import android.Manifest
import android.os.Build

/** A capture the user asked for, with the permissions it needs and its permission request code. */
enum class CaptureAction(val requestCode: Int, val permissions: List<String>) {
    PHOTO(requestCode = 2, permissions = storagePermissions()),
    RECORD(requestCode = 3, permissions = listOf(Manifest.permission.RECORD_AUDIO) + storagePermissions()),
}

/** Android 10+ saves through MediaStore, which needs no storage permission. */
private fun storagePermissions(): List<String> =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else {
        emptyList()
    }
