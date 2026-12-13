package com.gamepulse.data.importer

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import org.json.JSONTokener
import kotlin.math.isFinite

const val COC_EXPORT_SOURCE_ID = "coc-export"

data class CocExportEntry(
    val dataId: Int,
    val level: Int?,
    val count: Int?,
    val remainingSeconds: Long
)

data class CocExportSection(
    val path: List<String>,
    val entries: List<CocExportEntry>
) {
    val key: String get() = path.joinToString("/").ifEmpty { ROOT_SECTION }

    companion object {
        const val ROOT_SECTION = "(root)"
    }
}

data class CocExportPreview(
    val parserVersion: Int,
    val exportedAt: Instant?,
    val sections: List<CocExportSection>,
    val totalEntries: Int,
    val ignoredEntries: Int,
    val unknownEntryKeys: Set<String>
)

sealed interface CocImportError {
    data object InvalidJson : CocImportError

    data object EmptyDocument : CocImportError

    data object NoEntries : CocImportError

    data object TooManyEntries : CocImportError

    data object TooLarge : CocImportError

    data object TooDeep : CocImportError

    data class InvalidEntry(
        val path: String,
        val field: String,
        val reason: String
    ) : CocImportError
}

sealed interface CocParseResult {
    data class Success(val preview: CocExportPreview) : CocParseResult

    data class Failure(val error: CocImportError) : CocParseResult
}

/**
 * Structural parser for the in-game Clash of Clans data export.
 *
 * The official export schema is undocumented and has no guaranteed version field, so this
 * parser never depends on top-level section names. It discovers entry objects by the
 * confirmed fields `data`, `lvl`, `cnt`, and `timer` and keeps their JSON path so the user
 * can assign each section to Home Village or Builder Base before import.
 */
class CocExportParser(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val maxDepth: Int = DEFAULT_MAX_DEPTH,
    private val maxChars: Int = DEFAULT_MAX_CHARS
) {
    fun parse(json: String): CocParseResult {
        if (json.length > maxChars) return CocParseResult.Failure(CocImportError.TooLarge)
        val text = json.trim()
        if (text.isEmpty()) return CocParseResult.Failure(CocImportError.EmptyDocument)
        val tokener = JSONTokener(text)
        val root = try {
            tokener.nextValue()
        } catch (e: JSONException) {
            return CocParseResult.Failure(CocImportError.InvalidJson)
        }
        val trailing = try {
            tokener.nextClean()
        } catch (e: JSONException) {
            return CocParseResult.Failure(CocImportError.InvalidJson)
        }
        if (trailing != '\u0000' || (root !is JSONObject && root !is JSONArray)) {
            return CocParseResult.Failure(CocImportError.InvalidJson)
        }
        val exportedAt = if (root is JSONObject && root.has("timestamp")) {
            val seconds = root.opt("timestamp").asLongOrNull()
                ?.takeIf { it in 0..MAX_EXPORT_EPOCH_SECONDS }
                ?: return CocParseResult.Failure(
                    CocImportError.InvalidEntry(
                        CocExportSection.ROOT_SECTION,
                        "timestamp",
                        "must be a non-negative integer"
                    )
                )
            Instant.ofEpochSecond(seconds)
        } else {
            null
        }

        val collector = Collector()
        val error = walk(root, emptyList(), depth = 0, collector)
        if (error != null) return CocParseResult.Failure(error)
        if (collector.totalEntries == 0) return CocParseResult.Failure(CocImportError.NoEntries)

        val sections = collector.entries
            .groupBy({ it.first }, { it.second })
            .map { (path, entries) -> CocExportSection(path, entries) }
            .sortedBy { it.key }

        return CocParseResult.Success(
            CocExportPreview(
                parserVersion = PARSER_VERSION,
                exportedAt = exportedAt,
                sections = sections,
                totalEntries = collector.totalEntries,
                ignoredEntries = collector.totalEntries - sections.sumOf { it.entries.size },
                unknownEntryKeys = collector.unknownEntryKeys
            )
        )
    }

    private fun walk(
        value: Any?,
        path: List<String>,
        depth: Int,
        collector: Collector
    ): CocImportError? {
        if (depth > maxDepth) return CocImportError.TooDeep
        return when (value) {
            is JSONObject -> walkObject(value, path, depth, collector)
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    walk(value.opt(index), path, depth + 1, collector)?.let { return it }
                }
                null
            }
            else -> null
        }
    }

    private fun walkObject(
        value: JSONObject,
        path: List<String>,
        depth: Int,
        collector: Collector
    ): CocImportError? {
        val keys = value.keys().asSequence().toList().sorted()
        val entryLike = keys.any { it in ENTRY_FIELDS }
        if (entryLike) {
            val section = path.joinToString("/").ifEmpty { CocExportSection.ROOT_SECTION }
            if (!value.has("data")) {
                return CocImportError.InvalidEntry(section, "data", "missing required entry field")
            }
            val dataId = value.opt("data").asLongOrNull()
                ?.takeIf { it in 0L..Int.MAX_VALUE.toLong() }
                ?: return CocImportError.InvalidEntry(section, "data", "must be a non-negative integer")
            val level = value.opt("lvl").optionalInt().getOrElse {
                return CocImportError.InvalidEntry(section, "lvl", "must be a non-negative integer")
            }
            val count = value.opt("cnt").optionalInt().getOrElse {
                return CocImportError.InvalidEntry(section, "cnt", "must be a non-negative integer")
            }
            val timer = value.opt("timer").optionalLong().getOrElse {
                return CocImportError.InvalidEntry(section, "timer", "must be a non-negative integer")
            }
            if (timer != null && timer > MAX_TIMER_SECONDS) {
                return CocImportError.InvalidEntry(section, "timer", "exceeds supported maximum")
            }

            collector.totalEntries++
            if (collector.totalEntries > maxEntries) return CocImportError.TooManyEntries
            collector.unknownEntryKeys += keys.filterNot { it in ENTRY_FIELDS }
            if (timer != null && timer > 0) {
                collector.entries += path to CocExportEntry(
                    dataId = dataId.toInt(),
                    level = level,
                    count = count,
                    remainingSeconds = timer
                )
            }
            return null
        }

        for (key in keys) {
            walk(value.opt(key), path + key, depth + 1, collector)?.let { return it }
        }
        return null
    }

    private class Collector {
        val entries = mutableListOf<Pair<List<String>, CocExportEntry>>()
        val unknownEntryKeys = linkedSetOf<String>()
        var totalEntries = 0
    }

    private fun Any?.optionalInt(): Result<Int?> {
        if (isAbsent) return Result.success(null)
        val parsed = asLongOrNull()?.takeIf { it in 0L..Int.MAX_VALUE.toLong() }
            ?: return Result.failure(IllegalArgumentException("not a non-negative integer"))
        return Result.success(parsed.toInt())
    }

    private fun Any?.optionalLong(): Result<Long?> {
        if (isAbsent) return Result.success(null)
        val parsed = asLongOrNull()?.takeIf { it >= 0 }
            ?: return Result.failure(IllegalArgumentException("not a non-negative integer"))
        return Result.success(parsed)
    }

    private fun Any?.asLongOrNull(): Long? = when (this) {
        is Int -> toLong()
        is Long -> this
        is Short -> toLong()
        is Byte -> toLong()
        is Double -> if (isFinite() && this % 1.0 == 0.0 && this in LONG_RANGE) toLong() else null
        is Float -> if (isFinite() && this % 1.0f == 0.0f && toDouble() in LONG_RANGE) toLong() else null
        else -> null
    }

    private val Any?.isAbsent: Boolean
        get() = this == null || this == JSONObject.NULL

    companion object {
        const val PARSER_VERSION = 1
        const val DEFAULT_MAX_ENTRIES = 5000
        const val DEFAULT_MAX_DEPTH = 64
        const val DEFAULT_MAX_CHARS = 2_000_000
        const val MAX_TIMER_SECONDS = 10L * 365 * 24 * 60 * 60
        const val MAX_EXPORT_EPOCH_SECONDS = 253402300799L

        private val ENTRY_FIELDS = setOf("data", "lvl", "cnt", "timer")
        private val LONG_RANGE = Long.MIN_VALUE.toDouble()..Long.MAX_VALUE.toDouble()
    }
}
