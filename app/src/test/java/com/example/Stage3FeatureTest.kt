package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AccountType
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.IptvAccountEntity
import com.example.data.local.MagicTvDatabase
import com.example.data.remote.XmltvParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage3FeatureTest {

    @Test
    fun xmltvParserParsesWindowedProgramsAndSkipsEmptyTitles() {
        val nowMs = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val start1 = fmt.format(Date(nowMs - 10 * 60_000L))
        val end1 = fmt.format(Date(nowMs + 50 * 60_000L))
        val start2 = fmt.format(Date(nowMs + 60 * 60_000L))
        val end2 = fmt.format(Date(nowMs + 120 * 60_000L))

        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <programme start="$start1" stop="$end1" channel="ma.2m">
                <title>Evening News</title>
                <desc>Live broadcast</desc>
              </programme>
              <programme start="$start2" stop="$end2" channel="ma.2m">
                <title></title>
              </programme>
              <programme start="$start2" stop="$end2" channel="ma.aloula">
                <title>Documentary</title>
              </programme>
            </tv>
        """.trimIndent()

        val result = XmltvParser.parse(
            inputStream = ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)),
            accountId = 7L
        )
        assertEquals(2, result.size)
        assertEquals("ma.2m", result[0].epgChannelId)
        assertEquals("Evening News", result[0].title)
        assertEquals("Live broadcast", result[0].description)
        assertEquals("ma.aloula", result[1].epgChannelId)
        assertEquals("Documentary", result[1].title)
    }

    @Test
    fun bouquetManagerPinReorderHideAndResetPersistInRoom() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MagicTvDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val accountId = db.accountDao().insertAccount(
                IptvAccountEntity(
                    name = "Test Panel",
                    accountType = AccountType.XTREAM,
                    serverUrl = "http://panel.example.com",
                    username = "u",
                    encryptedPassword = "p",
                    encryptedM3uUrl = ""
                )
            )
            val catalog = db.catalogDao()
            catalog.insertCategories(
                listOf(
                    CategoryEntity(accountId, ContentType.LIVE, "1", "Sports", 0, sortOrder = 0),
                    CategoryEntity(accountId, ContentType.LIVE, "2", "News", 0, sortOrder = 1),
                    CategoryEntity(accountId, ContentType.LIVE, "3", "Morocco", 0, sortOrder = 2)
                )
            )

            // Default server order preserved
            assertEquals(
                listOf("Sports", "News", "Morocco"),
                catalog.observeVisibleCategories(accountId, ContentType.LIVE).first().map { it.name }
            )

            // Pin Morocco to top
            catalog.setCategoryPinned(accountId, ContentType.LIVE, "3", true)
            assertEquals(
                listOf("Morocco", "Sports", "News"),
                catalog.observeVisibleCategories(accountId, ContentType.LIVE).first().map { it.name }
            )

            // Hide News
            catalog.setCategoryHidden(accountId, ContentType.LIVE, "2", true)
            assertEquals(
                listOf("Morocco", "Sports"),
                catalog.observeVisibleCategories(accountId, ContentType.LIVE).first().map { it.name }
            )

            // Reset restores exact server order and visibility
            catalog.resetCategoryPreferences(accountId, ContentType.LIVE)
            val resetList = catalog.observeVisibleCategories(accountId, ContentType.LIVE).first()
            assertEquals(listOf("Sports", "News", "Morocco"), resetList.map { it.name })
            assertTrue(resetList.none { it.isPinned || it.isHidden || it.customOrder != null })
        } finally {
            db.close()
        }
    }
}
