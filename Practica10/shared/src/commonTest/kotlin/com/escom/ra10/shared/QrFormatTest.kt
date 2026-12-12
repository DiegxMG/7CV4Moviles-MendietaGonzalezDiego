package com.escom.ra10.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class QrFormatTest {
    private val token = "a".repeat(32)

    @Test fun parsesContent() {
        val r = QrFormat.parse("ESC10:1:C:duck")
        assertEquals(QrParse.Ok(QrPayload.ContentRef("duck")), r)
    }

    @Test fun parsesSession() {
        val r = QrFormat.parse("ESC10:1:S:abc123:$token")
        assertEquals(QrParse.Ok(QrPayload.SessionRef("abc123", token)), r)
    }

    @Test fun roundTrip() {
        assertEquals(QrParse.Ok(QrPayload.ContentRef("box")), QrFormat.parse(QrFormat.content("box")))
        assertEquals(QrParse.Ok(QrPayload.SessionRef("abc", token)), QrFormat.parse(QrFormat.session("abc", token)))
    }

    @Test fun rejectsUrls() {
        assertIs<QrParse.Invalid>(QrFormat.parse("http://evil.example/x"))
        assertIs<QrParse.Invalid>(QrFormat.parse("ESC10:1:C:http://evil"))
    }

    @Test fun rejectsMalformed() {
        listOf(null, "", "   ", "ESC10", "ESC10:2:C:duck", "ESC10:1:X:duck", "ESC10:1:C:du", "ESC10:1:C:duck:extra",
            "ESC10:1:S:abc:short", "ESC10:1:C:" + "a".repeat(200), "ESC10:1:C:../etc")
            .forEach { assertIs<QrParse.Invalid>(QrFormat.parse(it), "should reject: $it") }
    }
}
