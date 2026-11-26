package com.wastatusvault.app.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract

/** Package ids and on-device folder locations for both WhatsApp flavours. */
object StatusFolders {
    const val WA_PACKAGE = "com.whatsapp"
    const val WB_PACKAGE = "com.whatsapp.w4b"

    fun packageFor(source: StatusSource): String =
        if (source == StatusSource.WHATSAPP) WA_PACKAGE else WB_PACKAGE

    fun displayName(source: StatusSource): String =
        if (source == StatusSource.WHATSAPP) "WhatsApp" else "WhatsApp Business"

    private fun folderPath(source: StatusSource): String =
        if (source == StatusSource.WHATSAPP) {
            "Android/media/com.whatsapp/WhatsApp/Media/.Statuses"
        } else {
            "Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses"
        }

    /**
     * Tree URI that makes the system folder picker open directly on the
     * right .Statuses folder, so the user only taps "Use this folder".
     */
    fun initialTreeUri(source: StatusSource): Uri {
        val documentId = "primary:${folderPath(source)}"
        return DocumentsContract.buildTreeDocumentUri(
            "com.android.externalstorage.documents",
            documentId
        )
    }
}

fun Context.isPackageInstalled(packageName: String): Boolean =
    try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: Exception) {
        // NameNotFoundException, SecurityException from package-visibility
        // filtering, or anything else: detection is a hint only, it must
        // never crash or block the connect flow.
        false
    }

/**
 * OpenDocumentTree with a starting folder. The plain contract cannot be
 * pre-pointed at a folder, which is the whole point of our connect flow.
 */
class OpenStatusTreeContract : ActivityResultContract<Uri?, Uri?>() {
    override fun createIntent(context: Context, input: Uri?): Intent {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
            if (input != null) {
                putExtra(DocumentsContract.EXTRA_INITIAL_URI, input)
            }
        }
        return intent
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}
