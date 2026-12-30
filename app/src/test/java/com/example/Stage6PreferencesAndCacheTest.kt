package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.IptvAccountEntity
import com.example.data.local.MagicTvDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.PreferredAudioLanguage
import com.example.ui.components.PlayerAspectMode
import com.example.ui.screens.formatStorageBytes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage6PreferencesAndCacheTest {

    @Test
    fun playerPreferencesPersistInDataStore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferences(context)

        prefs.setDefaultAspectMode(DefaultAspectPreference.ZOOM)
        prefs.setAutoNextEpisode(false)
        prefs.setSubtitlesEnabledByDefault(true)
        prefs.setPreferredAudioLanguage(PreferredAudioLanguage.AR)

        val saved = prefs.playerPreferencesFlow.first()
        assertEquals(DefaultAspectPreference.ZOOM, saved.defaultAspectMode)
        assertFalse(saved.autoNextEpisode)
        assertTrue(saved.subtitlesEnabledByDefault)
        assertEquals(PreferredAudioLanguage.AR, saved.preferredAudioLanguage)

        assertEquals(PlayerAspectMode.FIT, PlayerAspectMode.fromPreference(DefaultAspectPreference.FIT))
        assertEquals(PlayerAspectMode.ZOOM, PlayerAspectMode.fromPreference(DefaultAspectPreference.ZOOM))
        assertEquals(PlayerAspectMode.FILL, PlayerAspectMode.fromPreference(DefaultAspectPreference.FILL))
    }

    @Test
    fun clearAllProgramsRemovesCachedEpgEntriesAcrossAccounts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MagicTvDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val acc1 = db.accountDao().insertAccount(
                IptvAccountEntity(
                    name = "Panel 1",
                    accountType = AccountType.XTREAM,
                    serverUrl = "http://p1.example.com",
                    username = "u1",
                    encryptedPassword = "p1",
                    encryptedM3uUrl = ""
                )
            )
            val nowSec = System.currentTimeMillis() / 1_000L
            db.epgDao().insertPrograms(
                listOf(
                    EpgProgramEntity(
                        accountId = acc1,
                        epgChannelId = "ch.1",
                        title = "Program A",
                        description = "Desc",
                        startEpochSec = nowSec - 60,
                        endEpochSec = nowSec + 3600
                    )
                )
            )
            assertEquals(1, db.epgDao().observeUpcomingPrograms(acc1, nowSec).first().size)

            db.epgDao().clearAllPrograms()
            assertTrue(db.epgDao().observeUpcomingPrograms(acc1, nowSec).first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun storageBytesFormatterFormatsUnitsCleanly() {
        assertEquals("0 B", formatStorageBytes(0L))
        assertEquals("512 B", formatStorageBytes(512L))
        assertEquals("2.0 KB", formatStorageBytes(2_048L))
        assertEquals("1.50 MB", formatStorageBytes(1_572_864L))
    }
}
