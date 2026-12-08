package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AiLearningMemory
import com.example.model.EcosystemPlaybook
import com.example.model.GameBookmark
import com.example.model.LearningMemoryType
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.PlaybookSourceMode
import com.example.model.RuleActionType
import com.example.model.SafeWatchSite
import java.util.UUID

@Entity(tableName = "playbooks")
data class PlaybookEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val urlPattern: String,
    val genre: String,
    val sourceMode: String,
    val winCondition: String,
    val strategySummary: String,
    val controlsSummary: String,
    val autoPilotWins: Long,
    val autoPilotRuns: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): Playbook = Playbook(
        id = id,
        userId = userId,
        title = title,
        urlPattern = urlPattern,
        genre = genre,
        sourceMode = sourceMode,
        winCondition = winCondition,
        strategySummary = strategySummary,
        controlsSummary = controlsSummary,
        autoPilotWins = autoPilotWins,
        autoPilotRuns = autoPilotRuns,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(pb: Playbook, ownerUid: String, assignedId: String? = null): PlaybookEntity {
            val now = System.currentTimeMillis()
            return PlaybookEntity(
                id = assignedId ?: pb.id.ifBlank { UUID.randomUUID().toString() },
                userId = ownerUid,
                title = pb.title.trim().take(100).ifEmpty { "Untitled Game" },
                urlPattern = pb.urlPattern.trim().take(300).ifEmpty { "about:blank" },
                genre = pb.genre.trim().take(60).ifEmpty { "Arcade" },
                sourceMode = PlaybookSourceMode.fromRaw(pb.sourceMode).name,
                winCondition = pb.winCondition.trim().take(300),
                strategySummary = pb.strategySummary.trim().take(1000),
                controlsSummary = pb.controlsSummary.trim().take(400),
                autoPilotWins = pb.autoPilotWins.coerceIn(0L, 1_000_000L),
                autoPilotRuns = pb.autoPilotRuns.coerceIn(0L, 1_000_000L),
                createdAtMs = pb.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}

@Entity(
    tableName = "playbook_rules",
    foreignKeys = [
        ForeignKey(
            entity = PlaybookEntity::class,
            parentColumns = ["id"],
            childColumns = ["playbookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["playbookId"])]
)
data class PlaybookRuleEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val playbookId: String,
    val label: String,
    val triggerCondition: String,
    val actionType: String,
    val targetX: Double,
    val targetY: Double,
    val keyCode: String?,
    val priority: Long,
    val enabled: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): PlaybookRule = PlaybookRule(
        id = id,
        userId = userId,
        playbookId = playbookId,
        label = label,
        triggerCondition = triggerCondition,
        actionType = actionType,
        targetX = targetX,
        targetY = targetY,
        keyCode = keyCode,
        priority = priority,
        enabled = enabled,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(
            rule: PlaybookRule,
            ownerUid: String,
            parentPlaybookId: String,
            assignedId: String? = null
        ): PlaybookRuleEntity {
            val now = System.currentTimeMillis()
            return PlaybookRuleEntity(
                id = assignedId ?: rule.id.ifBlank { UUID.randomUUID().toString() },
                userId = ownerUid,
                playbookId = parentPlaybookId,
                label = rule.label.trim().take(80).ifEmpty { "Rule" },
                triggerCondition = rule.triggerCondition.trim().take(300).ifEmpty { "Always" },
                actionType = RuleActionType.fromRaw(rule.actionType).name,
                targetX = rule.targetX.coerceIn(0.0, 1.0),
                targetY = rule.targetY.coerceIn(0.0, 1.0),
                keyCode = rule.keyCode?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                priority = rule.priority.coerceIn(1L, 100L),
                enabled = rule.enabled,
                createdAtMs = rule.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}

@Entity(tableName = "game_bookmarks")
data class GameBookmarkEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val url: String,
    val category: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): GameBookmark = GameBookmark(
        id = id,
        userId = userId,
        title = title,
        url = url,
        category = category,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(bookmark: GameBookmark, ownerUid: String): GameBookmarkEntity {
            val now = System.currentTimeMillis()
            return GameBookmarkEntity(
                id = bookmark.id.ifBlank { UUID.randomUUID().toString() },
                userId = ownerUid,
                title = bookmark.title.trim().take(80).ifEmpty { "Game" },
                url = bookmark.url.trim().take(400).ifEmpty { "about:blank" },
                category = bookmark.category.trim().take(40).ifEmpty { "Arcade" },
                createdAtMs = bookmark.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}

@Entity(tableName = "ecosystem_playbooks")
data class EcosystemPlaybookEntity(
    @PrimaryKey val id: String,
    val authorUid: String,
    val authorTag: String,
    val title: String,
    val urlPattern: String,
    val genre: String,
    val winCondition: String,
    val strategySummary: String,
    val controlsSummary: String,
    val serializedRulesJson: String,
    val aiTier: String,
    val upvotes: Long,
    val importsCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): EcosystemPlaybook = EcosystemPlaybook(
        id = id,
        authorUid = authorUid,
        authorTag = authorTag,
        title = title,
        urlPattern = urlPattern,
        genre = genre,
        winCondition = winCondition,
        strategySummary = strategySummary,
        controlsSummary = controlsSummary,
        serializedRulesJson = serializedRulesJson,
        aiTier = aiTier,
        upvotes = upvotes,
        importsCount = importsCount,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(entry: EcosystemPlaybook, ownerUid: String): EcosystemPlaybookEntity {
            val now = System.currentTimeMillis()
            return EcosystemPlaybookEntity(
                id = entry.id.ifBlank { UUID.randomUUID().toString() },
                authorUid = ownerUid,
                authorTag = entry.authorTag.trim().take(40).ifEmpty { "NeoPilot" },
                title = entry.title.trim().take(100).ifEmpty { "Shared Game" },
                urlPattern = entry.urlPattern.trim().take(300).ifEmpty { "about:blank" },
                genre = entry.genre.trim().take(60).ifEmpty { "Arcade" },
                winCondition = entry.winCondition.trim().take(300),
                strategySummary = entry.strategySummary.trim().take(1000),
                controlsSummary = entry.controlsSummary.trim().take(400),
                serializedRulesJson = entry.serializedRulesJson.take(4000).ifEmpty { "[]" },
                aiTier = if (entry.aiTier in listOf("NEOCORE", "OVERDRIVE", "AUTO_LEARNED")) entry.aiTier else "NEOCORE",
                upvotes = entry.upvotes.coerceIn(0L, 1_000_000L),
                importsCount = entry.importsCount.coerceIn(0L, 1_000_000L),
                createdAtMs = entry.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}

@Entity(tableName = "ai_learning_memories")
data class AiLearningMemoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val gameKey: String,
    val gameTitle: String,
    val memoryType: String,
    val insight: String,
    val confidence: Long,
    val reinforcedCount: Long,
    val pinned: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): AiLearningMemory = AiLearningMemory(
        id = id,
        userId = userId,
        gameKey = gameKey,
        gameTitle = gameTitle,
        memoryType = memoryType,
        insight = insight,
        confidence = confidence,
        reinforcedCount = reinforcedCount,
        pinned = pinned,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(memory: AiLearningMemory, ownerUid: String): AiLearningMemoryEntity {
            val now = System.currentTimeMillis()
            return AiLearningMemoryEntity(
                id = memory.id.ifBlank { UUID.randomUUID().toString() },
                userId = ownerUid,
                gameKey = memory.gameKey.trim().take(200).ifEmpty { "global" },
                gameTitle = memory.gameTitle.trim().take(100).ifEmpty { "Arcade Game" },
                memoryType = LearningMemoryType.fromRaw(memory.memoryType).name,
                insight = memory.insight.trim().take(400).ifEmpty { "Track targets smoothly." },
                confidence = memory.confidence.coerceIn(1L, 100L),
                reinforcedCount = memory.reinforcedCount.coerceIn(1L, 10_000L),
                pinned = memory.pinned,
                createdAtMs = memory.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}

@Entity(tableName = "safe_watch_sites")
data class SafeWatchSiteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val host: String,
    val sampleUrl: String,
    val carefulWatchEnabled: Boolean,
    val reasonNote: String,
    val blockedThirdPartyCount: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long
) {
    fun toModel(): SafeWatchSite = SafeWatchSite(
        id = id,
        userId = userId,
        host = host,
        sampleUrl = sampleUrl,
        carefulWatchEnabled = carefulWatchEnabled,
        reasonNote = reasonNote,
        blockedThirdPartyCount = blockedThirdPartyCount,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromModel(site: SafeWatchSite, ownerUid: String): SafeWatchSiteEntity {
            val now = System.currentTimeMillis()
            val cleanHost = site.host.trim().lowercase().take(200).ifEmpty { "unknown" }
            return SafeWatchSiteEntity(
                id = site.id.ifBlank { cleanHost },
                userId = ownerUid,
                host = cleanHost,
                sampleUrl = site.sampleUrl.trim().take(400),
                carefulWatchEnabled = site.carefulWatchEnabled,
                reasonNote = site.reasonNote.trim().take(200).ifEmpty { "It's OK List • Careful Watch active" },
                blockedThirdPartyCount = site.blockedThirdPartyCount.coerceAtLeast(0L),
                createdAtMs = site.createdAtMs.takeIf { it > 0L } ?: now,
                updatedAtMs = now
            )
        }
    }
}
