package com.wastatusvault.app.data

import android.content.Context
import android.net.Uri

/** Small persisted state: connected folder URIs + names of saved statuses. */
class VaultPrefs(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun treeUri(source: StatusSource): Uri? =
        prefs.getString(keyFor(source), null)?.let { Uri.parse(it) }

    fun setTreeUri(source: StatusSource, uri: Uri?) {
        prefs.edit().apply {
            if (uri == null) remove(keyFor(source)) else putString(keyFor(source), uri.toString())
        }.apply()
    }

    /** File names the user has saved, used for the "Saved" tick on cards. */
    fun savedNames(): Set<String> =
        prefs.getStringSet(KEY_SAVED_NAMES, emptySet()) ?: emptySet()

    fun addSavedName(name: String) {
        val updated = savedNames().toMutableSet()
        updated.add(name)
        prefs.edit().putStringSet(KEY_SAVED_NAMES, updated).apply()
    }

    private fun keyFor(source: StatusSource): String =
        if (source == StatusSource.WHATSAPP) KEY_WA_TREE else KEY_WB_TREE

    private companion object {
        const val PREFS_NAME = "vault_prefs"
        const val KEY_WA_TREE = "wa_tree_uri"
        const val KEY_WB_TREE = "wb_tree_uri"
        const val KEY_SAVED_NAMES = "saved_names"
    }
}
