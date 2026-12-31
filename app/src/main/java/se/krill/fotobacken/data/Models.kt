package se.krill.fotobacken.data

import android.net.Uri
import androidx.compose.runtime.Immutable

/** En bild, antingen från mobilen ("l:…") eller från Dropbox ("d:…"). */
@Immutable
data class Photo(
    val key: String,
    val thumb: Any,
    val full: Any,
    val name: String,
    val folderKey: String,
    val folderName: String,
    val date: Long,
    val size: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val uri: Uri? = null,
    val onSdCard: Boolean = false,
    val location: String? = null,
) {
    val isDropbox: Boolean get() = key.startsWith("d:")

    /** Bredd/höjd för rutnätet. Okänt format (t.ex. Dropbox) blir kvadratiskt; extrema format tämjs. */
    val aspect: Float
        get() = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.56f, 2.2f) else 1f
}

data class Folder(
    val key: String,
    val name: String,
    val count: Int,
    val cover: Photo?,
    val onSdCard: Boolean,
    val location: String?,
)

/** Miniatyr från Androids egen miniatyrcache (Android 10+). */
data class LocalThumb(val uri: Uri)

/** Modell som Coil laddar via DropboxFetcher. */
data class DropboxImage(val path: String, val large: Boolean)

data class DbxFolder(val name: String, val path: String)

data class DbxFolderContent(val folders: List<DbxFolder>, val photos: List<Photo>)
