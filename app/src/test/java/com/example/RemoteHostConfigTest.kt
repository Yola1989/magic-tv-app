package com.example

import com.example.data.remote.DEFAULT_REMOTE_CONFIG_URL
import com.example.data.remote.parseRemoteHostConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RemoteHostConfigTest {

    @Test
    fun defaultConfigUrlPointsToUserGithubRepo() {
        assertEquals(
            "https://raw.githubusercontent.com/Yola1989/magic-tv-config/refs/heads/main/config.json",
            DEFAULT_REMOTE_CONFIG_URL
        )
    }

    @Test
    fun parsesSimplePrimaryAndBackupHostsWithNormalizationAndDedup() {
        val raw = """
            {
              "primary_host": "http://main.example.com:8080/player_api.php",
              "backup_hosts": [
                "http://main.example.com:8080/",
                "backup1.example.com:8080",
                "https://backup2.example.com/",
                "ftp://invalid.example.com",
                "   ",
                "http://bad host with spaces"
              ]
            }
        """.trimIndent()

        val config = parseRemoteHostConfig(raw)
        assertEquals(1, config.servers.size)
        assertEquals(
            listOf(
                "http://main.example.com:8080",
                "http://backup1.example.com:8080",
                "https://backup2.example.com"
            ),
            config.allHosts
        )
    }

    @Test
    fun parsesMultiServerFormatForFutureSecondServer() {
        val raw = """
            {
              "servers": [
                {
                  "name": "Server 1",
                  "primary_host": "http://s1-a.example.com:8080",
                  "backup_hosts": ["http://s1-b.example.com:8080"]
                },
                {
                  "name": "Server 2",
                  "primary_host": "https://s2-a.example.com",
                  "backup_hosts": ["https://s2-b.example.com", "http://s1-b.example.com:8080"]
                }
              ]
            }
        """.trimIndent()

        val config = parseRemoteHostConfig(raw)
        assertEquals(2, config.servers.size)
        assertEquals("Server 1", config.servers[0].name)
        assertEquals("Server 2", config.servers[1].name)
        assertEquals(
            listOf(
                "http://s1-a.example.com:8080",
                "http://s1-b.example.com:8080",
                "https://s2-a.example.com",
                "https://s2-b.example.com"
            ),
            config.allHosts
        )
    }

    @Test
    fun hostsForAccountKeepsLegendAndTigerStrictlyIsolated() {
        val raw = """
            {
              "servers": [
                {
                  "name": "Legend OTT",
                  "primary_host": "http://legend1.example.com:8080",
                  "backup_hosts": ["http://legend2.example.com:8080"]
                },
                {
                  "name": "Tiger OTT",
                  "primary_host": "http://tiger1.example.com:8080",
                  "backup_hosts": ["http://tiger2.example.com:8080"]
                }
              ]
            }
        """.trimIndent()
        val config = parseRemoteHostConfig(raw)

        // Match by saved group name even when host rotated & profile name is custom
        assertEquals(
            listOf("http://legend1.example.com:8080", "http://legend2.example.com:8080"),
            config.hostsForAccount(
                savedServerUrl = "http://old-legend.example.com:8080",
                savedGroupName = "Legend OTT",
                accountName = "Salon TV"
            )
        )

        // Match by saved host for Tiger OTT
        assertEquals(
            listOf("http://tiger1.example.com:8080", "http://tiger2.example.com:8080"),
            config.hostsForAccount(
                savedServerUrl = "http://tiger2.example.com:8080/",
                savedGroupName = "",
                accountName = "Bedroom TV"
            )
        )

        // Match by account name when group & old host changed
        assertEquals(
            listOf("http://tiger1.example.com:8080", "http://tiger2.example.com:8080"),
            config.hostsForAccount(
                savedServerUrl = "http://retired-tiger.example.com:8080",
                savedGroupName = "",
                accountName = "tiger ott"
            )
        )

        // Unknown custom server never falls back to Legend OTT or Tiger OTT
        assertTrue(
            config.hostsForAccount(
                savedServerUrl = "http://custom-user-server.example.com:8080",
                savedGroupName = "",
                accountName = "My Custom"
            ).isEmpty()
        )
    }

    @Test
    fun handlesBomAndMalformedJsonSafely() {
        val bomJson = "\uFEFF{\"primary_host\":\"http://bom.example.com:8080\"}"
        val bomConfig = parseRemoteHostConfig(bomJson)
        assertEquals(listOf("http://bom.example.com:8080"), bomConfig.allHosts)

        assertTrue(parseRemoteHostConfig("").isEmpty)
        assertTrue(parseRemoteHostConfig("not json").isEmpty)
        assertTrue(parseRemoteHostConfig("[]").isEmpty)
        assertTrue(parseRemoteHostConfig("{}").isEmpty)
    }
}
