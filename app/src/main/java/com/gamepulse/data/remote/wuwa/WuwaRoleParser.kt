package com.gamepulse.data.remote.wuwa

import org.json.JSONException
import org.json.JSONObject

/**
 * Parses the Kuro launcher role payload for one region.
 *
 * The outer envelope carries a numeric code and a region-keyed map whose values
 * are JSON strings, so the Base object is parsed a second time. Unknown fields
 * are ignored. A non-zero code is a server error, never a valid role.
 */
object WuwaRoleParser {

    fun parse(body: String, region: WuwaRegion): WuwaResult<WuwaPlayerData> {
        val root = try {
            JSONObject(body)
        } catch (e: JSONException) {
            return failure("Response bukan JSON yang valid.")
        }

        if (!root.has("code")) {
            return failure("Field code tidak ada.")
        }
        val code = root.optInt("code", Int.MIN_VALUE)
        if (code != 0) {
            return WuwaResult.Failure(serverError(code, root.optString("message")))
        }

        val data = root.optJSONObject("data")
            ?: return failure("Field data tidak ada.")
        val regionPayload = data.optString(region.wireValue)
        if (regionPayload.isBlank()) {
            return failure("Data region ${region.wireValue} tidak ada.")
        }
        val regionJson = try {
            JSONObject(regionPayload)
        } catch (e: JSONException) {
            return failure("Data region ${region.wireValue} bukan JSON.")
        }
        val base = regionJson.optJSONObject("Base")
            ?: return failure("Field Base tidak ada.")

        val energy = base.optInt("Energy", -1)
        if (energy < 0) {
            return failure("Energy tidak valid.")
        }
        val maxEnergy = base.optInt("MaxEnergy", -1)
        if (maxEnergy <= 0) {
            return failure("MaxEnergy tidak valid.")
        }
        if (energy > maxEnergy) {
            return failure("Energy melebihi MaxEnergy.")
        }

        return WuwaResult.Success(
            WuwaPlayerData(
                energy = energy,
                maxEnergy = maxEnergy,
                storeEnergy = optionalLong(base, "StoreEnergy"),
                energyRecoverAtEpochMillis = optionalLong(base, "EnergyRecoverTime")?.takeIf { it > 0 },
                storeEnergyRecoverAtEpochMillis = optionalLong(base, "StoreEnergyRecoverTime")?.takeIf { it > 0 }
            )
        )
    }

    private fun optionalLong(obj: JSONObject, key: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optLong(key, -1L).takeIf { it >= 0 }
    }

    private fun serverError(code: Int, message: String): WuwaError {
        val detail = message.ifBlank { "Kode $code" }
        return when (code) {
            1001 -> WuwaError.InvalidToken(code, detail)
            1005 -> WuwaError.Retrying(code, detail)
            else -> WuwaError.ServerRejected(code, detail)
        }
    }

    private fun failure(detail: String): WuwaResult.Failure =
        WuwaResult.Failure(WuwaError.MalformedResponse(detail))
}
