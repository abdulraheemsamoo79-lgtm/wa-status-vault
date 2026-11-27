package com.wastatusvault.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

/**
 * All file access for the app lives here.
 *
 * Reading: only through the Storage Access Framework, from the exact
 * .Statuses folder the user connected once. No direct file paths and no
 * all-files-access permission anywhere.
 *
 * Saving: through MediaStore into Pictures/WAStatusVault and
 * Movies/WAStatusVault, so saved statuses appear in the gallery and no
 * storage permission is ever needed.
 */
class StatusRepository(private val context: Context) {

    // ------------------------------------------------------------------
    // Reading statuses from a connected folder
    // ------------------------------------------------------------------

    /**
     * Folder names that can appear on the path from a nearby grant down
     * to the real .Statuses folder (compared lower-cased).
     */
    private val chainFolderNames = setOf(
        ".statuses", "media", "whatsapp", "whatsapp business",
        "com.whatsapp", "com.whatsapp.w4b", "android"
    )

    /**
     * Forgiving folder resolution: the user may have granted the
     * .Statuses folder itself, or a folder above it (Media, WhatsApp,
     * com.whatsapp, Android/media, even Android). Walk down the known
     * chain — child "WhatsApp"/"WhatsApp Business" -> "Media" ->
     * ".Statuses", or child "Media" -> ".Statuses", or a direct child
     * ".Statuses" — and return the real statuses folder. If no
     * .Statuses folder is found, returns [root] unchanged.
     */
    fun resolveStatusesRoot(root: DocumentFile): DocumentFile {
        if (root.name == ".Statuses") return root
        // Breadth-first descent, following only known chain folders so a
        // grant of a huge tree (e.g. the storage root) stays cheap.
        val queue = ArrayDeque<Pair<DocumentFile, Int>>()
        queue.add(root to 0)
        while (queue.isNotEmpty()) {
            val (dir, depth) = queue.removeFirst()
            if (depth >= 5) continue
            val children = try {
                dir.listFiles()
            } catch (e: Exception) {
                continue
            }
            for (child in children) {
                try {
                    if (!child.isDirectory) continue
                    if (child.name == ".Statuses") return child
                    val lower = child.name?.lowercase(Locale.US)
                    if (lower != null && lower in chainFolderNames) {
                        queue.add(child to depth + 1)
                    }
                } catch (e: Exception) {
                    // One unreadable folder must not break the search.
                    continue
                }
            }
        }
        return root
    }

    /** True when [dir] directly holds at least one image or video file. */
    private fun folderHasMedia(dir: DocumentFile): Boolean {
        val children = try {
            dir.listFiles()
        } catch (e: Exception) {
            return false
        }
        for (child in children) {
            try {
                if (!child.isFile) continue
                val name = child.name ?: continue
                if (name.startsWith(".")) continue
                val mime = child.type ?: mimeFromName(name) ?: continue
                if (mime.startsWith("image") || mime.startsWith("video")) return true
            } catch (e: Exception) {
                continue
            }
        }
        return false
    }

    /**
     * Validates a freshly granted tree: it counts as the statuses folder
     * when it resolves to a folder named ".Statuses", or when the
     * resolved folder directly contains image/video files.
     */
    fun isStatusesFolder(treeUri: Uri): Boolean {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return false
        if (!tree.canRead()) return false
        val resolved = resolveStatusesRoot(tree)
        return resolved.name == ".Statuses" || folderHasMedia(resolved)
    }

    fun listStatuses(treeUri: Uri): List<StatusItem> {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        if (!tree.canRead()) return emptyList()
        val root = resolveStatusesRoot(tree)

        val items = mutableListOf<StatusItem>()
        for (file in root.listFiles()) {
            try {
                if (!file.isFile) continue
                val name = file.name ?: continue
                if (name.startsWith(".")) continue

                val mime = file.type ?: mimeFromName(name) ?: continue
                val isVideo = mime.startsWith("video")
                if (!isVideo && !mime.startsWith("image")) continue

                var durationMs = 0L
                var aspect = if (isVideo) 9f / 16f else 0.8f

                if (isVideo) {
                    readVideoMeta(file.uri)?.let { (duration, ratio) ->
                        durationMs = duration
                        if (ratio > 0f) aspect = ratio
                    }
                } else {
                    readImageAspect(file.uri)?.let { aspect = it }
                }

                items.add(
                    StatusItem(
                        id = file.uri.toString(),
                        uri = file.uri,
                        name = name,
                        mimeType = mime,
                        isVideo = isVideo,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified(),
                        durationMs = durationMs,
                        aspectRatio = aspect.coerceIn(0.45f, 1.8f)
                    )
                )
            } catch (e: Exception) {
                // One unreadable file must never break the whole list.
                continue
            }
        }
        return items.sortedByDescending { it.lastModified }
    }

    private fun readVideoMeta(uri: Uri): Pair<Long, Float>? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toFloatOrNull() ?: 0f
            val height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toFloatOrNull() ?: 0f
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val ratio = when {
                width <= 0f || height <= 0f -> 0f
                rotation == 90 || rotation == 270 -> height / width
                else -> width / height
            }
            duration to ratio
        } catch (e: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Nothing useful to do if release itself fails.
            }
        }
    }

    private fun readImageAspect(uri: Uri): Float? =
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, options)
                if (options.outWidth > 0 && options.outHeight > 0) {
                    options.outWidth.toFloat() / options.outHeight.toFloat()
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }

    private fun mimeFromName(name: String): String? =
        when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            else -> null
        }

    // ------------------------------------------------------------------
    // Saving into the gallery through MediaStore
    // ------------------------------------------------------------------

    /** Copies one status into the gallery. Returns the saved file name. */
    fun saveToGallery(item: StatusItem): String {
        val resolver = context.contentResolver
        val collection = if (item.isVideo) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativePath = if (item.isVideo) "Movies/WAStatusVault" else "Pictures/WAStatusVault"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, item.name)
            put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val savedUri = resolver.insert(collection, values)
            ?: throw IllegalStateException("MediaStore refused the new file")

        try {
            val input = resolver.openInputStream(item.uri)
                ?: throw IllegalStateException("Could not open the status file")
            val output = resolver.openOutputStream(savedUri)
                ?: throw IllegalStateException("Could not open the gallery file")
            input.use { streamIn ->
                output.use { streamOut -> streamIn.copyTo(streamOut) }
            }
            val publish = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(savedUri, publish, null, null)
        } catch (e: Exception) {
            try {
                resolver.delete(savedUri, null, null)
            } catch (ignored: Exception) {
                // Best-effort cleanup of the half-written entry.
            }
            throw e
        }
        return item.name
    }

    // ------------------------------------------------------------------
    // The Saved tab: everything inside our own gallery folders
    // ------------------------------------------------------------------

    fun querySaved(): List<SavedItem> {
        val all = mutableListOf<SavedItem>()
        all += querySavedCollection(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            isVideo = false,
            pathLike = "Pictures/WAStatusVault%"
        )
        all += querySavedCollection(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            isVideo = true,
            pathLike = "Movies/WAStatusVault%"
        )
        return all.sortedByDescending { it.lastModified }
    }

    private fun querySavedCollection(
        collection: Uri,
        isVideo: Boolean,
        pathLike: String
    ): List<SavedItem> {
        val resolver = context.contentResolver
        val projection = mutableListOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT
        )
        if (isVideo) projection.add(MediaStore.Video.Media.DURATION)

        val results = mutableListOf<SavedItem>()
        try {
            resolver.query(
                collection,
                projection.toTypedArray(),
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf(pathLike),
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                val widthCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val durationCol =
                    if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                    val aspect = if (width > 0 && height > 0) {
                        (width.toFloat() / height.toFloat()).coerceIn(0.45f, 1.8f)
                    } else if (isVideo) {
                        9f / 16f
                    } else {
                        0.8f
                    }
                    results.add(
                        SavedItem(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            name = cursor.getString(nameCol) ?: "status",
                            mimeType = cursor.getString(mimeCol)
                                ?: if (isVideo) "video/mp4" else "image/jpeg",
                            isVideo = isVideo,
                            lastModified = cursor.getLong(dateCol) * 1000L,
                            durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L,
                            aspectRatio = aspect
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // A failed query shows an empty Saved tab, never a crash.
            return emptyList()
        }
        return results
    }

    /** Deletes one saved file. Returns true when a row was removed. */
    fun deleteSaved(item: SavedItem): Boolean =
        try {
            context.contentResolver.delete(item.uri, null, null) > 0
        } catch (e: Exception) {
            false
        }
}
