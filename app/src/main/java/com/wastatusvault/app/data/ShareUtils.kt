package com.wastatusvault.app.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Share / repost intents, always with a read grant for the receiver app. */
object ShareUtils {

    fun share(context: Context, uri: Uri, mimeType: String) {
        val intent = baseSendIntent(uri, mimeType)
        context.startActivity(Intent.createChooser(intent, "Share status"))
    }

    fun shareMultiple(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            share(context, uris.first(), "*/*")
            return
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share statuses"))
    }

    /**
     * Repost = share straight into WhatsApp. If WhatsApp is missing or
     * refuses the intent, fall back to the normal share sheet.
     */
    fun repost(context: Context, uri: Uri, mimeType: String) {
        val intent = baseSendIntent(uri, mimeType).apply {
            setPackage(StatusFolders.WA_PACKAGE)
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            share(context, uri, mimeType)
        }
    }

    private fun baseSendIntent(uri: Uri, mimeType: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}
