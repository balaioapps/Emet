package com.example.domain

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Locale

internal object NetworkSecurityValidator {

    private val blockedHostNames = setOf(
        "localhost",
        "localhost.localdomain",
        "ip6-localhost",
        "ip6-loopback",
        "metadata",
        "metadata.google.internal",
        "metadata.goog"
    )

    fun validateHttpsUrl(urlString: String, resolveDns: Boolean = true): URL {
        val trimmed = urlString.trim()
        require(trimmed.isNotEmpty()) { "URL vazia ou inválida." }

        val uri = try {
            URI(trimmed)
        } catch (e: Exception) {
            throw IllegalArgumentException("URL malformada: ${e.message}", e)
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        require(scheme == "https") {
            "Protocolo inseguro ou não suportado: apenas HTTPS é permitido."
        }
        require(uri.rawUserInfo.isNullOrEmpty()) {
            "Credenciais embutidas na URL não são permitidas."
        }

        val host = uri.host?.trim()?.lowercase(Locale.ROOT)
            ?: throw IllegalArgumentException("Host ausente na URL.")
        require(isSafeHostName(host)) {
            "Destino de rede local ou restrito bloqueado por segurança."
        }

        if (resolveDns) {
            val addresses = try {
                InetAddress.getAllByName(host)
            } catch (e: Exception) {
                throw IllegalArgumentException("Não foi possível resolver o host '$host'.", e)
            }
            require(addresses.isNotEmpty()) { "Host sem endereço IP válido." }
            for (addr in addresses) {
                require(isPublicRoutableAddress(addr)) {
                    "Endereço de rede privada ou reservada bloqueado por segurança."
                }
            }
        }

        return uri.toURL()
    }

    fun resolveSafeRedirectUrl(baseUrl: URL, location: String, resolveDns: Boolean = true): URL {
        val resolved = try {
            baseUrl.toURI().resolve(location.trim()).toString()
        } catch (e: Exception) {
            throw IllegalArgumentException("Destino de redirecionamento inválido.", e)
        }
        return validateHttpsUrl(resolved, resolveDns = resolveDns)
    }

    internal fun isSafeHostName(rawHost: String): Boolean {
        val host = rawHost.trim().trim('[', ']').lowercase(Locale.ROOT)
        if (host.isEmpty()) return false
        if (host in blockedHostNames || host.endsWith(".localhost") || host.endsWith(".local")) {
            return false
        }
        // Reject explicit IP literals pointing to private, loopback, link-local, or unspecified ranges
        if (isIpLiteral(host)) {
            val addr = try {
                InetAddress.getByName(host)
            } catch (_: Exception) {
                return false
            }
            if (!isPublicRoutableAddress(addr)) return false
        }
        return true
    }

    private fun isIpLiteral(host: String): Boolean {
        if (host.contains(':')) return true
        val parts = host.split('.')
        return parts.size == 4 && parts.all { part ->
            part.isNotEmpty() && part.all { it.isDigit() }
        }
    }

    internal fun isPublicRoutableAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        val bytes = address.address
        when (address) {
            is Inet4Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // 0.0.0.0/8 ("this" network)
                if (b0 == 0) return false
                // 100.64.0.0/10 (Carrier-Grade NAT)
                if (b0 == 100 && b1 in 64..127) return false
                // 192.0.0.0/24 & 192.0.2.0/24
                if (b0 == 192 && b1 == 0) return false
                // 198.18.0.0/15 (benchmarking)
                if (b0 == 198 && (b1 == 18 || b1 == 19)) return false
                // 240.0.0.0/4 (reserved / broadcast)
                if (b0 >= 240) return false
            }
            is Inet6Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                // Unique Local Addresses fc00::/7
                if ((b0 and 0xFE) == 0xFC) return false
                // IPv4-mapped IPv6 ::ffff:a.b.c.d
                val isV4Mapped = (0 until 10).all { bytes[it].toInt() == 0 } &&
                    (bytes[10].toInt() and 0xFF) == 0xFF &&
                    (bytes[11].toInt() and 0xFF) == 0xFF
                if (isV4Mapped) {
                    val v4 = InetAddress.getByAddress(bytes.copyOfRange(12, 16))
                    return isPublicRoutableAddress(v4)
                }
            }
        }
        return true
    }
}
