package com.gamepulse.data.backup

import com.gamepulse.data.GAME_NAMES
import com.gamepulse.data.SavedAccent
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.local.entity.ResourceSnapshotEntity
import com.gamepulse.data.local.entity.UpgradeTimerEntity
import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.model.requiredVillage
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class BackupPayload(
    val snapshots: List<ResourceSnapshotEntity>,
    val timers: List<UpgradeTimerEntity>,
    val settings: SavedSettings
)

class BackupFormatException(message: String) : Exception(message)

/**
 * Versioned JSON backup of local data. Restores never keep row ids: rows are upserted by
 * their natural keys so a backup cannot collide with or overwrite unrelated rows.
 */
object BackupCodec {
    const val FORMAT = "GamePulse backup"
    const val VERSION = 1
    const val MAX_BACKUP_CHARS = 2_000_000
    private const val MAX_ITEMS = 5_000
    private const val MAX_TEXT = 200
    private val HEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun encode(payload: BackupPayload, exportedAt: Long): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("exportedAt", exportedAt)
        root.put(
            "settings",
            JSONObject().apply {
                put("glassMode", payload.settings.glassMode ?: JSONObject.NULL)
                put("themeMode", payload.settings.themeMode ?: JSONObject.NULL)
                put(
                    "accents",
                    JSONObject().apply {
                        payload.settings.accents.forEach { (game, accent) ->
                            put(
                                game,
                                JSONObject().apply {
                                    put("primary", accent.primary)
                                    put("secondary", accent.secondary)
                                }
                            )
                        }
                    }
                )
            }
        )
        root.put(
            "resourceSnapshots",
            JSONArray().apply {
                payload.snapshots.forEach { snapshot ->
                    put(
                        JSONObject().apply {
                            put("game", snapshot.game)
                            put("resourceType", snapshot.resourceType)
                            put("currentValue", snapshot.currentValue)
                            put("maximumValue", snapshot.maximumValue)
                            put("observedAt", snapshot.observedAt)
                            put("regenerationIntervalSeconds", snapshot.regenerationIntervalSeconds)
                            put("sourceId", snapshot.sourceId)
                            put("syncStatus", snapshot.syncStatus)
                        }
                    )
                }
            }
        )
        root.put(
            "upgradeTimers",
            JSONArray().apply {
                payload.timers.forEach { timer ->
                    put(
                        JSONObject().apply {
                            put("accountId", timer.accountId ?: JSONObject.NULL)
                            put("villageType", timer.villageType ?: JSONObject.NULL)
                            put("category", timer.category)
                            put("itemName", timer.itemName)
                            put("levelBefore", timer.levelBefore ?: JSONObject.NULL)
                            put("levelTarget", timer.levelTarget ?: JSONObject.NULL)
                            put("startedAt", timer.startedAt ?: JSONObject.NULL)
                            put("finishAt", timer.finishAt)
                            put("importedAt", timer.importedAt ?: JSONObject.NULL)
                            put("updatedAt", timer.updatedAt)
                            put("sourceId", timer.sourceId)
                            put("confidence", timer.confidence)
                        }
                    )
                }
            }
        )
        return root.toString()
    }

    fun decode(text: String): BackupPayload {
        if (text.length > MAX_BACKUP_CHARS) throw BackupFormatException("File backup terlalu besar.")
        val root = try {
            JSONObject(text)
        } catch (e: JSONException) {
            throw BackupFormatException("JSON backup tidak valid.")
        }
        try {
            if (root.requireString("format") != FORMAT) throw BackupFormatException("Format backup tidak dikenal.")
            if (root.requireLong("version") != VERSION.toLong()) throw BackupFormatException("Versi backup tidak didukung.")
            return BackupPayload(
                snapshots = root.optJSONArray("resourceSnapshots")?.let(::decodeSnapshots) ?: emptyList(),
                timers = root.optJSONArray("upgradeTimers")?.let(::decodeTimers) ?: emptyList(),
                settings = root.optJSONObject("settings")?.let(::decodeSettings) ?: SavedSettings()
            )
        } catch (e: JSONException) {
            throw BackupFormatException("Struktur backup tidak valid.")
        }
    }

    private fun decodeSettings(obj: JSONObject): SavedSettings {
        val accents = mutableMapOf<String, SavedAccent>()
        val accentsObj = obj.optJSONObject("accents")
        if (accentsObj != null) {
            GAME_NAMES.forEach { game ->
                val accent = accentsObj.optJSONObject(game) ?: return@forEach
                accents[game] = SavedAccent(
                    primary = accent.requireHex("primary"),
                    secondary = accent.requireHex("secondary")
                )
            }
        }
        return SavedSettings(
            glassMode = obj.optStringOrNull("glassMode"),
            themeMode = obj.optStringOrNull("themeMode"),
            accents = accents
        )
    }

    private fun decodeSnapshots(array: JSONArray): List<ResourceSnapshotEntity> {
        if (array.length() > MAX_ITEMS) throw BackupFormatException("Terlalu banyak snapshot resource.")
        val seen = mutableSetOf<Pair<String, String>>()
        return (0 until array.length()).map { index ->
            val obj = array.getJSONObject(index)
            val game = obj.requireEnum("game", Game.entries.map { it.name })
            val resourceType = obj.requireEnum("resourceType", ResourceType.entries.map { it.name })
            val current = obj.requireLong("currentValue")
            val maximum = obj.requireLong("maximumValue")
            val observedAt = obj.requireLong("observedAt")
            val interval = obj.requireLong("regenerationIntervalSeconds")
            val syncStatus = obj.requireEnum("syncStatus", SyncStatus.entries.map { it.name })
            if (current < 0 || maximum <= 0 || current > maximum || maximum > Int.MAX_VALUE) {
                throw BackupFormatException("Nilai resource tidak valid.")
            }
            if (observedAt <= 0 || interval < 1) throw BackupFormatException("Waktu atau interval resource tidak valid.")
            if (!seen.add(game to resourceType)) throw BackupFormatException("Snapshot $game/$resourceType duplikat.")
            ResourceSnapshotEntity(
                id = 0,
                game = game,
                resourceType = resourceType,
                currentValue = current.toInt(),
                maximumValue = maximum.toInt(),
                observedAt = observedAt,
                regenerationIntervalSeconds = interval,
                sourceId = obj.requireString("sourceId"),
                syncStatus = syncStatus
            )
        }
    }

    private fun decodeTimers(array: JSONArray): List<UpgradeTimerEntity> {
        if (array.length() > MAX_ITEMS) throw BackupFormatException("Terlalu banyak timer upgrade.")
        val seen = mutableSetOf<Triple<String, String, String>>()
        return (0 until array.length()).map { index ->
            val obj = array.getJSONObject(index)
            val category = obj.requireEnum("category", UpgradeCategory.entries.map { it.name })
            val villageType = obj.optStringOrNull("villageType")?.also { value ->
                if (value !in VillageType.entries.map { it.name }) throw BackupFormatException("villageType tidak dikenal.")
                val required = UpgradeCategory.valueOf(category).requiredVillage()
                if (required != null && value != required.name) {
                    throw BackupFormatException("Kategori $category tidak cocok dengan $value.")
                }
            }
            val itemName = obj.requireString("itemName")
            val levelBefore = obj.optIntOrNull("levelBefore")
            val levelTarget = obj.optIntOrNull("levelTarget")
            if ((levelBefore != null && levelBefore < 0) || (levelTarget != null && levelTarget < 0)) {
                throw BackupFormatException("Level timer tidak valid.")
            }
            val finishAt = obj.requireLong("finishAt")
            val updatedAt = obj.requireLong("updatedAt")
            if (finishAt <= 0 || updatedAt <= 0) throw BackupFormatException("Waktu timer tidak valid.")
            if (!seen.add(Triple(villageType ?: "", category, itemName))) {
                throw BackupFormatException("Timer $itemName duplikat.")
            }
            UpgradeTimerEntity(
                id = 0,
                accountId = obj.optStringOrNull("accountId"),
                villageType = villageType,
                category = category,
                itemName = itemName,
                levelBefore = levelBefore,
                levelTarget = levelTarget,
                startedAt = obj.optLongOrNull("startedAt"),
                finishAt = finishAt,
                importedAt = obj.optLongOrNull("importedAt"),
                updatedAt = updatedAt,
                sourceId = obj.requireString("sourceId"),
                confidence = obj.requireEnum("confidence", TimerConfidence.entries.map { it.name })
            )
        }
    }

    private fun JSONObject.requireString(key: String, maxLength: Int = MAX_TEXT): String {
        val value = get(key)
        if (value !is String || value.isBlank() || value.length > maxLength) {
            throw BackupFormatException("Field $key tidak valid.")
        }
        return value
    }

    private fun JSONObject.optStringOrNull(key: String, maxLength: Int = MAX_TEXT): String? =
        if (isNull(key)) null else requireString(key, maxLength)

    private fun JSONObject.requireLong(key: String): Long {
        val value = get(key)
        if (value !is Int && value !is Long) throw BackupFormatException("Field $key harus angka bulat.")
        return (value as Number).toLong()
    }

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (isNull(key)) null else requireLong(key)

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (isNull(key)) return null
        val value = requireLong(key)
        if (value < Int.MIN_VALUE || value > Int.MAX_VALUE) throw BackupFormatException("Field $key di luar rentang.")
        return value.toInt()
    }

    private fun JSONObject.requireEnum(key: String, allowed: Collection<String>): String {
        val value = requireString(key)
        if (value !in allowed) throw BackupFormatException("Nilai $key tidak dikenal.")
        return value
    }

    private fun JSONObject.requireHex(key: String): String {
        val value = requireString(key, maxLength = 7)
        if (!HEX.matches(value)) throw BackupFormatException("Warna $key tidak valid.")
        return value
    }
}
