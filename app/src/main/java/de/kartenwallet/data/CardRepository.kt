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

package de.kartenwallet.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.IOException

sealed interface StorageLocation {
    /** Privater App-Speicher (wird bei Deinstallation gelöscht). */
    data object Internal : StorageLocation

    /** Vom Nutzer gewählter Ordner (Storage Access Framework). */
    data class Folder(val treeUri: Uri) : StorageLocation
}

/**
 * Liest und schreibt alle Karten als eine JSON-Datei am gewählten Ablageort.
 * Kein Netzwerk, keine Datenbank – eine lesbare Datei, die man selbst sichern kann.
 */
class CardRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val resolver get() = context.contentResolver
    private val internalFile get() = File(context.filesDir, FILE_NAME)

    val location: StorageLocation
        get() = prefs.getString(KEY_TREE_URI, null)
            ?.let { StorageLocation.Folder(Uri.parse(it)) }
            ?: StorageLocation.Internal

    var maxBrightness: Boolean
        get() = prefs.getBoolean(KEY_BRIGHTNESS, true)
        set(value) = prefs.edit().putBoolean(KEY_BRIGHTNESS, value).apply()

    fun describe(loc: StorageLocation): String = when (loc) {
        StorageLocation.Internal -> "App-intern: ${internalFile.absolutePath}"
        is StorageLocation.Folder -> {
            val docId = runCatching { DocumentsContract.getTreeDocumentId(loc.treeUri) }.getOrNull()
            if (docId == null) {
                loc.treeUri.toString()
            } else {
                val volume = docId.substringBefore(':')
                val path = docId.substringAfter(':', "")
                val volName = if (volume == "primary") "Interner Speicher" else "Speicher $volume"
                listOf(volName, path, FILE_NAME).filter { it.isNotEmpty() }.joinToString("/")
            }
        }
    }

    @Throws(IOException::class)
    fun exists(loc: StorageLocation): Boolean = when (loc) {
        StorageLocation.Internal -> internalFile.exists()
        is StorageLocation.Folder -> guard { folder(loc).findFile(FILE_NAME) != null }
    }

    @Throws(IOException::class)
    fun load(loc: StorageLocation = location): List<LoyaltyCard> {
        val text = when (loc) {
            StorageLocation.Internal ->
                if (internalFile.exists()) internalFile.readText(Charsets.UTF_8) else ""
            is StorageLocation.Folder -> guard {
                val file = folder(loc).findFile(FILE_NAME) ?: return@guard ""
                resolver.openInputStream(file.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: throw IOException("Datei nicht lesbar")
            }
        }
        return try {
            CardCodec.decode(text)
        } catch (e: Exception) {
            throw IOException("Kartendatei ist beschädigt: ${e.message}", e)
        }
    }

    @Throws(IOException::class)
    fun save(cards: List<LoyaltyCard>, loc: StorageLocation = location) {
        val bytes = CardCodec.encode(cards).toByteArray(Charsets.UTF_8)
        when (loc) {
            StorageLocation.Internal -> {
                val tmp = File(context.filesDir, "$FILE_NAME.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(internalFile)) throw IOException("Datei konnte nicht ersetzt werden")
            }
            is StorageLocation.Folder -> guard {
                val dir = folder(loc)
                val file = dir.findFile(FILE_NAME)
                    ?: dir.createFile("application/octet-stream", FILE_NAME)
                    ?: throw IOException("Datei konnte im Ordner nicht angelegt werden")
                val out = runCatching { resolver.openOutputStream(file.uri, "wt") }.getOrNull()
                    ?: resolver.openOutputStream(file.uri, "w")
                    ?: throw IOException("Datei nicht beschreibbar")
                out.use { it.write(bytes) }
            }
        }
    }

    /** Wechselt den Ablageort (Daten müssen vorher dort liegen) und gibt alte Ordnerrechte frei. */
    fun switchTo(target: StorageLocation) {
        val old = location
        prefs.edit().apply {
            if (target is StorageLocation.Folder) putString(KEY_TREE_URI, target.treeUri.toString())
            else remove(KEY_TREE_URI)
        }.apply()
        if (old is StorageLocation.Folder && old != target) releasePermission(old)
    }

    fun takePermission(loc: StorageLocation.Folder) {
        resolver.takePersistableUriPermission(
            loc.treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
    }

    fun releasePermission(loc: StorageLocation.Folder) {
        runCatching {
            resolver.releasePersistableUriPermission(
                loc.treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
    }

    private fun folder(loc: StorageLocation.Folder): DocumentFile {
        val dir = DocumentFile.fromTreeUri(context, loc.treeUri)
        if (dir == null || !dir.exists() || !dir.isDirectory) {
            throw IOException("Ordner nicht gefunden")
        }
        if (!dir.canWrite()) throw IOException("Keine Schreibrechte für den Ordner")
        return dir
    }

    private inline fun <T> guard(block: () -> T): T = try {
        block()
    } catch (e: SecurityException) {
        throw IOException("Kein Zugriff mehr auf den Ordner – bitte neu wählen", e)
    } catch (e: IllegalArgumentException) {
        throw IOException("Ordner nicht erreichbar", e)
    }

    companion object {
        const val FILE_NAME = "kundenkarten.json"
        private const val KEY_TREE_URI = "storage_tree_uri"
        private const val KEY_BRIGHTNESS = "max_brightness"
    }
}
