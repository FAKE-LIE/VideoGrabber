package com.videograbber.app.data

import com.videograbber.app.domain.model.PlatformCookieSite
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/**
 * Parses and formats user-provided platform Cookie request headers.
 *
 * The raw value is never logged. The same parsed representation is used by
 * local validation, save-button state and the domain-scoped yt-dlp cookie file.
 */
internal object PlatformCookieHeader {

    fun normalize(raw: String): String {
        var compact = raw
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\t", " ")
            .trim()
        if (compact.startsWith("Cookie:", ignoreCase = true)) {
            compact = compact.substringAfter(':').trim()
        }
        return compact
    }

    fun parse(raw: String): List<Pair<String, String>>? {
        val normalized = normalize(raw)
        if (normalized.isBlank()) return null

        val pairs = mutableListOf<Pair<String, String>>()
        for (segment in normalized.split(';')) {
            val part = segment.trim()
            if (part.isEmpty()) continue
            val separator = part.indexOf('=')
            if (separator <= 0) return null
            val name = part.substring(0, separator).trim()
            if (name.isEmpty()) return null
            pairs.add(name to part.substring(separator + 1).trim())
        }
        return pairs.takeIf { it.isNotEmpty() }
    }

    fun isValidCookie(raw: String): Boolean = parse(raw) != null

    fun fingerprint(raw: String): String? {
        val pairs = parse(raw) ?: return null
        val canonical = pairs.joinToString(";") { (name, value) -> "$name=$value" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
    }

    /**
     * Builds a Netscape cookie file restricted to the platform's official
     * domains. yt-dlp uses the domain, secure flag and path fields itself, so
     * these Cookies cannot be sent to a lookalike host or a plain HTTP URL.
     */
    fun toNetscape(site: PlatformCookieSite, raw: String): String? {
        val pairs = parse(raw) ?: return null
        val output = StringBuilder("# Netscape HTTP Cookie File\n")
        for (domain in site.cookieDomains) {
            val domainField = ".$domain"
            for ((name, value) in pairs) {
                output.append(domainField)
                    .append("\tTRUE\t/\tTRUE\t0\t")
                    .append(name)
                    .append('\t')
                    .append(value)
                    .append('\n')
            }
        }
        return output.toString()
    }

    /**
     * Preserves the existing GitHub/browser Cookie file while appending the
     * selected platform's domain-scoped entries. Appending last lets the
     * platform-specific values take precedence when a name is duplicated.
     */
    fun mergeNetscape(
        globalCookieFile: ByteArray?,
        site: PlatformCookieSite?,
        platformCookieHeader: String?,
    ): ByteArray? {
        val platformBytes = if (site != null && !platformCookieHeader.isNullOrBlank()) {
            toNetscape(site, platformCookieHeader)?.toByteArray(Charsets.UTF_8)
        } else {
            null
        }

        val global = globalCookieFile?.takeIf { it.isNotEmpty() }
        if (platformBytes == null) return global
        if (global == null) return platformBytes

        return ByteArrayOutputStream().use { output ->
            output.write(global)
            if (global.last() != '\n'.code.toByte()) {
                output.write('\n'.code)
            }
            output.write(platformBytes)
            output.toByteArray()
        }
    }
}
