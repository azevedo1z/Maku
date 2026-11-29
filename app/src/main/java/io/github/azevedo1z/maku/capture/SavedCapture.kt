package io.github.azevedo1z.maku.capture

import android.graphics.Bitmap
import android.net.Uri
import io.github.azevedo1z.maku.storage.MediaKind

/** A capture already in the gallery: [uri] opens it (null if the system did not report one). */
class SavedCapture(val uri: Uri?, val kind: MediaKind, val thumbnail: Bitmap?)
