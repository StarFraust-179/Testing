package com.example.security

import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.model.PendingSiteCaution
import com.example.model.PrivacySecurityConfig
import com.example.model.SafeWatchSite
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

    fun extractHost(urlOrHost: String?): String {
        val raw = urlOrHost?.trim().orEmpty()
        if (raw.isBlank() || raw.startsWith("file://") || raw.startsWith("data:") || raw.startsWith("gamepilot://")) {
            return ""
        }
        val candidate = if (raw.contains("://")) raw else "https://$raw"
        return runCatching {
            Uri.parse(candidate).host?.lowercase()?.removePrefix("www.") ?: ""
        }.getOrDefault("")
            .ifBlank {
                raw.substringAfter("://")
                    .substringBefore("/")
                    .substringBefore("?")
                    .substringBefore(":")
                    .lowercase()
                    .removePrefix("www.")
            }
    }

    fun findMatchingSafeWatchSite(
        urlOrHost: String?,
        safeWatchList: List<SafeWatchSite>
    ): SafeWatchSite? {
        val host = extractHost(urlOrHost)
        if (host.isBlank()) return null
        return safeWatchList.firstOrNull { entry ->
            val savedHost = extractHost(entry.host)
            savedHost.isNotBlank() && (host == savedHost || host.endsWith(".$savedHost"))
        }
    }

    /**
     * Checks whether top-level navigation to [url] should pause for a safety prompt
     * giving the user the option to "Add to It's OK List & Go On (Careful Watch)".
     */
    fun evaluateNavigationCaution(
        url: String,
        config: PrivacySecurityConfig,
        safeWatchList: List<SafeWatchSite>
    ): PendingSiteCaution? {
        if (url.isBlank() || url.startsWith("file:///") || url.startsWith("gamepilot://")) return null
        val host = extractHost(url)
        if (host.isBlank()) return null

        // Already approved on It's OK List -> allowed to Go On (still under Careful Watch!)
        if (findMatchingSafeWatchSite(host, safeWatchList) != null) return null

        val trackerMatch = blockedTrackerSuffixes.firstOrNull { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
        if (config.trackerBlockerEnabled && trackerMatch != null) {
            return PendingSiteCaution(
                url = url,
                host = host,
                reason = "Flagged tracking/ad network ($trackerMatch). Add to It's OK List to proceed under Careful Watch.",
                isHttpDowngrade = false
            )
        }

        val isLocalNetworkHost = host == "localhost" ||
            host == "127.0.0.1" ||
            host == "10.0.2.2" ||
            host.startsWith("192.168.")
        if (url.startsWith("http://", ignoreCase = true) && !isLocalNetworkHost && config.httpsOnlyUpgrade) {
            return PendingSiteCaution(
                url = url,
                host = host,
                reason = "Unencrypted HTTP site ($host). Add to It's OK List to continue over HTTP with Careful Watch enabled.",
                isHttpDowngrade = true
            )
        }

        return null
    }

    fun shouldBlockRequest(
        url: String?,
        config: PrivacySecurityConfig,
        pageUrl: String? = null,
        safeWatchList: List<SafeWatchSite> = emptyList()
    ): String? {
        if (!config.trackerBlockerEnabled || url.isNullOrBlank()) return null
        if (url.startsWith("file:///android_asset/") || url.startsWith("data:")) return null
        val host = extractHost(url)
        if (host.isBlank()) return null

        // If user explicitly put this exact host on It's OK List with Careful Watch OFF, allow it;
        // if Careful Watch is ON (default), still block 3rd-party trackers!
        val pageWatch = findMatchingSafeWatchSite(pageUrl, safeWatchList)
        val reqWatch = findMatchingSafeWatchSite(host, safeWatchList)
        if (reqWatch != null && !reqWatch.carefulWatchEnabled) {
            return null
        }

        val matchedSuffix = blockedTrackerSuffixes.firstOrNull { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
        if (matchedSuffix != null) {
            // Even if page is on It's OK List, if Careful Watch is ON, block 3rd-party trackers
            return if (pageWatch == null || pageWatch.carefulWatchEnabled) matchedSuffix else null
        }
        return null
    }

    fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        200,
        "Blocked by Browser Helper Careful Watch",
        mapOf("X-BrowserHelper-Watch" to "Blocked"),
        ByteArrayInputStream(ByteArray(0))
    )

    fun enforceHttpsIfNeeded(
        url: String,
        config: PrivacySecurityConfig,
        safeWatchList: List<SafeWatchSite> = emptyList()
    ): String {
        val trimmed = url.trim()
        if (!config.httpsOnlyUpgrade) return trimmed
        // Allow explicit HTTP for sites already approved on It's OK List
        if (trimmed.startsWith("http://", ignoreCase = true) &&
            findMatchingSafeWatchSite(trimmed, safeWatchList) != null
        ) {
            return trimmed
        }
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
