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

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.kartenwallet.data.CardRepository
import de.kartenwallet.data.LoyaltyCard
import de.kartenwallet.data.StorageLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class WalletViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = CardRepository(app)
    private val lock = Mutex()

    var cards by mutableStateOf(emptyList<LoyaltyCard>())
        private set
    var loading by mutableStateOf(true)
        private set

    /** Gesetzt, wenn der Ablageort nicht gelesen werden konnte. Dann wird nichts gespeichert. */
    var loadError by mutableStateOf<String?>(null)
        private set
    var storageDescription by mutableStateOf("")
        private set
    var usesFolder by mutableStateOf(false)
        private set
    var maxBrightness by mutableStateOf(repo.maxBrightness)
        private set

    /** Ziel-Ablageort, an dem schon eine Kartendatei liegt – Nutzer muss entscheiden. */
    var pendingSwitch by mutableStateOf<StorageLocation?>(null)
        private set

    /** Kurzmeldung für die Snackbar. */
    var message by mutableStateOf<String?>(null)

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            lock.withLock { loadFromCurrent() }
        }
    }

    private suspend fun loadFromCurrent() {
        loading = true
        val loc = repo.location
        updateLocationInfo(loc)
        try {
            cards = sorted(withContext(Dispatchers.IO) { repo.load(loc) })
            loadError = null
        } catch (e: Exception) {
            cards = emptyList()
            loadError = e.message ?: "Unbekannter Fehler"
        }
        loading = false
    }

    private fun updateLocationInfo(loc: StorageLocation) {
        storageDescription = repo.describe(loc)
        usesFolder = loc is StorageLocation.Folder
    }

    fun card(id: String): LoyaltyCard? = cards.firstOrNull { it.id == id }

    fun addCard(name: String, format: String, content: String, ecLevel: String?) =
        mutate { it + LoyaltyCard(name = name.trim(), format = format, content = content, ecLevel = ecLevel) }

    fun renameCard(id: String, name: String) =
        mutate { list -> list.map { if (it.id == id) it.copy(name = name.trim()) else it } }

    fun deleteCard(id: String) = mutate { list -> list.filterNot { it.id == id } }

    private fun mutate(transform: (List<LoyaltyCard>) -> List<LoyaltyCard>) {
        viewModelScope.launch {
            lock.withLock {
                if (loadError != null) {
                    message = "Ablageort nicht erreichbar – nichts gespeichert"
                    return@withLock
                }
                val updated = sorted(transform(cards))
                try {
                    withContext(Dispatchers.IO) { repo.save(updated) }
                    cards = updated
                } catch (e: Exception) {
                    message = "Speichern fehlgeschlagen: ${e.message}"
                }
            }
        }
    }

    fun changeMaxBrightness(enabled: Boolean) {
        repo.maxBrightness = enabled
        maxBrightness = enabled
    }

    /**
     * Neuen Ablageort wählen. Liegt dort noch keine Kartendatei, werden die aktuellen Karten
     * dorthin geschrieben. Liegt schon eine dort, fragt die Oberfläche nach (siehe [confirmSwitch]).
     */
    fun requestSwitch(target: StorageLocation) {
        viewModelScope.launch {
            lock.withLock {
                if (target == repo.location) return@withLock
                try {
                    if (target is StorageLocation.Folder) repo.takePermission(target)
                    val exists = withContext(Dispatchers.IO) { repo.exists(target) }
                    if (exists) {
                        pendingSwitch = target
                    } else {
                        withContext(Dispatchers.IO) { repo.save(cards, target) }
                        repo.switchTo(target)
                        loadFromCurrent()
                        message = "Karten nach ${repo.describe(target)} übertragen"
                    }
                } catch (e: Exception) {
                    if (target is StorageLocation.Folder) repo.releasePermission(target)
                    message = "Ablageort nicht nutzbar: ${e.message}"
                }
            }
        }
    }

    /** @param merge true = aktuelle Karten mit den dort vorhandenen zusammenführen, false = nur die dortigen nutzen */
    fun confirmSwitch(merge: Boolean) {
        val target = pendingSwitch ?: return
        pendingSwitch = null
        viewModelScope.launch {
            lock.withLock {
                try {
                    if (merge) {
                        val existing = withContext(Dispatchers.IO) { repo.load(target) }
                        val ids = existing.map { it.id }.toSet()
                        val merged = existing + cards.filterNot { it.id in ids }
                        withContext(Dispatchers.IO) { repo.save(merged, target) }
                    }
                    repo.switchTo(target)
                    loadFromCurrent()
                    message = "Ablageort gewechselt"
                } catch (e: Exception) {
                    if (target is StorageLocation.Folder) repo.releasePermission(target)
                    message = "Wechsel fehlgeschlagen: ${e.message}"
                }
            }
        }
    }

    fun cancelSwitch() {
        val target = pendingSwitch ?: return
        pendingSwitch = null
        if (target is StorageLocation.Folder && target != repo.location) repo.releasePermission(target)
    }

    private fun sorted(list: List<LoyaltyCard>) =
        list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}
