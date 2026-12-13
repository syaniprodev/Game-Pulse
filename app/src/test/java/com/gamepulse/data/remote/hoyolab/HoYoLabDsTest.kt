package com.gamepulse.data.remote.hoyolab

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoYoLabDsTest {

    @Test
    fun gen1MatchesDocumentedFormula() {
        assertEquals(
            "1700000000,abcdef,7154775712c3c6d6dc601216cce46950",
            HoYoLabDs.gen1(timestampSeconds = 1700000000, random = "abcdef", salt = "test")
        )
    }

    @Test
    fun gen2SortsQueryParametersByKey() {
        val query = linkedMapOf("server" to "os_asia", "role_id" to "123456789")
        assertEquals(
            "1700000000,123456,33e5239875e148d3461e96449e47f6d0",
            HoYoLabDs.gen2(
                timestampSeconds = 1700000000,
                random = 123456,
                salt = "test",
                query = query
            )
        )
    }

    @Test
    fun queryStringIsSortedRegardlessOfInsertionOrder() {
        assertEquals(
            "a=1&b=2",
            HoYoLabDs.queryString(linkedMapOf("b" to "2", "a" to "1"))
        )
    }

    @Test
    fun gen1RandomIsSixLowerCaseLetters() {
        val value = HoYoLabDs.gen1Random(Random(7))
        assertEquals(6, value.length)
        assertTrue(value.all { it in 'a'..'z' })
    }

    @Test
    fun gen2RandomStaysInDocumentedRange() {
        val random = Random(42)
        repeat(1_000) {
            val value = HoYoLabDs.gen2Random(random)
            assertTrue(value in 100001..200000 || value == 642367)
        }
    }
}
