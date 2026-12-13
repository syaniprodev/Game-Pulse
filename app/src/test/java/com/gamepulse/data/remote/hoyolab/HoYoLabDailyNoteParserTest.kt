package com.gamepulse.data.remote.hoyolab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoYoLabDailyNoteParserTest {

    private fun noteJson(
        retcode: Int = 0,
        message: String = "OK",
        current: Int = 57,
        max: Int = 200,
        recovery: String = "68245"
    ): String = """
        {
          "retcode": $retcode,
          "message": "$message",
          "data": {
            "current_resin": $current,
            "max_resin": $max,
            "resin_recovery_time": "$recovery",
            "expeditions": []
          }
        }
    """.trimIndent()

    @Test
    fun parsesResinFieldsAndIgnoresUnknownFields() {
        val note = successValue(HoYoLabDailyNoteParser.parse(noteJson()))
        assertEquals(57, note.currentResin)
        assertEquals(200, note.maxResin)
        assertEquals(68245L, note.resinRecoverySeconds)
    }

    @Test
    fun acceptsNumericRecoveryTime() {
        val body = """{"retcode":0,"data":{"current_resin":10,"max_resin":200,"resin_recovery_time":3600}}"""
        assertEquals(3600L, successValue(HoYoLabDailyNoteParser.parse(body)).resinRecoverySeconds)
    }

    private fun successValue(result: HoYoLabResult<HoYoLabDailyNote>): HoYoLabDailyNote =
        when (result) {
            is HoYoLabResult.Success -> result.value
            is HoYoLabResult.Failure -> throw AssertionError("Expected success, got ${result.error}")
        }

    @Test
    fun mapsLoginErrorToSessionExpired() {
        val result = HoYoLabDailyNoteParser.parse(noteJson(retcode = 10001, message = "Please login"))
        assertEquals(
            HoYoLabError.SessionExpired(10001),
            (result as HoYoLabResult.Failure).error
        )
    }

    @Test
    fun keepsOtherServerErrorsGeneric() {
        val result = HoYoLabDailyNoteParser.parse(noteJson(retcode = 10101, message = "Data error"))
        assertEquals(
            HoYoLabError.ServerRejected(10101, "Data error"),
            (result as HoYoLabResult.Failure).error
        )
    }

    @Test
    fun rejectsMissingDataObject() {
        val result = HoYoLabDailyNoteParser.parse("""{"retcode":0,"message":"OK"}""")
        assertTrue((result as HoYoLabResult.Failure).error is HoYoLabError.MalformedResponse)
    }

    @Test
    fun rejectsCurrentResinAboveMaximum() {
        val result = HoYoLabDailyNoteParser.parse(noteJson(current = 250, max = 200))
        assertTrue((result as HoYoLabResult.Failure).error is HoYoLabError.MalformedResponse)
    }

    @Test
    fun rejectsNegativeRecoveryTime() {
        val result = HoYoLabDailyNoteParser.parse(noteJson(recovery = "-5"))
        assertTrue((result as HoYoLabResult.Failure).error is HoYoLabError.MalformedResponse)
    }

    @Test
    fun rejectsInvalidJson() {
        val result = HoYoLabDailyNoteParser.parse("not json")
        assertTrue((result as HoYoLabResult.Failure).error is HoYoLabError.MalformedResponse)
    }
}
