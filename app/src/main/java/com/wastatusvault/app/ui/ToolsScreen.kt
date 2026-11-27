package com.wastatusvault.app.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wastatusvault.app.data.StatusSource
import com.wastatusvault.app.ui.theme.VaultBorder
import com.wastatusvault.app.ui.theme.VaultError
import com.wastatusvault.app.ui.theme.VaultGreenBright
import com.wastatusvault.app.ui.theme.VaultTextMuted
import com.wastatusvault.app.ui.theme.VaultTextPrimary

@Composable
fun ToolsScreen(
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
        SectionHeader(title = "Tools")
        Spacer(Modifier.height(12.dp))
        DirectChatCard(vm = vm)

        Spacer(Modifier.height(20.dp))
        SectionHeader(title = "Connections", caption = "Reconnect a folder if statuses stop appearing")
        Spacer(Modifier.height(10.dp))
        ConnectCard(
            source = StatusSource.WHATSAPP,
            connected = waConnected,
            onConnectClick = onConnectClick,
            onDisconnect = { vm.disconnect(StatusSource.WHATSAPP) }
        )
        Spacer(Modifier.height(12.dp))
        ConnectCard(
            source = StatusSource.BUSINESS,
            connected = wbConnected,
            optional = true,
            onConnectClick = onConnectClick,
            onDisconnect = { vm.disconnect(StatusSource.BUSINESS) }
        )

        Spacer(Modifier.height(20.dp))
        SectionHeader(title = "About")
        Spacer(Modifier.height(10.dp))
        VaultCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = VaultGreenBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "WA Status Vault",
                            style = MaterialTheme.typography.titleMedium,
                            color = VaultTextPrimary
                        )
                        Text(
                            text = "Version 1.0.2",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextMuted
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Save photo and video statuses from WhatsApp and WhatsApp Business into your gallery before they disappear after 24 hours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextMuted
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Statuses are read only from folders you connect. Nothing is uploaded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextMuted
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DirectChatCard(vm: AppViewModel) {
    val context = LocalContext.current
    var number by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    VaultCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = null,
                    tint = VaultGreenBright,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Direct Chat",
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary
                    )
                    Text(
                        text = "Message a number without saving it as a contact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = number,
                onValueChange = {
                    number = it
                    error = null
                },
                label = { Text("Phone number with country code") },
                placeholder = { Text("e.g. 923001234567") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultGreenBright,
                    unfocusedBorderColor = VaultBorder,
                    focusedLabelColor = VaultGreenBright,
                    unfocusedLabelColor = VaultTextMuted,
                    cursorColor = VaultGreenBright
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultError
                )
            }
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = "Open in WhatsApp",
                onClick = {
                    val digits = number.filter { it.isDigit() }
                    when {
                        digits.isEmpty() -> error = "Enter a phone number first."
                        digits.length < 7 -> error = "That number looks too short. Include the country code."
                        else -> {
                            try {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://wa.me/$digits")
                                )
                                context.startActivity(intent)
                            } catch (e: ActivityNotFoundException) {
                                vm.postMessage("No app found to open the chat link.")
                            } catch (e: Exception) {
                                vm.postMessage("Could not open WhatsApp chat.")
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
