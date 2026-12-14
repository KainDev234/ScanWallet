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

package de.kartenwallet

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import de.kartenwallet.ui.CardDetailScreen
import de.kartenwallet.ui.CardEditorDialog
import de.kartenwallet.ui.CardListScreen
import de.kartenwallet.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KartenWalletTheme {
                WalletApp()
            }
        }
    }
}

/** Ergebnis eines Scans bzw. Ausgangswerte für den Anlegen-Dialog. */
private data class NewCardDraft(
    val format: String,
    val content: String,
    val ecLevel: String?,
    val scanned: Boolean,
)

@Composable
private fun WalletApp(vm: WalletViewModel = viewModel()) {
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var draft by remember { mutableStateOf<NewCardDraft?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents
        val format = result.formatName
        if (contents != null && format != null) {
            draft = NewCardDraft(format, contents, result.errorCorrectionLevel, scanned = true)
        }
    }

    fun startScan() {
        val options = ScanOptions()
            .setPrompt("Barcode oder QR-Code der Karte in den Rahmen halten")
            .setBeepEnabled(false)
            .setOrientationLocked(false)
            .addExtra("RETURN_CODABAR_START_END", true)
        scanLauncher.launch(options)
    }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            snackbar.showSnackbar(it)
            vm.message = null
        }
    }

    BackHandler(enabled = showSettings || detailId != null) {
        if (showSettings) showSettings = false else detailId = null
    }

    Box(Modifier.fillMaxSize()) {
        val openCard = detailId?.let { vm.card(it) }
        when {
            showSettings -> SettingsScreen(vm = vm, onBack = { showSettings = false })
            openCard != null -> CardDetailScreen(
                card = openCard,
                maxBrightness = vm.maxBrightness,
                onBack = { detailId = null },
                onRename = { vm.renameCard(openCard.id, it) },
                onDelete = {
                    vm.deleteCard(openCard.id)
                    detailId = null
                },
            )
            else -> CardListScreen(
                vm = vm,
                onOpen = { detailId = it },
                onScan = ::startScan,
                onManual = { draft = NewCardDraft("QR_CODE", "", null, scanned = false) },
                onSettings = { showSettings = true },
            )
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 80.dp),
        )
    }

    draft?.let { d ->
        CardEditorDialog(
            initialFormat = d.format,
            initialContent = d.content,
            ecLevel = d.ecLevel,
            codeEditable = !d.scanned,
            onDismiss = { draft = null },
            onSave = { name, format, content ->
                vm.addCard(name, format, content, if (d.scanned) d.ecLevel else null)
                draft = null
            },
        )
    }
}

@Composable
private fun KartenWalletTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
