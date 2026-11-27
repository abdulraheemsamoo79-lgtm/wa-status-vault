package com.wastatusvault.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wastatusvault.app.data.SavedItem
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.data.StatusRepository
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.data.VaultPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = StatusRepository(application)
    private val prefs = VaultPrefs(application)

    private val _waConnected = MutableStateFlow(prefs.treeUri(StatusSource.WHATSAPP) != null)
    val waConnected: StateFlow<Boolean> = _waConnected.asStateFlow()

    private val _wbConnected = MutableStateFlow(prefs.treeUri(StatusSource.BUSINESS) != null)
    val wbConnected: StateFlow<Boolean> = _wbConnected.asStateFlow()

    private val _source = MutableStateFlow(StatusSource.WHATSAPP)
    val source: StateFlow<StatusSource> = _source.asStateFlow()

    private val _statuses = MutableStateFlow<List<StatusItem>>(emptyList())
    val statuses: StateFlow<List<StatusItem>> = _statuses.asStateFlow()

    private val _savedItems = MutableStateFlow<List<SavedItem>>(emptyList())
    val savedItems: StateFlow<List<SavedItem>> = _savedItems.asStateFlow()

    private val _savedNames = MutableStateFlow(prefs.savedNames())
    val savedNames: StateFlow<Set<String>> = _savedNames.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    init {
        refreshStatuses()
        refreshSaved()
    }

    fun postMessage(text: String) {
        messageChannel.trySend(text)
    }

    fun isConnected(source: StatusSource): Boolean =
        if (source == StatusSource.WHATSAPP) _waConnected.value else _wbConnected.value

    // ------------------------------------------------------------------
    // Connecting folders (SAF)
    // ------------------------------------------------------------------

    fun onTreeGranted(source: StatusSource, uri: Uri) {
        val app = getApplication<Application>()
        try {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
            postMessage("Permission was not saved. Please connect the folder again.")
            return
        }
        // Wrong-folder guard: only mark the source connected when the
        // grant really is (or contains) the WhatsApp Statuses folder.
        viewModelScope.launch {
            val valid = withContext(Dispatchers.IO) { repo.isStatusesFolder(uri) }
            if (!valid) {
                try {
                    app.contentResolver.releasePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    // Best-effort release; nothing was saved either way.
                }
                postMessage(
                    "That folder is not the WhatsApp Statuses folder. " +
                        "Tap Connect again and choose the .Statuses folder."
                )
                return@launch
            }
            prefs.setTreeUri(source, uri)
            if (source == StatusSource.WHATSAPP) {
                _waConnected.value = true
            } else {
                _wbConnected.value = true
            }
            _source.value = source
            postMessage(
                "${if (source == StatusSource.WHATSAPP) "WhatsApp" else "WhatsApp Business"} connected."
            )
            refreshStatuses()
        }
    }

    fun disconnect(source: StatusSource) {
        val app = getApplication<Application>()
        val existing = prefs.treeUri(source)
        if (existing != null) {
            try {
                app.contentResolver.releasePersistableUriPermission(
                    existing,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Releasing is best-effort; forgetting the URI is what matters.
            }
        }
        prefs.setTreeUri(source, null)
        if (source == StatusSource.WHATSAPP) _waConnected.value = false else _wbConnected.value = false
        if (_source.value == source) _statuses.value = emptyList()
        postMessage("Folder disconnected.")
    }

    // ------------------------------------------------------------------
    // Statuses
    // ------------------------------------------------------------------

    fun selectSource(source: StatusSource) {
        if (_source.value == source) return
        _source.value = source
        refreshStatuses()
    }

    fun refreshStatuses() {
        val current = _source.value
        val treeUri = prefs.treeUri(current)
        if (treeUri == null) {
            _statuses.value = emptyList()
            return
        }
        viewModelScope.launch {
            _loading.value = true
            try {
                val list = withContext(Dispatchers.IO) { repo.listStatuses(treeUri) }
                // Guard against the user switching source mid-load.
                if (_source.value == current) _statuses.value = list
            } catch (e: Exception) {
                postMessage("Could not read the status folder. Try reconnecting it from the Tools tab.")
            } finally {
                _loading.value = false
            }
        }
    }

    // ------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------

    fun save(item: StatusItem) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repo.saveToGallery(item) }
                prefs.addSavedName(item.name)
                _savedNames.value = prefs.savedNames()
                postMessage("Saved to gallery.")
                refreshSaved()
            } catch (e: Exception) {
                postMessage("Could not save this status. Please try again.")
            }
        }
    }

    fun saveSelected(items: List<StatusItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            var saved = 0
            var failed = 0
            for (item in items) {
                try {
                    withContext(Dispatchers.IO) { repo.saveToGallery(item) }
                    prefs.addSavedName(item.name)
                    saved++
                } catch (e: Exception) {
                    failed++
                }
            }
            _savedNames.value = prefs.savedNames()
            refreshSaved()
            postMessage(
                when {
                    failed == 0 -> "Saved $saved ${if (saved == 1) "status" else "statuses"} to gallery."
                    saved == 0 -> "Could not save the selected statuses. Please try again."
                    else -> "Saved $saved, but $failed could not be saved."
                }
            )
        }
    }

    // ------------------------------------------------------------------
    // Saved tab
    // ------------------------------------------------------------------

    fun refreshSaved() {
        viewModelScope.launch {
            try {
                _savedItems.value = withContext(Dispatchers.IO) { repo.querySaved() }
            } catch (e: Exception) {
                _savedItems.value = emptyList()
            }
        }
    }

    fun deleteSaved(items: List<SavedItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            var deleted = 0
            for (item in items) {
                val ok = withContext(Dispatchers.IO) { repo.deleteSaved(item) }
                if (ok) deleted++
            }
            refreshSaved()
            postMessage(
                if (deleted == items.size) {
                    "Deleted $deleted ${if (deleted == 1) "item" else "items"}."
                } else {
                    "Deleted $deleted of ${items.size} items."
                }
            )
        }
    }
}
