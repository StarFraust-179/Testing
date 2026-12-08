package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.PlaybookRepository
import com.example.data.local.NeoArcadeDatabase
import com.example.model.PrivacySecurityConfig
import com.example.model.SafeWatchSite
import com.example.security.PrivacySecurityShield
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SafeWatchListTest {

    private lateinit var database: NeoArcadeDatabase
    private lateinit var repository: PlaybookRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, NeoArcadeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = PlaybookRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `extractHost and SafeWatch matching handle www and subdomains`() {
        val watchList = listOf(
            SafeWatchSite(
                id = "sw_1",
                host = "retro-arcade.org",
                carefulWatchEnabled = true
            )
        )

        assertEquals("retro-arcade.org", PrivacySecurityShield.extractHost("https://www.Retro-Arcade.ORG/play?id=9"))
        assertNotNull(PrivacySecurityShield.findMatchingSafeWatchSite("https://play.retro-arcade.org/game", watchList))
        assertNull(PrivacySecurityShield.findMatchingSafeWatchSite("https://untrusted-site.net/game", watchList))
        assertEquals("", PrivacySecurityShield.extractHost("file:///android_asset/demo.html"))
    }

    @Test
    fun `evaluateNavigationCaution flags http and trackers until added to Its OK List`() {
        val config = PrivacySecurityConfig(trackerBlockerEnabled = true, httpsOnlyUpgrade = true)

        val httpCaution = PrivacySecurityShield.evaluateNavigationCaution(
            url = "http://classic-portal.org/lobby",
            config = config,
            safeWatchList = emptyList()
        )
        assertNotNull(httpCaution)
        assertTrue(httpCaution!!.isHttpDowngrade)
        assertEquals("classic-portal.org", httpCaution.host)

        val trackerCaution = PrivacySecurityShield.evaluateNavigationCaution(
            url = "https://ads.doubleclick.net/promo",
            config = config,
            safeWatchList = emptyList()
        )
        assertNotNull(trackerCaution)
        assertEquals("ads.doubleclick.net", trackerCaution!!.host)

        val okList = listOf(
            SafeWatchSite(id = "ok_1", host = "classic-portal.org", carefulWatchEnabled = true)
        )
        assertNull(
            PrivacySecurityShield.evaluateNavigationCaution(
                url = "http://classic-portal.org/lobby",
                config = config,
                safeWatchList = okList
            )
        )
        assertEquals(
            "http://classic-portal.org/lobby",
            PrivacySecurityShield.enforceHttpsIfNeeded("http://classic-portal.org/lobby", config, okList)
        )
        assertEquals(
            "https://other-site.org/lobby",
            PrivacySecurityShield.enforceHttpsIfNeeded("http://other-site.org/lobby", config, okList)
        )
    }

    @Test
    fun `Careful Watch still blocks 3rd party trackers on Its OK List sites`() {
        val config = PrivacySecurityConfig(trackerBlockerEnabled = true)
        val watchOn = listOf(
            SafeWatchSite(id = "ok_on", host = "arcade-demo.org", carefulWatchEnabled = true)
        )

        val blocked = PrivacySecurityShield.shouldBlockRequest(
            url = "https://www.google-analytics.com/analytics.js",
            config = config,
            pageUrl = "http://arcade-demo.org/play",
            safeWatchList = watchOn
        )
        assertEquals("google-analytics.com", blocked)

        val watchPaused = listOf(
            SafeWatchSite(id = "ok_off", host = "arcade-demo.org", carefulWatchEnabled = false)
        )
        val allowedWhenPaused = PrivacySecurityShield.shouldBlockRequest(
            url = "https://www.google-analytics.com/analytics.js",
            config = config,
            pageUrl = "http://arcade-demo.org/play",
            safeWatchList = watchPaused
        )
        assertNull(allowedWhenPaused)
    }

    @Test
    fun `Room repository persists toggles increments and deletes SafeWatchSite`() = runBlocking {
        val userId = "local_pilot"
        val insertedId = repository.upsertSafeWatchSite(
            userId = userId,
            site = SafeWatchSite(
                host = "retro-helper.org",
                sampleUrl = "http://retro-helper.org",
                carefulWatchEnabled = true,
                reasonNote = "Trusted retro portal"
            )
        ).getOrThrow()

        var list = repository.observeSafeWatchSites(userId).first()
        assertEquals(1, list.size)
        assertEquals("retro-helper.org", list.first().host)
        assertTrue(list.first().carefulWatchEnabled)
        assertEquals(0L, list.first().blockedThirdPartyCount)

        repository.incrementWatchBlockedCount(userId, "retro-helper.org")
        list = repository.observeSafeWatchSites(userId).first()
        assertEquals(1L, list.first().blockedThirdPartyCount)

        repository.toggleCarefulWatch(userId, insertedId, false).getOrThrow()
        list = repository.observeSafeWatchSites(userId).first()
        assertEquals(false, list.first().carefulWatchEnabled)

        repository.deleteSafeWatchSite(userId, insertedId).getOrThrow()
        list = repository.observeSafeWatchSites(userId).first()
        assertTrue(list.isEmpty())
    }
}
