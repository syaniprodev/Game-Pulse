package com.gamepulse.ui

import com.gamepulse.ui.util.parseHexColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HexColorTest {
    @Test
    fun parsesSixDigitHexWithPrefix() {
        assertEquals(0xFFE8B65CL, parseHexColor("#E8B65C"))
    }

    @Test
    fun parsesWithoutPrefixAndLowercase() {
        assertEquals(0xFF4FD0C3L, parseHexColor("4fd0c3"))
    }

    @Test
    fun rejectsWrongLength() {
        assertNull(parseHexColor("#FFF"))
        assertNull(parseHexColor("#E8B65CAA"))
        assertNull(parseHexColor(""))
    }

    @Test
    fun rejectsNonHexDigits() {
        assertNull(parseHexColor("#GGGGGG"))
        assertNull(parseHexColor("#E8B65Z"))
        assertNull(parseHexColor("-FFFFF"))
    }
}
