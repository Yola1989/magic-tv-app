package com.example.data.remote

import android.util.Xml
import com.example.data.local.EpgProgramEntity
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Memory-safe streaming XMLTV EPG parser.
 * Disables external entity expansion / DTD processing and only retains programs
 * within a rolling window around the current time to keep Room fast and compact.
 */
object XmltvParser {
    private const val MAX_PROGRAMS = 25_000

    fun parse(
        inputStream: InputStream,
        accountId: Long,
        windowStartEpochSec: Long = (System.currentTimeMillis() / 1_000L) - 7_200L,
        windowEndEpochSec: Long = (System.currentTimeMillis() / 1_000L) + 86_400L
    ): List<EpgProgramEntity> {
        val programs = mutableListOf<EpgProgramEntity>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            setInput(inputStream, "UTF-8")
        }

        val dateFormatWithTz = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateFormatUtc = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        var eventType = parser.eventType
        var inProgramme = false
        var channelId = ""
        var startEpoch = 0L
        var endEpoch = 0L
        var title = ""
        var description = ""
        var currentTag = ""

        while (eventType != XmlPullParser.END_DOCUMENT && programs.size < MAX_PROGRAMS) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase(Locale.US)
                    if (currentTag == "programme") {
                        channelId = parser.getAttributeValue(null, "channel").orEmpty().trim()
                        startEpoch = parseXmltvEpoch(
                            parser.getAttributeValue(null, "start"),
                            dateFormatWithTz,
                            dateFormatUtc
                        )
                        endEpoch = parseXmltvEpoch(
                            parser.getAttributeValue(null, "stop"),
                            dateFormatWithTz,
                            dateFormatUtc
                        )
                        title = ""
                        description = ""
                        inProgramme = channelId.isNotEmpty() &&
                            startEpoch > 0L &&
                            endEpoch > startEpoch &&
                            endEpoch >= windowStartEpochSec &&
                            startEpoch <= windowEndEpochSec
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inProgramme) {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (title.isEmpty()) title = text
                                "desc" -> if (description.isEmpty()) description = text
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val closing = parser.name.orEmpty().lowercase(Locale.US)
                    if (closing == "programme") {
                        if (inProgramme && title.isNotEmpty()) {
                            programs.add(
                                EpgProgramEntity(
                                    accountId = accountId,
                                    epgChannelId = channelId,
                                    title = title,
                                    description = description,
                                    startEpochSec = startEpoch,
                                    endEpochSec = endEpoch
                                )
                            )
                        }
                        inProgramme = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        return programs
    }

    private fun parseXmltvEpoch(
        raw: String?,
        withTz: SimpleDateFormat,
        utcOnly: SimpleDateFormat
    ): Long {
        if (raw.isNullOrBlank()) return 0L
        val clean = raw.trim()
        return runCatching {
            val parsed = if (clean.contains(' ')) {
                withTz.parse(clean)
            } else {
                utcOnly.parse(clean.take(14))
            }
            (parsed?.time ?: 0L) / 1_000L
        }.getOrDefault(0L)
    }
}
