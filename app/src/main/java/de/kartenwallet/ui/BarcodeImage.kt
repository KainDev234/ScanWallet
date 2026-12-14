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

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.kartenwallet.barcode.BarcodeRenderer

/**
 * Zeichnet den Code pixelgenau (ohne Glättung), damit Kassenscanner ihn sicher lesen.
 * Muss auf weißem Untergrund mit etwas Rand (Ruhezone) liegen.
 */
@Composable
fun BarcodeImage(
    format: String,
    content: String,
    ecLevel: String?,
    modifier: Modifier = Modifier,
    max2DWidth: Dp = 420.dp,
) {
    val rendered = remember(format, content, ecLevel) { BarcodeRenderer.render(format, content, ecLevel) }
    if (rendered == null) {
        Text(
            "Dieser Inhalt lässt sich als ${BarcodeRenderer.label(format)} nicht darstellen.",
            color = MaterialTheme.colorScheme.error,
            modifier = modifier,
        )
        return
    }
    val bitmap = remember(rendered) { rendered.toBitmap().asImageBitmap() }

    if (rendered.is2D) {
        Image(
            bitmap = bitmap,
            contentDescription = BarcodeRenderer.label(format),
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = modifier
                .widthIn(max = max2DWidth)
                .fillMaxWidth()
                .aspectRatio(rendered.aspectRatio),
        )
    } else {
        // Strichcode: Matrix ist 1 Pixel hoch und wird in die Breite/Höhe gezogen
        Image(
            bitmap = bitmap,
            contentDescription = BarcodeRenderer.label(format),
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.None,
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(2.6f),
        )
    }
}
