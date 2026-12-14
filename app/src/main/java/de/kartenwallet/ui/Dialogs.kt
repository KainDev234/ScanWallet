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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import de.kartenwallet.barcode.BarcodeRenderer
import de.kartenwallet.barcode.FormatGuide

/**
 * Neue Karte anlegen. Bei gescannten Karten ist der Code fest, nur der Name wird vergeben.
 * Bei manueller Anlage wird die Nummer eingetippt; das Format wird automatisch vorgeschlagen
 * und kann über die Auswahl oder die Legende geändert werden.
 */
@Composable
fun CardEditorDialog(
    initialFormat: String,
    initialContent: String,
    ecLevel: String?,
    codeEditable: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, format: String, content: String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var chosenFormat by rememberSaveable { mutableStateOf(initialFormat) }
    var formatChosenByUser by rememberSaveable { mutableStateOf(!codeEditable) }
    var content by rememberSaveable { mutableStateOf(initialContent) }
    var formatMenu by remember { mutableStateOf(false) }
    var showLegend by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    val code = if (codeEditable) content.trim() else content
    val format = if (formatChosenByUser) chosenFormat else FormatGuide.suggest(code) ?: chosenFormat
    val renderable = remember(format, code, ecLevel) {
        BarcodeRenderer.render(format, code, ecLevel) != null
    }
    val canSave = name.isNotBlank() && renderable

    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (codeEditable) "Karte manuell anlegen" else "Karte gescannt") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name der Karte") },
                    placeholder = { Text("z. B. Bäckerei Müller") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
                Spacer(Modifier.height(12.dp))

                if (codeEditable) {
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Nummer unter dem Code") },
                        isError = content.isNotEmpty() && !renderable,
                        supportingText = if (content.isNotEmpty() && !renderable) {
                            { Text("Passt nicht zum gewählten Format – Ziffern prüfen oder anderes Format wählen") }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Box {
                        OutlinedButton(onClick = { formatMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Format: ${BarcodeRenderer.label(format)}" +
                                    if (!formatChosenByUser && content.isNotBlank()) " (automatisch)" else ""
                            )
                        }
                        DropdownMenu(expanded = formatMenu, onDismissRequest = { formatMenu = false }) {
                            BarcodeRenderer.supportedFormats.forEach { f ->
                                DropdownMenuItem(
                                    text = { Text(BarcodeRenderer.label(f.name)) },
                                    onClick = {
                                        chosenFormat = f.name
                                        formatChosenByUser = true
                                        formatMenu = false
                                    },
                                )
                            }
                        }
                    }
                    FormatGuide.info(format)?.let {
                        Text(
                            it.looks,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    TextButton(onClick = { showLegend = true }) {
                        Text("Welches Format hat meine Karte?")
                    }
                } else {
                    Text(
                        "${BarcodeRenderer.label(format)}: ${BarcodeRenderer.displayText(format, content)}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (renderable) {
                    Spacer(Modifier.height(8.dp))
                    if (codeEditable) {
                        Text(
                            "Vorschau – sollte aussehen wie der Code auf deiner Karte:",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    WhiteCodeBox(format, code, ecLevel, max2DWidth = 160.dp)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = { onSave(name, format, code) }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        },
    )

    if (showLegend) {
        FormatLegendDialog(
            onDismiss = { showLegend = false },
            onPick = {
                chosenFormat = it
                formatChosenByUser = true
                showLegend = false
            },
        )
    }
}

@Composable
private fun WhiteCodeBox(format: String, content: String, ecLevel: String?, max2DWidth: androidx.compose.ui.unit.Dp) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.padding(14.dp), contentAlignment = Alignment.Center) {
            BarcodeImage(format, content, ecLevel, max2DWidth = max2DWidth)
        }
    }
}

/**
 * Legende aller Formate mit Musterbild, Aussehen und typischem Einsatz.
 * Antippen eines Eintrags übernimmt das Format.
 */
@Composable
fun FormatLegendDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Welches Format?") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(
                        "Vergleiche den Code auf deiner Karte mit den Mustern und tippe den passenden an.\n\n" +
                            "Faustregel: Strichcode mit genau 13 Ziffern → EAN-13. " +
                            "Anderer Strichcode → Code 128. Quadratischer Code → QR-Code.\n" +
                            "Am zuverlässigsten ist Scannen – dann erkennt die App das Format selbst.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                items(FormatGuide.all, key = { it.format }) { info ->
                    HorizontalDivider()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(info.format) }
                            .padding(vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                BarcodeRenderer.label(info.format),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        WhiteCodeBox(info.format, info.sample, null, max2DWidth = 96.dp)
                        Spacer(Modifier.height(6.dp))
                        Text("Aussehen: ${info.looks}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Üblich bei: ${info.usedFor}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Schließen") }
        },
    )
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name) }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        },
    )
}
