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

package de.kartenwallet.barcode

/** Laienverständliche Erklärung eines Code-Formats, mit Beispielinhalt für ein Musterbild. */
data class FormatInfo(
    val format: String,
    val looks: String,
    val usedFor: String,
    val sample: String,
)

object FormatGuide {

    val all: List<FormatInfo> = listOf(
        FormatInfo(
            "QR_CODE",
            looks = "Quadrat aus kleinen Kästchen mit drei großen Eck-Markierungen.",
            usedFor = "Viele neuere Kundenkarten, Karten aus Apps, Coupons. Kann Ziffern, Buchstaben und Links enthalten.",
            sample = "Kundenkarte 12345",
        ),
        FormatInfo(
            "EAN_13",
            looks = "Strichcode, darunter genau 13 Ziffern (oft als 1 + 6 + 6 gruppiert).",
            usedFor = "Der Standard-Strichcode in Europa – auf fast allen Produkten und auf vielen Kundenkarten von Supermärkten und Drogerien. Die letzte Ziffer ist eine Prüfziffer.",
            sample = "4006381333931",
        ),
        FormatInfo(
            "EAN_8",
            looks = "Kurzer Strichcode mit genau 8 Ziffern.",
            usedFor = "Kleine Verpackungen. Auf Kundenkarten selten.",
            sample = "96385074",
        ),
        FormatInfo(
            "UPC_A",
            looks = "Strichcode mit genau 12 Ziffern.",
            usedFor = "Amerikanisches Gegenstück zu EAN-13. In Europa selten.",
            sample = "036000291452",
        ),
        FormatInfo(
            "UPC_E",
            looks = "Sehr kurzer Strichcode mit 8 Ziffern, beginnt meist mit 0.",
            usedFor = "Verkürzter UPC für kleine Produkte (USA). Auf Karten kaum zu finden.",
            sample = "01234565",
        ),
        FormatInfo(
            "CODE_128",
            looks = "Strichcode beliebiger Länge, darunter Ziffern und/oder Buchstaben.",
            usedFor = "Sehr häufig bei Kunden-, Mitglieds- und Bonuskarten mit langen Nummern, außerdem auf Paketaufklebern. Gute Wahl, wenn die Nummer nicht 8 oder 13 Ziffern hat.",
            sample = "KD-2024-0815",
        ),
        FormatInfo(
            "CODE_39",
            looks = "Breiter, eher langer Strichcode; nur Großbuchstaben, Ziffern und wenige Zeichen (- . $ / + %). Oft mit * am Anfang und Ende.",
            usedFor = "Ältere Systeme: Bibliotheksausweise, Mitarbeiter- und Vereinsausweise.",
            sample = "ABC-123",
        ),
        FormatInfo(
            "CODE_93",
            looks = "Kompaktere Variante von Code 39.",
            usedFor = "Selten; vereinzelt bei Ausweisen und in der Logistik.",
            sample = "ABC123",
        ),
        FormatInfo(
            "CODABAR",
            looks = "Strichcode aus Ziffern, oft mit den Buchstaben A, B, C oder D am Anfang und Ende.",
            usedFor = "Alte Bibliotheksausweise, Fotolabore, Blutspendedienste.",
            sample = "A40156B",
        ),
        FormatInfo(
            "ITF",
            looks = "Strichcode nur aus Ziffern, immer gerade Anzahl, oft mit dickem Rahmen.",
            usedFor = "Versandkartons und Lager. Auf Kundenkarten sehr selten.",
            sample = "12345670",
        ),
        FormatInfo(
            "PDF_417",
            looks = "Flaches Rechteck aus vielen gestapelten Strichcode-Zeilen.",
            usedFor = "Bordkarten, Ausweise, manche Fahrkarten. Kann viel Text speichern.",
            sample = "Kundenkarte 12345",
        ),
        FormatInfo(
            "DATA_MATRIX",
            looks = "Kleines Quadrat aus Punkten mit durchgehendem L-förmigem Rand an zwei Seiten.",
            usedFor = "Briefmarken (Internetmarke), Medikamente, Industrie. Selten auf Kundenkarten.",
            sample = "Kundenkarte 12345",
        ),
        FormatInfo(
            "AZTEC",
            looks = "Quadrat mit einer Zielscheibe (ineinanderliegende Quadrate) in der Mitte.",
            usedFor = "Bahn- und Flugtickets (z. B. Online-Tickets der Bahn).",
            sample = "Kundenkarte 12345",
        ),
    )

    fun info(format: String): FormatInfo? = all.firstOrNull { it.format == format }

    /**
     * Schlägt anhand der eingetippten Nummer ein Format vor:
     * 13/8/12 Ziffern mit gültiger Prüfziffer → EAN-13/EAN-8/UPC-A,
     * sonst kurze Texte → Code 128, lange oder Sonderzeichen → QR-Code.
     */
    fun suggest(content: String): String? {
        val c = content.trim()
        if (c.isEmpty()) return null
        if (c.all { it.isDigit() }) {
            when (c.length) {
                13 -> if (gtinValid(c)) return "EAN_13"
                8 -> if (gtinValid(c)) return "EAN_8"
                12 -> if (gtinValid(c)) return "UPC_A"
            }
        }
        val printableAscii = c.all { it.code in 32..126 }
        return if (printableAscii && c.length <= 40) "CODE_128" else "QR_CODE"
    }

    /** Prüfziffer nach GS1 (EAN/UPC): von rechts abwechselnd Gewicht 1 und 3. */
    fun gtinValid(digits: String): Boolean {
        if (digits.length < 2 || !digits.all { it.isDigit() }) return false
        val body = digits.dropLast(1)
        var sum = 0
        body.reversed().forEachIndexed { i, ch -> sum += (ch - '0') * if (i % 2 == 0) 3 else 1 }
        return (10 - sum % 10) % 10 == digits.last() - '0'
    }
}
