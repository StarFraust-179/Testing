package com.example.share

import android.content.Context
import android.content.Intent
import android.util.Base64
import com.example.model.EcosystemPlaybook
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PlaybookSourceMode
import com.example.model.RuleActionType
import org.json.JSONArray
import org.json.JSONObject

object ShareAndEcosystemHelper {
    private const val SHARE_CODE_PREFIX = "NEOCORE1:"

    fun encodeShareCode(playbook: Playbook, rules: List<PlaybookRule>): String {
        val json = JSONObject().apply {
            put("t", playbook.title.take(100))
            put("u", playbook.urlPattern.take(300))
            put("g", playbook.genre.take(60))
            put("w", playbook.winCondition.take(300))
            put("s", playbook.strategySummary.take(700))
            put("c", playbook.controlsSummary.take(300))
            val arr = JSONArray()
            rules.take(8).forEach { r ->
                arr.put(
                    JSONObject().apply {
                        put("l", r.label.take(60))
                        put("tr", r.triggerCondition.take(140))
                        put("a", r.actionType)
                        put("x", r.targetX)
                        put("y", r.targetY)
                        if (!r.keyCode.isNullOrBlank()) put("k", r.keyCode.take(30))
                        put("p", r.priority)
                    }
                )
            }
            put("r", arr)
        }
        val encoded = Base64.encodeToString(
            json.toString().toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "$SHARE_CODE_PREFIX$encoded"
    }

    fun decodeShareCode(rawInput: String): Pair<Playbook, List<PlaybookRule>>? {
        val idx = rawInput.indexOf(SHARE_CODE_PREFIX)
        if (idx < 0) return null
        val token = rawInput.substring(idx + SHARE_CODE_PREFIX.length)
            .trim()
            .substringBefore(" ")
            .substringBefore("\n")
        if (token.isBlank()) return null

        return runCatching {
            val decodedBytes = Base64.decode(token, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val json = JSONObject(String(decodedBytes, Charsets.UTF_8))
            val pb = Playbook(
                title = json.optString("t", "Friend Shared Game").take(100),
                urlPattern = json.optString("u", "about:blank").take(300),
                genre = json.optString("g", "Arcade").take(60),
                sourceMode = PlaybookSourceMode.HYBRID.name,
                winCondition = json.optString("w", "").take(300),
                strategySummary = json.optString("s", "").take(1000),
                controlsSummary = json.optString("c", "").take(400)
            )
            val arr = json.optJSONArray("r")
            val rules = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length().coerceAtMost(10)) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            PlaybookRule(
                                label = o.optString("l", "Shared Rule ${i + 1}").take(80),
                                triggerCondition = o.optString("tr", "Always").take(300),
                                actionType = RuleActionType.fromRaw(o.optString("a", "TAP")).name,
                                targetX = o.optDouble("x", 0.5).coerceIn(0.0, 1.0),
                                targetY = o.optDouble("y", 0.5).coerceIn(0.0, 1.0),
                                keyCode = o.optString("k").takeIf { it.isNotBlank() && it != "null" }?.take(40),
                                priority = o.optLong("p", 60L).coerceIn(1L, 100L),
                                enabled = true
                            )
                        )
                    }
                }
            }
            pb to rules
        }.getOrNull()
    }

    fun sharePlaybookWithFriendsAndFamily(
        context: Context,
        playbook: Playbook,
        rules: List<PlaybookRule>
    ) {
        val code = encodeShareCode(playbook, rules)
        val shareText = buildString {
            appendLine("Play \"${playbook.title}\" with my Sovereign Ollama AI Co-Player in The Neo Arcade Duo-Player!")
            if (playbook.strategySummary.isNotBlank()) {
                appendLine("Strategy: ${playbook.strategySummary.take(180)}")
            }
            if (playbook.urlPattern.startsWith("http")) {
                appendLine("Game URL: ${playbook.urlPattern}")
            }
            appendLine()
            append("Import this direct P2P Playbook Code inside the app (zero cloud required):\n$code")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Neo Core P2P Playbook: ${playbook.title}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share P2P Code with Friends & Family"))
    }

    fun shareEcosystemEntryWithFriends(context: Context, entry: EcosystemPlaybook) {
        val pb = Playbook(
            title = entry.title,
            urlPattern = entry.urlPattern,
            genre = entry.genre,
            winCondition = entry.winCondition,
            strategySummary = entry.strategySummary,
            controlsSummary = entry.controlsSummary
        )
        sharePlaybookWithFriendsAndFamily(context, pb, entry.decodeRules())
    }

    fun shareNeoCoreInvite(context: Context, pilotTag: String) {
        val text = buildString {
            appendLine("Join $pilotTag on The Neo Arcade Duo-Player — 100% Sovereign Local AI & Room Vault!")
            append("Zero cloud accounts, powered by Ollama Local, custom Teach rules, and direct P2P playbook sharing.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "The Neo Arcade Duo-Player — Sovereign P2P Invite")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share P2P Invite with Friends & Family"))
    }
}
