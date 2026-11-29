package io.github.azevedo1z.maku.storage

/** [directory] repeats the Environment.DIRECTORY_* values so this class stays testable on the JVM. */
enum class MediaKind(val mimeType: String, val extension: String, val directory: String) {
    PHOTO("image/jpeg", "jpg", "Pictures"),
    VIDEO("video/mp4", "mp4", "Movies");

    val relativePath: String get() = "$directory/$ALBUM"

    companion object {
        const val ALBUM = "Maku"
    }
}
