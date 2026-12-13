package com.gamepulse.data.remote.hoyolab

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoYoLabCredentialsTest {

    @Test
    fun acceptsCurrentAndLegacyCookieNames() {
        assertTrue(HoYoLabCredentials.isValidCookie("ltuid_v2=1; ltoken_v2=2"))
        assertTrue(HoYoLabCredentials.isValidCookie("ltuid=1; ltoken=2"))
    }

    @Test
    fun rejectsCookieWithoutTokenOrUid() {
        assertFalse(HoYoLabCredentials.isValidCookie("ltuid_v2=1"))
        assertFalse(HoYoLabCredentials.isValidCookie("ltoken_v2=2"))
        assertFalse(HoYoLabCredentials.isValidCookie(""))
    }

    @Test
    fun uidPatternAcceptsEightToTenDigits() {
        assertTrue(HoYoLabCredentials.UID_PATTERN.matches("12345678"))
        assertTrue(HoYoLabCredentials.UID_PATTERN.matches("123456789"))
        assertTrue(HoYoLabCredentials.UID_PATTERN.matches("1234567890"))
        assertFalse(HoYoLabCredentials.UID_PATTERN.matches("1234567"))
        assertFalse(HoYoLabCredentials.UID_PATTERN.matches("1234abcd"))
    }
}
