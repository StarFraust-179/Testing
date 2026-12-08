package com.example.data

import android.content.Context
import com.example.data.local.AiLearningMemoryEntity
import com.example.data.local.EcosystemPlaybookEntity
import com.example.data.local.GameBookmarkEntity
import com.example.data.local.NeoArcadeDatabase
import com.example.data.local.PlaybookEntity
import com.example.data.local.PlaybookRuleEntity
import com.example.data.local.SafeWatchSiteEntity
import com.example.model.AiLearningMemory
import com.example.model.EcosystemPlaybook
import com.example.model.GameBookmark
import com.example.model.Playbook
import com.example.model.PlaybookRule
import com.example.model.SafeWatchSite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class PlaybookRepository(
    private val database: NeoArcadeDatabase
) {
    constructor(context: Context) : this(NeoArcadeDatabase.getInstance(context))

    private val playbookDao = database.playbookDao()
    private val ruleDao = database.playbookRuleDao()
    private val bookmarkDao = database.bookmarkDao()
    private val ecosystemDao = database.ecosystemPlaybookDao()
    private val memoryDao = database.aiLearningMemoryDao()
    private val safeWatchDao = database.safeWatchSiteDao()

    fun observePlaybooks(userId: String): Flow<List<Playbook>> =
        playbookDao.observePlaybooks(userId).map { list -> list.map { it.toModel() } }

    suspend fun countPlaybooks(userId: String): Int = playbookDao.countPlaybooks(userId)

    fun observeRules(userId: String, playbookId: String): Flow<List<PlaybookRule>> =
        ruleDao.observeRules(userId, playbookId).map { list -> list.map { it.toModel() } }

    suspend fun getRulesGroupedByPlaybook(userId: String): Map<String, List<PlaybookRule>> =
        ruleDao.getAllRulesForUser(userId)
            .map { it.toModel() }
            .groupBy { it.playbookId }

    fun observeBookmarks(userId: String): Flow<List<GameBookmark>> =
        bookmarkDao.observeBookmarks(userId).map { list -> list.map { it.toModel() } }

    suspend fun createPlaybookWithRules(
        userId: String,
        playbook: Playbook,
        initialRules: List<PlaybookRule>
    ): Result<String> {
        return try {
            val pbId = playbook.id.ifBlank { UUID.randomUUID().toString() }
            playbookDao.insertPlaybook(PlaybookEntity.fromModel(playbook, userId, assignedId = pbId))
            if (initialRules.isNotEmpty()) {
                val ruleEntities = initialRules.take(25).map { rule ->
                    PlaybookRuleEntity.fromModel(rule, userId, parentPlaybookId = pbId)
                }
                ruleDao.insertRules(ruleEntities)
            }
            Result.success(pbId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePlaybookStrategy(
        userId: String,
        playbookId: String,
        title: String,
        urlPattern: String,
        genre: String,
        sourceMode: String,
        winCondition: String,
        strategySummary: String,
        controlsSummary: String
    ): Result<Unit> {
        return try {
            require(playbookId.isNotBlank()) { "Playbook ID must not be blank" }
            playbookDao.updateStrategy(
                userId = userId,
                playbookId = playbookId,
                title = title.trim().take(100).ifEmpty { "Untitled Game" },
                urlPattern = urlPattern.trim().take(300).ifEmpty { "about:blank" },
                genre = genre.trim().take(60).ifEmpty { "Arcade" },
                sourceMode = sourceMode,
                winCondition = winCondition.trim().take(300),
                strategySummary = strategySummary.trim().take(1000),
                controlsSummary = controlsSummary.trim().take(400),
                updatedAtMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordAutoPilotRun(
        userId: String,
        playbookId: String,
        newWinsCount: Long,
        newRunsCount: Long
    ): Result<Unit> {
        return try {
            require(playbookId.isNotBlank()) { "Playbook ID must not be blank" }
            playbookDao.updateRuns(
                userId = userId,
                playbookId = playbookId,
                wins = newWinsCount.coerceIn(0L, 1_000_000L),
                runs = newRunsCount.coerceIn(0L, 1_000_000L),
                updatedAtMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePlaybook(userId: String, playbookId: String): Result<Unit> {
        return try {
            require(playbookId.isNotBlank()) { "Playbook ID must not be blank" }
            playbookDao.deletePlaybook(userId, playbookId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addRule(userId: String, playbookId: String, rule: PlaybookRule): Result<String> {
        return try {
            require(playbookId.isNotBlank()) { "Playbook ID must not be blank" }
            val entity = PlaybookRuleEntity.fromModel(rule, userId, parentPlaybookId = playbookId)
            ruleDao.insertRule(entity)
            Result.success(entity.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleRuleEnabled(
        userId: String,
        playbookId: String,
        ruleId: String,
        enabled: Boolean
    ): Result<Unit> {
        return try {
            require(playbookId.isNotBlank() && ruleId.isNotBlank())
            ruleDao.toggleRuleEnabled(userId, playbookId, ruleId, enabled, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRule(userId: String, playbookId: String, ruleId: String): Result<Unit> {
        return try {
            require(playbookId.isNotBlank() && ruleId.isNotBlank())
            ruleDao.deleteRule(userId, playbookId, ruleId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addBookmark(userId: String, bookmark: GameBookmark): Result<String> {
        return try {
            val entity = GameBookmarkEntity.fromModel(bookmark, userId)
            bookmarkDao.insertBookmark(entity)
            Result.success(entity.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(userId: String, bookmarkId: String): Result<Unit> {
        return try {
            require(bookmarkId.isNotBlank())
            bookmarkDao.deleteBookmark(userId, bookmarkId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Sovereign Local & P2P Neo Core Hub ---

    fun observeEcosystemPlaybooks(): Flow<List<EcosystemPlaybook>> =
        ecosystemDao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun publishToEcosystem(
        userId: String,
        authorTag: String,
        playbook: Playbook,
        rules: List<PlaybookRule>,
        aiTier: String
    ): Result<String> {
        return try {
            val entry = EcosystemPlaybook(
                authorUid = userId,
                authorTag = authorTag,
                title = playbook.title,
                urlPattern = playbook.urlPattern,
                genre = playbook.genre,
                winCondition = playbook.winCondition,
                strategySummary = playbook.strategySummary,
                controlsSummary = playbook.controlsSummary,
                serializedRulesJson = EcosystemPlaybook.serializeRules(rules),
                aiTier = aiTier
            )
            val entity = EcosystemPlaybookEntity.fromModel(entry, userId)
            ecosystemDao.insert(entity)
            Result.success(entity.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upvoteEcosystemPlaybook(entryId: String): Result<Unit> {
        return try {
            require(entryId.isNotBlank())
            ecosystemDao.incrementUpvote(entryId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementEcosystemImport(entryId: String): Result<Unit> {
        return try {
            require(entryId.isNotBlank())
            ecosystemDao.incrementImport(entryId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEcosystemPlaybook(userId: String, entryId: String): Result<Unit> {
        return try {
            require(entryId.isNotBlank())
            ecosystemDao.deleteByOwner(userId, entryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Persistent Local AI Learning Memory Bank ---

    fun observeLearningMemories(userId: String): Flow<List<AiLearningMemory>> =
        memoryDao.observeMemories(userId).map { list -> list.map { it.toModel() } }

    suspend fun addLearningMemory(
        userId: String,
        memory: AiLearningMemory
    ): Result<String> {
        return try {
            val entity = AiLearningMemoryEntity.fromModel(memory, userId)
            memoryDao.insertMemory(entity)
            Result.success(entity.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reinforceLearningMemory(
        userId: String,
        memory: AiLearningMemory,
        boostedConfidence: Long? = null
    ): Result<Unit> {
        return try {
            require(memory.id.isNotBlank())
            val nextCount = (memory.reinforcedCount + 1L).coerceIn(1L, 10_000L)
            val nextConfidence = (boostedConfidence ?: (memory.confidence + 4L)).coerceIn(1L, 100L)
            memoryDao.reinforceMemory(userId, memory.id, nextCount, nextConfidence, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLearningMemoryPinned(
        userId: String,
        memoryId: String,
        pinned: Boolean
    ): Result<Unit> {
        return try {
            require(memoryId.isNotBlank())
            memoryDao.togglePinned(userId, memoryId, pinned, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLearningMemory(
        userId: String,
        memoryId: String
    ): Result<Unit> {
        return try {
            require(memoryId.isNotBlank())
            memoryDao.deleteMemory(userId, memoryId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- It's OK List (Careful Watch Websites) ---

    fun observeSafeWatchSites(userId: String): Flow<List<SafeWatchSite>> =
        safeWatchDao.observeSafeWatchSites(userId).map { list -> list.map { it.toModel() } }

    suspend fun upsertSafeWatchSite(userId: String, site: SafeWatchSite): Result<String> {
        return try {
            val entity = SafeWatchSiteEntity.fromModel(site, userId)
            safeWatchDao.upsertSite(entity)
            Result.success(entity.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleCarefulWatch(userId: String, siteId: String, enabled: Boolean): Result<Unit> {
        return try {
            require(siteId.isNotBlank())
            safeWatchDao.updateCarefulWatch(userId, siteId, enabled, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementWatchBlockedCount(userId: String, host: String) {
        if (host.isBlank()) return
        runCatching {
            safeWatchDao.incrementBlockedForHost(userId, host.lowercase(), System.currentTimeMillis())
        }
    }

    suspend fun deleteSafeWatchSite(userId: String, siteId: String): Result<Unit> {
        return try {
            require(siteId.isNotBlank())
            safeWatchDao.deleteSite(userId, siteId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
