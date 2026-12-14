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

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SOURCE_URL = "https://github.com/Kaindev234/ScanWallet"

private val libraries = listOf(
    "ZXing (Barcode-Erkennung und -Erzeugung)" to "Apache License 2.0",
    "zxing-android-embedded (Kamera-Scanner)" to "Apache License 2.0",
    "AndroidX / Jetpack Compose" to "Apache License 2.0",
)

/** „Über ScanWallet“: Version, GPL-Hinweis, Lizenztext, Quellcode-Link, verwendete Bibliotheken. */
@Composable
fun AboutSection() {
    val context = LocalContext.current
    var showLicense by rememberSaveable { mutableStateOf(false) }
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }

    Column {
        Text("Über ScanWallet", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text("Version $version", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Copyright © 2026 Kaindev234\n\n" +
                "ScanWallet ist freie Software: Du darfst sie unter den Bedingungen der " +
                "GNU General Public License, Version 3 oder neuer, nutzen, verändern und weitergeben. " +
                "Veränderte Versionen müssen ebenfalls mit Quellcode unter dieser Lizenz weitergegeben werden.\n\n" +
                "Die App wird ohne jede Gewährleistung bereitgestellt.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row {
            OutlinedButton(onClick = { showLicense = true }) { Text("Lizenztext") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = {
                // Öffnet den Browser – die App selbst hat kein Internetrecht.
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(context, SOURCE_URL, Toast.LENGTH_LONG).show()
                }
            }) { Text("Quellcode") }
        }
        Spacer(Modifier.height(16.dp))
        Text("Verwendete Bibliotheken", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        libraries.forEach { (name, license) ->
            Text(
                "• $name – $license",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showLicense) {
        val text = remember {
            runCatching {
                context.assets.open("LICENSE.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrElse { "Lizenztext nicht gefunden. Siehe https://www.gnu.org/licenses/gpl-3.0.html" }
        }
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("GNU GPL, Version 3") },
            text = {
                SelectionContainer {
                    Text(
                        text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text("Schließen") }
            },
        )
    }
}
