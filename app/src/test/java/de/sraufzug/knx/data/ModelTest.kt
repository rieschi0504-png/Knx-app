package de.sraufzug.knx.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelTest {
    @Test
    fun centralAddresses() {
        assertTrue(isValidGaInput(GaKey.CENTRAL, "1/0/0"))
        assertTrue(isValidGaInput(GaKey.CENTRAL, "1/0/0, 1/0/1"))
        assertFalse(isValidGaInput(GaKey.CENTRAL, "1/0/0, x"))
        assertFalse(isValidGaInput(GaKey.SWITCH, "1/0/0, 1/0/1"))

        val d = Device(type = DeviceType.SWITCH, ga = mapOf(GaKey.SWITCH to "1/1/1", GaKey.CENTRAL to "1/0/0,1/0/1"))
        assertEquals(listOf(0x0800, 0x0801), d.centralAddresses())
        assertTrue(0x0800 in d.allAddresses())
        assertTrue(0x0901 in d.allAddresses())
    }
}
