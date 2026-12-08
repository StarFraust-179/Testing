package com.example.security

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.model.PrivacySecurityConfig
import java.io.ByteArrayInputStream

object PrivacySecurityShield {

    private val blockedTrackerSuffixes = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "googletagmanager.com",
        "facebook.net",
        "connect.facebook.net",
        "scorecardresearch.com",
        "adnxs.com",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "pubmatic.com",
        "rubiconproject.com",
        "adsrvr.org",
        "quantserve.com",
        "mixpanel.com",
        "hotjar.com",
        "amplitude.com",
        "branch.io",
        "adjust.com",
        "appsflyer.com",
        "sentry.io",
        "fullstory.com",
        "clarity.ms"
    )

    private val emailRegex = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val tokenParamRegex = Regex("(?i)(token|auth|session|cookie|key|secret|password)=[^&\\s]+")

    fun shouldBlockRequest(url: String?, config: PrivacySecurityConfig): String? {
        if (!config.trackerBlockerEnabled || url.isNullOrBlank()) return null
        if (url.startsWith("file:///android_asset/") || url.startsWith("data:")) return null
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return null
        return blockedTrackerSuffixes.firstOrNull { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
    }

    fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        200,
        "Blocked by GamePilot Privacy Max",
        mapOf("X-GamePilot-Shield" to "Blocked"),
        ByteArrayInputStream(ByteArray(0))
    )

    fun enforceHttpsIfNeeded(url: String, config: PrivacySecurityConfig): String {
        val trimmed = url.trim()
        if (!config.httpsOnlyUpgrade) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return "https://" + trimmed.substring(7)
        }
        return trimmed
    }

    fun isSafeNavigationScheme(url: String): Boolean {
        val lower = url.lowercase()
        return lower.startsWith("https://") ||
            lower.startsWith("http://") ||
            lower.startsWith("file:///android_asset/")
    }

    fun sanitizeUrlForAi(url: String, config: PrivacySecurityConfig): String {
        if (!config.redactAiPayloads) return url
        if (url.startsWith("file:///")) return url
        return runCatching {
            val parsed = Uri.parse(url)
            val scheme = parsed.scheme ?: "https"
            val host = parsed.host ?: return@runCatching url
            val path = parsed.path.orEmpty()
            "$scheme://$host$path"
        }.getOrDefault(url.substringBefore("?").substringBefore("#"))
    }

    fun redactSensitiveText(raw: String, config: PrivacySecurityConfig): String {
        if (!config.redactAiPayloads) return raw
        return raw
            .replace(emailRegex, "[REDACTED_EMAIL]")
            .replace(tokenParamRegex, "$1=[REDACTED]")
    }
}
