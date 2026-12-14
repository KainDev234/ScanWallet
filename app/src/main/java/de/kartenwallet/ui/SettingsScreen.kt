/*
 * ScanWallet – Kundenkarten-Wallet für Android
 * Copyright (C) 2026 Kaindev234
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <https://www.gnu.org/licenses/>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package de.kartenwallet.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.kartenwallet.WalletViewModel
import de.kartenwallet.data.CardRepository
import de.kartenwallet.data.StorageLocation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: WalletViewModel, onBack: () -> Unit) {
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.requestSwitch(StorageLocation.Folder(uri))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text("Ablageort der Karten", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(vm.storageDescription, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Alle Karten liegen in einer Datei „${CardRepository.FILE_NAME}“. " +
                    "Nichts verlässt das Gerät; die App hat keinen Internetzugriff.\n\n" +
                    "App-intern: privat, wird aber beim Deinstallieren gelöscht.\n" +
                    "Eigener Ordner (z. B. Documents/Kundenkarten): bleibt erhalten, " +
                    "lässt sich selbst sichern oder auf ein neues Gerät kopieren.\n\n" +
                    "Beim Wechsel werden die aktuellen Karten in den neuen Ordner übertragen. " +
                    "Liegt dort schon eine Kartendatei, wirst du gefragt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Row {
                Button(onClick = { pickFolder.launch(null) }) { Text("Ordner wählen …") }
                if (vm.usesFolder) {
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = { vm.requestSwitch(StorageLocation.Internal) }) {
                        Text("App-intern")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Volle Helligkeit", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Beim Anzeigen einer Karte die Bildschirmhelligkeit maximieren – " +
                            "hilft Kassenscannern.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = vm.maxBrightness, onCheckedChange = vm::changeMaxBrightness)
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(Modifier.height(16.dp))
            AboutSection()
        }
    }

    if (vm.pendingSwitch != null) {
        AlertDialog(
            onDismissRequest = vm::cancelSwitch,
            title = { Text("Kartendatei vorhanden") },
            text = {
                Text(
                    "Im gewählten Ablageort liegt bereits eine „${CardRepository.FILE_NAME}“.\n\n" +
                        "Zusammenführen: deine aktuellen Karten werden ergänzt.\n" +
                        "Nur vorhandene: die dortigen Karten werden geladen, die bisherige Datei " +
                        "bleibt unverändert am alten Ort liegen.",
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmSwitch(merge = true) }) { Text("Zusammenführen") }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { vm.confirmSwitch(merge = false) }) { Text("Nur vorhandene") }
                    TextButton(onClick = vm::cancelSwitch) { Text("Abbrechen") }
                }
            },
        )
    }
}
