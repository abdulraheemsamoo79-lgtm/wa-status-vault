package com.wastatusvault.app.data

import android.net.Uri

/** Which WhatsApp app a status folder belongs to. */
enum class StatusSource { WHATSAPP, BUSINESS }

/** One status file seen inside a connected .Statuses folder. */
data class StatusItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val durationMs: Long = 0L,
    val aspectRatio: Float = 0.75f
)

/** One file the user has already saved into the app's gallery folders. */
data class SavedItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val isVideo: Boolean,
    val lastModified: Long = 0L,
    val durationMs: Long = 0L,
    val aspectRatio: Float = 0.75f
)

/** Lets the preview screen treat a saved item like a status item. */
fun SavedItem.toStatusItem(): StatusItem = StatusItem(
    id = uri.toString(),
    uri = uri,
    name = name,
    mimeType = mimeType,
    isVideo = isVideo,
    lastModified = lastModified,
    durationMs = durationMs,
    aspectRatio = aspectRatio
)
