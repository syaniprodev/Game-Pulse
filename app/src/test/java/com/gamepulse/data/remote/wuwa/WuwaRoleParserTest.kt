package com.gamepulse.data.remote.wuwa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WuwaRoleParserTest {

    private fun regionPayload(
        energy: Int = 176,
        maxEnergy: Int = 240,
        energyRecoverTime: Long = 1760724777910L,
        storeEnergy: Long = 267L
    ): String =
        """{"Base":{"Name":"Miru.","Id":701929833,"Energy":$energy,"MaxEnergy":$maxEnergy,"StoreEnergy":$storeEnergy,"StoreEnergyRecoverTime":0,"EnergyRecoverTime":$energyRecoverTime},"BattlePass":{"Level":7}}"""

    private fun envelope(region: String = "Asia", inner: String = regionPayload()): String =
        """{"code":0,"message":"success","data":{"$region":"${inner.replace("\"", "\\\"")}"},"timestamp":1}"""

    @Test
    fun parsesDocumentedPayload() {
        val result = WuwaRoleParser.parse(envelope(), WuwaRegion.ASIA)

        assertTrue(result is WuwaResult.Success)
        val player = (result as WuwaResult.Success).value
        assertEquals(176, player.energy)
        assertEquals(240, player.maxEnergy)
        assertEquals(267L, checkNotNull(player.storeEnergy))
        assertEquals(1760724777910L, checkNotNull(player.energyRecoverAtEpochMillis))
        assertNull(player.storeEnergyRecoverAtEpochMillis)
    }

    @Test
    fun selectsRequestedRegion() {
        val result = WuwaRoleParser.parse(envelope(region = "Europe"), WuwaRegion.ASIA)

        assertTrue((result as WuwaResult.Failure).error is WuwaError.MalformedResponse)
    }

    @Test
    fun reportsInvalidToken() {
        val result = WuwaRoleParser.parse(
            """{"code":1001,"message":"invalid token","data":null}""",
            WuwaRegion.ASIA
        )

        assertEquals(
            WuwaError.InvalidToken(1001, "invalid token"),
            (result as WuwaResult.Failure).error
        )
    }

    @Test
    fun reportsRetryingCode() {
        val result = WuwaRoleParser.parse(
            """{"code":1005,"message":"retrying","data":null}""",
            WuwaRegion.ASIA
        )

        assertEquals(WuwaError.Retrying(1005, "retrying"), (result as WuwaResult.Failure).error)
    }

    @Test
    fun rejectsEnergyAboveMaximum() {
        val result = WuwaRoleParser.parse(
            envelope(inner = regionPayload(energy = 300, maxEnergy = 240)),
            WuwaRegion.ASIA
        )

        assertTrue((result as WuwaResult.Failure).error is WuwaError.MalformedResponse)
    }

    @Test
    fun rejectsMissingBase() {
        val result = WuwaRoleParser.parse(envelope(inner = """{"BattlePass":{}}"""), WuwaRegion.ASIA)

        assertTrue((result as WuwaResult.Failure).error is WuwaError.MalformedResponse)
    }

    @Test
    fun rejectsInvalidJson() {
        val result = WuwaRoleParser.parse("not json", WuwaRegion.ASIA)

        assertTrue((result as WuwaResult.Failure).error is WuwaError.MalformedResponse)
    }
}
