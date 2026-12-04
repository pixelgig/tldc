package com.tldc.owner.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.tldc.owner.BuildConfig
import com.tldc.owner.data.Money
import java.io.File
import java.time.Instant

@Composable
fun MoreScreen(
    vm: OwnerViewModel,
    data: UIData,
    online: Boolean,
    username: String,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val meta = data.meta
    val shop = data.local.shop
    var showServer by remember { mutableStateOf(false) }
    var server by remember { mutableStateOf(vm.debugServer()) }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Column {
                Text("More", style = MaterialTheme.typography.headlineMedium)
                Text("Register status, shop details and data export", style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
            }
        }

        item {
            SectionCard(title = "Register status") {
                Column {
                    KeyValueRow("Signed in as", username)
                    KeyValueRow("Connection", if (online) "Server reachable" else "Offline — saved copy", valueColor = if (online) Brand.Success else Brand.Amber)
                    KeyValueRow(
                        "Last confirmed",
                        if (meta.lastConfirmedAt > 0) {
                            Money.formatDateTime(Instant.ofEpochMilli(meta.lastConfirmedAt).toString())
                        } else "Not synced yet"
                    )
                    KeyValueRow("Business date", Money.formatBusinessDate(meta.businessDate.ifBlank { Money.businessDateNow() }))
                    KeyValueRow("Revision", meta.revision.toString())
                    if (data.pending != null) {
                        KeyValueRow("Pending change", "Waiting for server", valueColor = Brand.Amber)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.refresh() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Brand.Ocean)
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refresh now")
                        }
                        OutlinedButton(
                            onClick = {
                                vm.exportJson { result ->
                                    result.onSuccess { json ->
                                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("TLDC export", json))
                                        runCatching { shareExport(context, json) }
                                            .onFailure { vm.notify("Export copied to the clipboard instead.") }
                                        vm.notify("Export prepared and copied to the clipboard.")
                                    }.onFailure { vm.notify(vm.friendly(it)) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export")
                        }
                    }
                }
            }
        }

        if (data.pending != null) {
            item {
                SectionCard(title = "Pending change") {
                    Column {
                        Text(
                            "A change is saved on this phone and is waiting for the server. Retrying reuses the same operation ID, so it cannot be applied twice.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.Amber
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { vm.retryPending() }) { Text("Retry") }
                            TextButton(onClick = { vm.discardPending() }) { Text("Discard") }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Shop") {
                Column {
                    KeyValueRow("Name", shop?.name ?: "The Loyal Dryclean")
                    KeyValueRow("Phone", shop?.phone ?: "+91 92668 35243")
                    if (!shop?.address.isNullOrBlank()) KeyValueRow("Address", shop?.address ?: "")
                    if (!shop?.hours.isNullOrBlank()) KeyValueRow("Hours", shop?.hours ?: "")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "These details come from the server and are read-only here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted
                    )
                }
            }
        }

        item {
            SectionCard(title = "Privacy & storage") {
                Column {
                    Text(
                        "Orders, customers and payments are stored encrypted by Android on this phone. Logging out removes the local copy and the session token from the Keystore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Customer records and exports must not be committed to Git or shared outside the shop.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.Muted
                    )
                }
            }
        }

        if (BuildConfig.DEBUG) {
            item {
                SectionCard(title = "Test server (debug)") {
                    Column {
                        Text(
                            "This build points at ${vm.debugServer()}. Use the isolated register for testing; production is the default for release builds.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Brand.Muted
                        )
                        Spacer(Modifier.height(8.dp))
                        if (!showServer) {
                            TextButton(onClick = { showServer = true }) { Text("Change test server") }
                        } else {
                            OutlinedTextField(
                                value = server,
                                onValueChange = { server = it },
                                label = { Text("Server URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    vm.setDebugServer(server)
                                    server = vm.debugServer()
                                    showServer = false
                                }) { Text("Save") }
                                TextButton(onClick = {
                                    vm.setDebugServer(null)
                                    server = vm.debugServer()
                                    showServer = false
                                }) { Text("Use production") }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard {
                InfoRow(
                    icon = Icons.Default.Info,
                    title = "TLDC Owner ${BuildConfig.VERSION_NAME}",
                    body = if (BuildConfig.DEBUG) {
                        "Debug build · version code ${BuildConfig.VERSION_CODE} · trial only. Release signing is required before daily use."
                    } else {
                        "Version code ${BuildConfig.VERSION_CODE}"
                    }
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sign out and clear this phone", color = Brand.Danger)
            }
        }

        item {
            Text(
                "Writes require server confirmation. Cached records stay readable offline and are clearly marked as the last confirmed copy.",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.Muted
            )
        }
    }
}

private fun shareExport(context: Context, json: String) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, "tldc-cache-${System.currentTimeMillis()}.json")
    file.writeText(json)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "TLDC register export")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export TLDC records"))
}
