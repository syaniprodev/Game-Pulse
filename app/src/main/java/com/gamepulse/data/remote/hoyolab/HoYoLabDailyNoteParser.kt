package com.gamepulse.data.remote.hoyolab

import org.json.JSONException
import org.json.JSONObject

/**
 * Parses the Genshin daily-note payload.
 *
 * Required fields: retcode, data.current_resin, data.max_resin, data.resin_recovery_time.
 * Unknown fields are ignored. A non-zero retcode is a server error, never a valid note.
 */
object HoYoLabDailyNoteParser {

    fun parse(body: String): HoYoLabResult<HoYoLabDailyNote> {
        val root = try {
            JSONObject(body)
        } catch (e: JSONException) {
            return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("Response bukan JSON yang valid.")
            )
        }

        if (!root.has("retcode")) {
            return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("Field retcode tidak ada.")
            )
        }
        val retcode = root.optInt("retcode", Int.MIN_VALUE)
        if (retcode != 0) {
            return HoYoLabResult.Failure(serverError(retcode, root.optString("message")))
        }

        val data = root.optJSONObject("data")
            ?: return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("Field data tidak ada.")
            )

        val currentResin = data.optInt("current_resin", -1)
        if (currentResin < 0) {
            return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("current_resin tidak valid.")
            )
        }
        val maxResin = data.optInt("max_resin", -1)
        if (maxResin <= 0) {
            return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("max_resin tidak valid.")
            )
        }
        if (currentResin > maxResin) {
            return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("current_resin melebihi max_resin.")
            )
        }
        val recoverySeconds = parseSeconds(data.opt("resin_recovery_time"))
            ?: return HoYoLabResult.Failure(
                HoYoLabError.MalformedResponse("resin_recovery_time tidak valid.")
            )

        return HoYoLabResult.Success(
            HoYoLabDailyNote(
                currentResin = currentResin,
                maxResin = maxResin,
                resinRecoverySeconds = recoverySeconds
            )
        )
    }

    private fun serverError(retcode: Int, message: String): HoYoLabError {
        // 10001 is the documented "Please login" response for this endpoint.
        return if (retcode == 10001 || retcode == -100) {
            HoYoLabError.SessionExpired(retcode)
        } else {
            HoYoLabError.ServerRejected(retcode, message.ifBlank { "Kode $retcode" })
        }
    }

    private fun parseSeconds(raw: Any?): Long? {
        val value = when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull()
            else -> null
        } ?: return null
        return value.takeIf { it >= 0 }
    }
}
