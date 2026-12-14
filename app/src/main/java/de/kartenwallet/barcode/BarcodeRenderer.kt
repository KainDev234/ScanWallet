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

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.nio.charset.StandardCharsets

/** Ein erzeugter Code: 1 Pixel pro Modul, ohne Ruhezone (die liefert die Oberfläche). */
class RenderedCode(val matrix: BitMatrix, val is2D: Boolean) {
    val aspectRatio: Float get() = matrix.width.toFloat() / matrix.height.toFloat()

    fun toBitmap(): Bitmap {
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                pixels[row + x] = if (matrix[x, y]) BLACK else WHITE
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private companion object {
        const val BLACK = 0xFF000000.toInt()
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}

object BarcodeRenderer {

    /** Formate, die zxing auch erzeugen kann (Reihenfolge = Auswahlliste bei manueller Eingabe). */
    val supportedFormats: List<BarcodeFormat> = listOf(
        BarcodeFormat.QR_CODE,
        BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E,
        BarcodeFormat.CODE_128,
        BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93,
        BarcodeFormat.CODABAR,
        BarcodeFormat.ITF,
        BarcodeFormat.PDF_417,
        BarcodeFormat.DATA_MATRIX,
        BarcodeFormat.AZTEC,
    )

    private val twoD = setOf(
        BarcodeFormat.QR_CODE, BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC, BarcodeFormat.PDF_417
    )

    fun label(format: String): String = when (format) {
        "QR_CODE" -> "QR-Code"
        "EAN_13" -> "EAN-13"
        "EAN_8" -> "EAN-8"
        "UPC_A" -> "UPC-A"
        "UPC_E" -> "UPC-E"
        "CODE_128" -> "Code 128"
        "CODE_39" -> "Code 39"
        "CODE_93" -> "Code 93"
        "CODABAR" -> "Codabar"
        "ITF" -> "ITF (2 of 5)"
        "PDF_417" -> "PDF417"
        "DATA_MATRIX" -> "Data Matrix"
        "AZTEC" -> "Aztec"
        else -> format
    }

    /** Text, der unter dem Code steht (bei Codabar ohne die Start-/Stoppzeichen). */
    fun displayText(format: String, content: String): String {
        if (format == "CODABAR" && content.length >= 2) {
            val guards = "ABCDTNE*"
            if (content.first().uppercaseChar() in guards && content.last().uppercaseChar() in guards) {
                return content.substring(1, content.length - 1)
            }
        }
        return content
    }

    /** Erzeugt den Code im Originalformat, oder null, wenn Inhalt und Format nicht zusammenpassen. */
    fun render(format: String, content: String, ecLevel: String? = null): RenderedCode? {
        val bf = runCatching { BarcodeFormat.valueOf(format) }.getOrNull() ?: return null
        if (content.isEmpty()) return null

        val hints = mutableMapOf<EncodeHintType, Any>(EncodeHintType.MARGIN to 0)
        if (!StandardCharsets.ISO_8859_1.newEncoder().canEncode(content)) {
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
        }
        if (bf == BarcodeFormat.QR_CODE && ecLevel != null) {
            runCatching { ErrorCorrectionLevel.valueOf(ecLevel) }.getOrNull()
                ?.let { hints[EncodeHintType.ERROR_CORRECTION] = it }
        }

        return try {
            val matrix = MultiFormatWriter().encode(content, bf, 0, 0, hints)
            RenderedCode(matrix, bf in twoD)
        } catch (e: Exception) {
            null
        }
    }
}
