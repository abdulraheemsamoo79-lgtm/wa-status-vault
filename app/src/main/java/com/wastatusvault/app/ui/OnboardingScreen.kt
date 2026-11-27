package com.wastatusvault.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wastatusvault.app.data.StatusFolders
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.data.isPackageInstalled
import com.wastatusvault.app.ui.theme.VaultGreen
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultSurface
import com.wastatusvault.app.ui.theme.VaultSurfaceVariant
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary

/**
 * First-run connect screen. Three numbered steps, then one connect card
 * per WhatsApp flavour. Each card opens the system folder picker already
 * pointing at the right .Statuses folder.
 */
@Composable
fun OnboardingScreen(
    vm: AppViewModel,
    onConnectClick: (StatusSource) -> Unit
) {
    val waConnected by vm.waConnected.collectAsState()
    val wbConnected by vm.wbConnected.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Save statuses before they disappear",
            style = MaterialTheme.typography.headlineSmall,
            color = VaultTextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "WhatsApp deletes every status after 24 hours. Connect the status folder once, then save any photo or video status into your gallery with one tap.",
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextMuted
        )

        Spacer(Modifier.height(20.dp))
        SectionHeader(title = "How it works")
        Spacer(Modifier.height(10.dp))
        VaultCard {
            Column(modifier = Modifier.padding(16.dp)) {
                StepRow(number = 1, text = "View a status in WhatsApp, like you normally do.")
                Spacer(Modifier.height(12.dp))
                StepRow(number = 2, text = "Connect the status folder below. It is a one-time step.")
                Spacer(Modifier.height(12.dp))
                StepRow(number = 3, text = "Open this app and tap Save on any status you want to keep.")
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader(title = "Connect a folder")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "When the folder picker opens, simply tap \"Use this folder\".",
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextMuted
        )
        Spacer(Modifier.height(10.dp))

        ConnectCard(
            source = StatusSource.WHATSAPP,
            connected = waConnected,
            onConnectClick = onConnectClick
        )
        Spacer(Modifier.height(12.dp))
        ConnectCard(
            source = StatusSource.BUSINESS,
            connected = wbConnected,
            optional = true,
            onConnectClick = onConnectClick
        )

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = VaultTextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Statuses are read only from folders you connect. Nothing is uploaded.",
                style = MaterialTheme.typography.bodySmall,
                color = VaultTextMuted
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StepRow(number: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(VaultSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = VaultGreenBright
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = VaultTextPrimary
        )
    }
}

@Composable
fun ConnectCard(
    source: StatusSource,
    connected: Boolean,
    onConnectClick: (StatusSource) -> Unit,
    optional: Boolean = false,
    onDisconnect: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val installed = context.isPackageInstalled(StatusFolders.packageFor(source))
    val appName = StatusFolders.displayName(source)

    VaultCard {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(VaultSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = VaultGreenBright,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (optional) "$appName (optional)" else appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary
                )
                Text(
                    text = when {
                        connected -> "Status folder connected."
                        !installed -> "Could not detect $appName — tap Connect and pick the folder if it exists."
                        else -> "Status folder not connected yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextMuted
                )
            }
            when {
                connected -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = VaultGreenBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelMedium,
                            color = VaultGreenBright
                        )
                    }
                    if (onDisconnect != null) {
                        TextButton(onClick = onDisconnect) {
                            Text(text = "Disconnect", color = VaultTextMuted)
                        }
                    }
                }
                else -> {
                    // Never dead-end on the install check: it is only a
                    // hint. Even when detection fails (dual apps, mod
                    // variants, visibility quirks) the .Statuses folder
                    // may still exist, so Connect always opens the picker.
                    PrimaryButton(
                        text = "Connect",
                        onClick = { onConnectClick(source) }
                    )
                }
            }
        }
    }
}

/**
 * Pre-picker guide, shown before every SAF launch (onboarding connect
 * cards and the Tools reconnect entries). Some phones open the picker
 * at the storage root instead of the Statuses folder, so the user gets
 * the tap-by-tap path before the picker appears.
 */
@Composable
fun PickerGuideDialog(
    source: StatusSource,
    onOpenPicker: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = VaultSurface,
        title = {
            Text(
                text = "One quick step",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )
        },
        text = {
            Text(
                text = "The folder picker will open. If it does not open on the " +
                    "Statuses folder, tap your way in: " +
                    StatusFolders.pickerPathText(source) +
                    " — then tap USE THIS FOLDER.",
                style = MaterialTheme.typography.bodyMedium,
                color = VaultTextMuted
            )
        },
        confirmButton = {
            PrimaryButton(text = "Open picker", onClick = onOpenPicker)
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(text = "Cancel", color = VaultTextMuted)
            }
        }
    )
}
