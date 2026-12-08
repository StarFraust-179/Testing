package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybookDao {
    @Query("SELECT * FROM playbooks WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observePlaybooks(userId: String): Flow<List<PlaybookEntity>>

    @Query("SELECT COUNT(*) FROM playbooks WHERE userId = :userId")
    suspend fun countPlaybooks(userId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaybook(playbook: PlaybookEntity)

    @Query(
        """
        UPDATE playbooks
        SET title = :title,
            urlPattern = :urlPattern,
            genre = :genre,
            sourceMode = :sourceMode,
            winCondition = :winCondition,
            strategySummary = :strategySummary,
            controlsSummary = :controlsSummary,
            updatedAtMs = :updatedAtMs
        WHERE id = :playbookId AND userId = :userId
        """
    )
    suspend fun updateStrategy(
        userId: String,
        playbookId: String,
        title: String,
        urlPattern: String,
        genre: String,
        sourceMode: String,
        winCondition: String,
        strategySummary: String,
        controlsSummary: String,
        updatedAtMs: Long
    )

    @Query(
        """
        UPDATE playbooks
        SET autoPilotWins = :wins,
            autoPilotRuns = :runs,
            updatedAtMs = :updatedAtMs
        WHERE id = :playbookId AND userId = :userId
        """
    )
    suspend fun updateRuns(
        userId: String,
        playbookId: String,
        wins: Long,
        runs: Long,
        updatedAtMs: Long
    )

    @Query("DELETE FROM playbooks WHERE id = :playbookId AND userId = :userId")
    suspend fun deletePlaybook(userId: String, playbookId: String)
}

@Dao
interface PlaybookRuleDao {
    @Query("SELECT * FROM playbook_rules WHERE userId = :userId AND playbookId = :playbookId ORDER BY priority DESC")
    fun observeRules(userId: String, playbookId: String): Flow<List<PlaybookRuleEntity>>

    @Query("SELECT * FROM playbook_rules WHERE userId = :userId ORDER BY priority DESC")
    suspend fun getAllRulesForUser(userId: String): List<PlaybookRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<PlaybookRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: PlaybookRuleEntity)

    @Query("UPDATE playbook_rules SET enabled = :enabled, updatedAtMs = :updatedAtMs WHERE id = :ruleId AND playbookId = :playbookId AND userId = :userId")
    suspend fun toggleRuleEnabled(userId: String, playbookId: String, ruleId: String, enabled: Boolean, updatedAtMs: Long)

    @Query("DELETE FROM playbook_rules WHERE id = :ruleId AND playbookId = :playbookId AND userId = :userId")
    suspend fun deleteRule(userId: String, playbookId: String, ruleId: String)
}

@Dao
interface GameBookmarkDao {
    @Query("SELECT * FROM game_bookmarks WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeBookmarks(userId: String): Flow<List<GameBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: GameBookmarkEntity)

    @Query("DELETE FROM game_bookmarks WHERE id = :bookmarkId AND userId = :userId")
    suspend fun deleteBookmark(userId: String, bookmarkId: String)
}

@Dao
interface EcosystemPlaybookDao {
    @Query("SELECT * FROM ecosystem_playbooks ORDER BY upvotes DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<EcosystemPlaybookEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: EcosystemPlaybookEntity)

    @Query("UPDATE ecosystem_playbooks SET upvotes = upvotes + 1, updatedAtMs = :updatedAtMs WHERE id = :entryId")
    suspend fun incrementUpvote(entryId: String, updatedAtMs: Long)

    @Query("UPDATE ecosystem_playbooks SET importsCount = importsCount + 1, updatedAtMs = :updatedAtMs WHERE id = :entryId")
    suspend fun incrementImport(entryId: String, updatedAtMs: Long)

    @Query("DELETE FROM ecosystem_playbooks WHERE id = :entryId AND authorUid = :userId")
    suspend fun deleteByOwner(userId: String, entryId: String)
}

@Dao
interface AiLearningMemoryDao {
    @Query("SELECT * FROM ai_learning_memories WHERE userId = :userId ORDER BY pinned DESC, reinforcedCount DESC, confidence DESC, updatedAtMs DESC")
    fun observeMemories(userId: String): Flow<List<AiLearningMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: AiLearningMemoryEntity)

    @Query("UPDATE ai_learning_memories SET reinforcedCount = :count, confidence = :confidence, updatedAtMs = :updatedAtMs WHERE id = :memoryId AND userId = :userId")
    suspend fun reinforceMemory(userId: String, memoryId: String, count: Long, confidence: Long, updatedAtMs: Long)

    @Query("UPDATE ai_learning_memories SET pinned = :pinned, updatedAtMs = :updatedAtMs WHERE id = :memoryId AND userId = :userId")
    suspend fun togglePinned(userId: String, memoryId: String, pinned: Boolean, updatedAtMs: Long)

    @Query("DELETE FROM ai_learning_memories WHERE id = :memoryId AND userId = :userId")
    suspend fun deleteMemory(userId: String, memoryId: String)
}

@Dao
interface SafeWatchSiteDao {
    @Query("SELECT * FROM safe_watch_sites WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeSafeWatchSites(userId: String): Flow<List<SafeWatchSiteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSite(site: SafeWatchSiteEntity)

    @Query("UPDATE safe_watch_sites SET carefulWatchEnabled = :carefulWatch, updatedAtMs = :updatedAtMs WHERE id = :siteId AND userId = :userId")
    suspend fun updateCarefulWatch(userId: String, siteId: String, carefulWatch: Boolean, updatedAtMs: Long)

    @Query("UPDATE safe_watch_sites SET blockedThirdPartyCount = blockedThirdPartyCount + 1, updatedAtMs = :updatedAtMs WHERE host = :host AND userId = :userId")
    suspend fun incrementBlockedForHost(userId: String, host: String, updatedAtMs: Long)

    @Query("DELETE FROM safe_watch_sites WHERE id = :siteId AND userId = :userId")
    suspend fun deleteSite(userId: String, siteId: String)
}
