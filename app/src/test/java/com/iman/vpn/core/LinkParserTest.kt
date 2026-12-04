package com.iman.vpn.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkParserTest {
    @Test fun acceptsSupportedSchemesAndDeduplicates() {
        val uri = "vless://id@example.com:443?security=tls#test"
        val parsed = LinkParser.parseInput("$uri\n$uri\nhttps://example.com/sub")
        assertEquals(1, parsed.size)
        assertEquals("VLESS", parsed.first().protocol)
    }
    @Test fun rejectsUnsupportedSchemes() { assertTrue(LinkParser.parseInput("ftp://example.com/file").isEmpty()) }
}
