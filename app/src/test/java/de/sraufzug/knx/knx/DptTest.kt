package de.sraufzug.knx.knx

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DptTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test
    fun float2Encoding() {
        assertArrayEquals(bytes(0x0C, 0x33), Dpt.float2(21.5))
        assertArrayEquals(bytes(0x07, 0xD0), Dpt.float2(20.0))
        assertArrayEquals(bytes(0x86, 0x0C), Dpt.float2(-5.0))
        assertArrayEquals(bytes(0x00, 0x00), Dpt.float2(0.0))
    }

    @Test
    fun float2Decoding() {
        assertEquals(21.5, Dpt.decodeFloat2(bytes(0x0C, 0x33))!!, 0.001)
        assertEquals(-5.0, Dpt.decodeFloat2(bytes(0x86, 0x0C))!!, 0.001)
        assertEquals(1000.0, Dpt.decodeFloat2(Dpt.float2(1000.0))!!, 0.5)
        assertNull(Dpt.decodeFloat2(bytes(0x7F, 0xFF)))
    }

    @Test
    fun percent() {
        assertArrayEquals(bytes(0xFF), Dpt.percent(100f))
        assertArrayEquals(bytes(0x00), Dpt.percent(0f))
        assertEquals(100f, Dpt.decodePercent(bytes(0xFF))!!, 0.01f)
    }

    @Test
    fun sceneAndBool() {
        assertArrayEquals(bytes(0x00), Dpt.scene(1))
        assertArrayEquals(bytes(0x04), Dpt.scene(5))
        assertArrayEquals(bytes(0x01), Dpt.bool(true))
        assertEquals(true, Dpt.decodeBool(bytes(0x01)))
        assertEquals(false, Dpt.decodeBool(bytes(0x00)))
    }

    @Test
    fun groupAddresses() {
        assertEquals(0x0A03, GroupAddress.parse("1/2/3"))
        assertEquals("1/2/3", GroupAddress.format(0x0A03))
        assertEquals((3 shl 11) or 1000, GroupAddress.parse("3/1000"))
        assertNull(GroupAddress.parse("32/0/1"))
        assertNull(GroupAddress.parse("1/8/1"))
        assertNull(GroupAddress.parse("abc"))
        assertNull(GroupAddress.parse("0/0/0"))
    }

    @Test
    fun cemiWriteAndParse() {
        assertArrayEquals(
            bytes(0x11, 0x00, 0xBC, 0xE0, 0x00, 0x00, 0x0A, 0x03, 0x01, 0x00, 0x81),
            Cemi.groupWrite(0x0A03, Dpt.bool(true), small = true),
        )
        assertArrayEquals(
            bytes(0x11, 0x00, 0xBC, 0xE0, 0x00, 0x00, 0x0A, 0x03, 0x02, 0x00, 0x80, 0xFF),
            Cemi.groupWrite(0x0A03, Dpt.percent(100f), small = false),
        )
        assertArrayEquals(
            bytes(0x11, 0x00, 0xBC, 0xE0, 0x00, 0x00, 0x0A, 0x03, 0x01, 0x00, 0x00),
            Cemi.groupRead(0x0A03),
        )
        // GroupValueResponse 1/2/4 = 21,5 °C mit Zusatzinfo (2 Byte)
        val ind = bytes(0x29, 0x02, 0xAA, 0xBB, 0xBC, 0xE0, 0x11, 0x01, 0x0A, 0x04, 0x03, 0x00, 0x40, 0x0C, 0x33)
        val t = Cemi.parse(ind, 0)!!
        assertEquals(0x0A04, t.ga)
        assertEquals(true, t.isResponse)
        assertEquals(21.5, Dpt.decodeFloat2(t.data)!!, 0.001)
        // kleiner Wert (DPT 1) im APCI
        val small = Cemi.parse(bytes(0x29, 0x00, 0xBC, 0xE0, 0x11, 0x01, 0x0A, 0x03, 0x01, 0x00, 0x81), 0)!!
        assertEquals(true, Dpt.decodeBool(small.data))
        // GroupValueRead wird erkannt, hat aber keinen Wert
        val read = Cemi.parse(bytes(0x29, 0x00, 0xBC, 0xE0, 0x11, 0x01, 0x0A, 0x03, 0x01, 0x00, 0x00), 0)!!
        assertEquals(TelegramKind.READ, read.kind)
        assertEquals(false, read.hasValue)
        // Verschlüsseltes Telegramm (KNX Data Secure, APCI 0x3F1) wird als SECURE erkannt
        val secure = Cemi.parse(bytes(0x29, 0x00, 0xBC, 0xE0, 0x11, 0x01, 0x0A, 0x03, 0x05, 0x03, 0xF1, 0x10, 0x00, 0x00), 0)!!
        assertEquals(TelegramKind.SECURE, secure.kind)
        assertEquals(false, secure.hasValue)
        // Schreiben bleibt WRITE
        assertEquals(TelegramKind.WRITE, small.kind)
        // L_Data.con mit Fehler-Flag wird verworfen
        assertNull(Cemi.parse(bytes(0x2E, 0x00, 0xBD, 0xE0, 0x00, 0x00, 0x0A, 0x03, 0x01, 0x00, 0x81), 0))
    }
}
