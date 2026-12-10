package com.lollifin.app.util

import java.net.URI

object NetworkUtils {

    /**
     * Determina si una URL apunta a una dirección de red local o privada (LAN).
     * Por ejemplo: localhost, 127.0.0.1, 192.168.x.x, 10.x.x.x, 172.16-31.x.x, *.local.
     */
    fun isLocalOrPrivateAddress(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val uri = URI(url)
            val host = uri.host?.lowercase() ?: return false
            host == "localhost" ||
                    host == "127.0.0.1" ||
                    host.startsWith("192.168.") ||
                    host.startsWith("10.") ||
                    host.endsWith(".local") ||
                    Regex("^172\\.(1[6-9]|2[0-9]|3[0-1])\\.").containsMatchIn(host)
        } catch (e: Exception) {
            false
        }
    }
}

