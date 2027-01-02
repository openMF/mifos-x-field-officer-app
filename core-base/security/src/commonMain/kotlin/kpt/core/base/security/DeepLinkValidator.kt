/*
 * Copyright 2025 Mifos Initiative
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * See https://github.com/openMF/kmp-project-template/blob/main/LICENSE
 */
package kpt.core.base.security

import co.touchlab.kermit.Logger

private const val MAX_URI_LENGTH = 2048
private const val FIRST_PRINTABLE = 0x21
private const val DELETE = 0x7F
private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
private val HOST = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*$")
private val PORT = Regex("^[0-9]{1,5}$")
private val WEB_SCHEMES = setOf("http", "https")

/**
 * Decides whether an inbound deep link may be routed. **Deny by default**: a link is accepted only when
 * its scheme is in [allowedSchemes] and, for `http`/`https` links (App Links, Universal Links), its host
 * is in [allowedHosts]. With the defaults nothing is accepted, which is right for an app that ships no
 * deep links.
 *
 * Before KMPPT-105 an empty host list meant "every host", `https` was allowed by default, and the URI was
 * cut apart by hand, so `https://trusted.example@evil.example/` was read as host `trusted.example`.
 * The parse is now strict and refuses anything ambiguous instead of guessing:
 * - user info (`user@host`), percent-encoded or non-ASCII hosts, and IP literals;
 * - whitespace, control characters and backslashes anywhere in the link;
 * - a port that is not a number, and links longer than 2048 characters.
 *
 * A host entry is an exact name (`example.com`) or `*.example.com`, which matches subdomains of
 * `example.com` but not `example.com` itself. Matching ignores case.
 *
 * For a custom scheme (`myapp://focus`) the host is the app's own route name, so any host passes once
 * the scheme is allowed; the router still decides what each route means.
 *
 * @param allowedSchemes schemes accepted, lower case (`myapp`, `https`).
 * @param allowedHosts hosts accepted for `http`/`https` links.
 */
class DeepLinkValidator(
    allowedSchemes: Set<String> = emptySet(),
    allowedHosts: Set<String> = emptySet(),
) {
    private val schemes = allowedSchemes.map { it.lowercase() }.toSet()
    private val hosts = allowedHosts.map { it.lowercase() }.toSet()

    /**
     * True when [uri] may be routed. A rejected link is logged with the REASON only: the link itself can
     * carry tokens or personal data, so it is never written to the log.
     */
    fun isValid(uri: String): Boolean {
        val reason = rejection(uri) ?: return true
        Logger.w(tag = "DeepLinkValidator") { "Rejected deep link: $reason" }
        return false
    }

    /** Why [uri] is refused, or null when it is accepted. */
    fun rejection(uri: String): String? {
        val structural = structuralProblem(uri)
        val scheme = SCHEME.find(uri)?.groupValues?.get(1)?.lowercase()
        return when {
            structural != null -> structural
            scheme == null -> "no scheme"
            scheme !in schemes -> "scheme not allowed"
            else -> authorityProblem(scheme, uri.substring(scheme.length + 1))
        }
    }

    private fun structuralProblem(uri: String): String? = when {
        uri.isEmpty() -> "empty"
        uri.length > MAX_URI_LENGTH -> "longer than $MAX_URI_LENGTH characters"
        uri.any { it.code < FIRST_PRINTABLE || it.code == DELETE || it.code > DELETE } ->
            "whitespace, control or non-ASCII character"
        '\\' in uri -> "backslash"
        else -> null
    }

    private fun authorityProblem(scheme: String, rest: String): String? {
        val web = scheme in WEB_SCHEMES
        if (!rest.startsWith("//")) return if (web) "no host" else null
        val authority = rest.substring(2).takeWhile { it != '/' && it != '?' && it != '#' }
        val host = authority.substringBeforeLast(':', authority).lowercase()
        val port = if (authority.contains(':')) authority.substringAfterLast(':') else null
        return when {
            '@' in authority -> "user info in the authority"
            '%' in authority -> "percent-encoded authority"
            port != null && !PORT.matches(port) -> "invalid port"
            web -> webHostProblem(host)
            else -> null
        }
    }

    private fun webHostProblem(host: String): String? = when {
        host.isEmpty() -> "no host"
        !HOST.matches(host) -> "host is not a plain DNS name"
        !hostAllowed(host) -> "host not allowed"
        else -> null
    }

    private fun hostAllowed(host: String): Boolean = hosts.any { entry ->
        if (entry.startsWith("*.")) host.endsWith(entry.substring(1)) else host == entry
    }
}
