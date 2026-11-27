package com.wastatusvault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wastatusvault.app.data.OpenStatusTreeContract
import com.wastatusvault.app.data.StatusFolders
import com.wastatusvault.app.data.StatusItem
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.data.toStatusItem
import com.wastatusvault.app.ui.AppViewModel
import com.wastatusvault.app.ui.OnboardingScreen
import com.wastatusvault.app.ui.PickerGuideDialog
import com.wastatusvault.app.ui.PreviewScreen
import com.wastatusvault.app.ui.SavedScreen
import com.wastatusvault.app.ui.StatusesScreen
import com.wastatusvault.app.ui.ToolsScreen
import com.wastatusvault.app.ui.VaultBottomBar
import com.wastatusvault.app.ui.VaultTab
import com.wastatusvault.app.ui.theme.VaultBackground
import com.wastatusvault.app.ui.theme.VaultGreen
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary
import com.wastatusvault.app.ui.theme.WAStatusVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WAStatusVaultTheme {
                VaultApp()
            }
        }
    }
}

private data class PreviewState(
    val items: List<StatusItem>,
    val index: Int,
    val savedMode: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultApp() {
    val vm: AppViewModel = viewModel()
    val context = LocalContext.current

    var tab by rememberSaveable { mutableStateOf(VaultTab.STATUSES) }
    var preview by remember { mutableStateOf<PreviewState?>(null) }

    val waConnected by vm.waConnected.collectAsState()
    val wbConnected by vm.wbConnected.collectAsState()
    val savedNames by vm.savedNames.collectAsState()
    val savedItems by vm.savedItems.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(tab) {
        when (tab) {
            VaultTab.STATUSES -> vm.refreshStatuses()
            VaultTab.SAVED -> vm.refreshSaved()
            VaultTab.TOOLS -> Unit
        }
    }

    // One SAF launcher per WhatsApp flavour.
    val waLauncher = rememberLauncherForActivityResult(OpenStatusTreeContract()) { uri ->
        if (uri != null) vm.onTreeGranted(StatusSource.WHATSAPP, uri)
    }
    val wbLauncher = rememberLauncherForActivityResult(OpenStatusTreeContract()) { uri ->
        if (uri != null) vm.onTreeGranted(StatusSource.BUSINESS, uri)
    }

    // Tapping Connect first shows a short guide: some phones open the
    // picker at the storage root instead of the Statuses folder, so the
    // user needs the tap-by-tap path before the picker appears.
    var guideSource by remember { mutableStateOf<StatusSource?>(null) }

    val launchPicker: (StatusSource) -> Unit = { source ->
        // Always open the picker. The install check is only a hint for the
        // onboarding subtitle — gating the launch on it dead-ended users
        // whenever package detection failed (Android 11+ visibility).
        val launcher = if (source == StatusSource.WHATSAPP) waLauncher else wbLauncher
        try {
            launcher.launch(StatusFolders.initialTreeUri(source))
        } catch (e: Exception) {
            vm.postMessage("Could not open the folder picker. Please try again.")
        }
    }

    val onConnectClick: (StatusSource) -> Unit = { source -> guideSource = source }

    BackHandler(enabled = preview != null) { preview = null }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = VaultBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VaultGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "WA Status Vault",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.4).sp
                                    ),
                                    color = VaultTextPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (waConnected || wbConnected) {
                                                    VaultGreenBright
                                                } else {
                                                    VaultTextMuted
                                                }
                                            )
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (waConnected || wbConnected) {
                                            "Connected"
                                        } else {
                                            "Not connected"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (waConnected || wbConnected) {
                                            VaultGreenBright
                                        } else {
                                            VaultTextMuted
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VaultBackground,
                        titleContentColor = VaultTextPrimary
                    )
                )
            },
            bottomBar = {
                VaultBottomBar(
                    tab = tab,
                    onTabChange = { tab = it }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 10 })
                            .togetherWith(
                                fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -it / 12 }
                            )
                    },
                    label = "tabContent"
                ) { currentTab ->
                    when (currentTab) {
                        VaultTab.STATUSES -> {
                            if (!waConnected && !wbConnected) {
                                OnboardingScreen(vm = vm, onConnectClick = onConnectClick)
                            } else {
                                StatusesScreen(
                                    vm = vm,
                                    onConnectClick = onConnectClick,
                                    onOpenPreview = { items, index ->
                                        preview = PreviewState(items, index, savedMode = false)
                                    }
                                )
                            }
                        }
                        VaultTab.SAVED -> SavedScreen(
                            vm = vm,
                            onOpenPreview = { items, index ->
                                preview = PreviewState(items, index, savedMode = true)
                            }
                        )
                        VaultTab.TOOLS -> ToolsScreen(vm = vm, onConnectClick = onConnectClick)
                    }
                }
            }
        }

        val pendingGuide = guideSource
        if (pendingGuide != null) {
            PickerGuideDialog(
                source = pendingGuide,
                onOpenPicker = {
                    guideSource = null
                    launchPicker(pendingGuide)
                },
                onCancel = { guideSource = null }
            )
        }

        val currentPreview = preview
        if (currentPreview != null && currentPreview.items.isNotEmpty()) {
            PreviewScreen(
                items = currentPreview.items,
                initialIndex = currentPreview.index,
                savedNames = savedNames,
                savedMode = currentPreview.savedMode,
                onClose = { preview = null },
                onSave = { item -> vm.save(item) },
                onDelete = { item ->
                    val match = savedItems.firstOrNull { it.uri == item.uri }
                    if (match != null) {
                        vm.deleteSaved(listOf(match))
                    } else {
                        vm.postMessage("Could not find that saved item.")
                    }
                    preview = null
                }
            )
        }
    }
}
