package com.videograbber.app.data.update

import java.security.MessageDigest

object AppUpdateSignerComparison {
    fun digestSet(certificates: List<ByteArray>): Set<String>? {
        if (certificates.isEmpty()) return null
        return certificates.map { certificate ->
            MessageDigest.getInstance("SHA-256")
                .digest(certificate)
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    fun matches(current: Set<String>?, candidate: Set<String>?): Boolean =
        current != null &&
            candidate != null &&
            current.isNotEmpty() &&
            candidate.isNotEmpty() &&
            current == candidate
}
