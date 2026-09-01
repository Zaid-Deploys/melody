package com.aura.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parse correctly converts standard LRC text to timestamped lines`() {
        val sampleLrc = """
            [00:12.00] Line one text
            [01:05.50] Line two text
            [00:04.20] Introductory line
        """.trimIndent()

        val parsed = LrcParser.parse(sampleLrc)

        assertEquals(3, parsed.size)
        // Verify chronological sorting by timestamp
        assertEquals(4200L, parsed[0].timestampMs)
        assertEquals("Introductory line", parsed[0].text)

        assertEquals(12000L, parsed[1].timestampMs)
        assertEquals("Line one text", parsed[1].text)

        assertEquals(65500L, parsed[2].timestampMs)
        assertEquals("Line two text", parsed[2].text)
    }

    @Test
    fun `parse handles empty or blank string gracefully`() {
        val parsed = LrcParser.parse("   ")
        assertEquals(0, parsed.size)
    }
}
