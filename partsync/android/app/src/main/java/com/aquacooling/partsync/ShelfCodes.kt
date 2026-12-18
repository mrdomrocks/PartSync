package com.aquacooling.partsync

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object ShelfCodes {
    private val UUID_PATTERN = Regex(
        "^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
        RegexOption.IGNORE_CASE,
    )

    fun parseScannedItem(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val uri = try {
            val parsed = URI(text)
            if (parsed.isAbsolute) parsed else URI("http://localhost").resolve(text)
        } catch (_: URISyntaxException) {
            return null
        }
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val parts = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
        if (parts.size != 2 && parts.size != 3) return null
        if (parts[0] != "items") return null
        if (parts.size == 3 && parts[2] != "take") return null
        val id = try {
            URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (!UUID_PATTERN.matches(id)) return null
        return id.lowercase()
    }
}
