package de.kartenwallet.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Eine Kundenkarte.
 * [format] ist der Name eines com.google.zxing.BarcodeFormat (z. B. "EAN_13", "QR_CODE").
 * [content] ist der exakt gescannte Inhalt, [ecLevel] die Fehlerkorrektur bei QR-Codes (L/M/Q/H).
 */
data class LoyaltyCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val format: String,
    val content: String,
    val ecLevel: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("format", format)
        put("content", content)
        if (ecLevel != null) put("ecLevel", ecLevel)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject) = LoyaltyCard(
            id = o.getString("id"),
            name = o.getString("name"),
            format = o.getString("format"),
            content = o.getString("content"),
            ecLevel = if (o.has("ecLevel") && !o.isNull("ecLevel")) o.getString("ecLevel") else null,
            createdAt = o.optLong("createdAt", 0L),
        )
    }
}

object CardCodec {
    private const val VERSION = 1

    fun encode(cards: List<LoyaltyCard>): String =
        JSONObject()
            .put("version", VERSION)
            .put("cards", JSONArray().apply { cards.forEach { put(it.toJson()) } })
            .toString(2)

    fun decode(text: String): List<LoyaltyCard> {
        if (text.isBlank()) return emptyList()
        val arr = JSONObject(text).optJSONArray("cards") ?: return emptyList()
        return (0 until arr.length()).map { LoyaltyCard.fromJson(arr.getJSONObject(it)) }
    }
}
