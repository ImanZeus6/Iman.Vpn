package com.iman.vpn.core

import android.util.Base64
import java.net.URI
import java.util.UUID

object LinkParser {
    private val supported = setOf("vless", "vmess", "trojan", "ss", "socks", "http")

    fun parseInput(input: String, source: String = "Manual"): List<ProxyProfile> {
        val result = LinkedHashMap<String, ProxyProfile>()
        val candidates = input.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
        for (line in candidates) {
            val expanded = decodeSubscriptionIfNeeded(line)
            expanded.lineSequence().map { it.trim() }.filter { it.contains("://") }.forEach { raw ->
                parseUri(raw, source)?.let { result.putIfAbsent(it.uri, it) }
            }
        }
        return result.values.toList()
    }

    private fun decodeSubscriptionIfNeeded(line: String): String {
        if (line.contains("://")) return line
        val decoded = try { String(Base64.decode(normalizeBase64(line), Base64.DEFAULT), Charsets.UTF_8) } catch (_: Exception) { return line }
        return if (decoded.contains("://")) decoded else line
    }

    private fun normalizeBase64(value: String): String {
        val cleaned = value.filterNot { it.isWhitespace() || it == '-' || it == '_' }
        return cleaned + "=".repeat((4 - cleaned.length % 4) % 4)
    }

    private fun parseUri(raw: String, source: String): ProxyProfile? {
        val scheme = raw.substringBefore("://", "").lowercase()
        if (scheme !in supported) return null
        if (raw.length > 16_384) return null
        val name = try {
            val fragment = URI(raw).rawFragment
            fragment?.let { java.net.URLDecoder.decode(it, "UTF-8") }?.take(64)
        } catch (_: Exception) { null }
        return ProxyProfile(UUID.nameUUIDFromBytes(raw.toByteArray()).toString(), raw, name ?: "$scheme server", scheme.uppercase(), source)
    }
}
