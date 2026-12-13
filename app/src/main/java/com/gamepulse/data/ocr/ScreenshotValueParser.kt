package com.gamepulse.data.ocr

import com.gamepulse.domain.model.ResourceType

data class ScreenshotCandidate(
    val value: Int,
    val maximum: Int?,
    val rawLine: String
)

data class ScreenshotParseResult(
    val candidates: List<ScreenshotCandidate> = emptyList(),
    val crystal: Int? = null,
    val notes: List<String> = emptyList()
) {
    val hasCandidates: Boolean get() = candidates.isNotEmpty()
}

/**
 * Extracts a resource value from OCR text. It is deliberately conservative:
 * a line must contain the resource label (or directly follow one), and
 * ambiguous lines are skipped. Nothing is saved here; the caller must show
 * the candidates for confirmation.
 */
object ScreenshotValueParser {
    const val MAX_CANDIDATES = 3

    private val PAIR = Regex("(?<![\\d-])(\\d{1,4})\\s*/\\s*(\\d{1,4})(?![\\d])")
    private val TIME = Regex("\\d{1,3}:\\d{2}(?::\\d{2})?")
    private val PERCENT = Regex("\\d{1,3}\\s*%")
    private val NUMBER = Regex("(?<![\\d-])(\\d{1,6})(?![\\d:])")

    private val RESIN_LABELS = listOf("original resin", "resin")
    private val RESIN_EXCLUDED = listOf("condensed", "fragile", "transient")
    private val WAVEPLATE_LABELS = listOf("waveplate", "wave plate")

    fun parse(text: String, resourceType: ResourceType, configuredMaximum: Int): ScreenshotParseResult {
        require(configuredMaximum > 0) { "configuredMaximum must be positive" }
        val candidates = mutableListOf<ScreenshotCandidate>()
        val notes = mutableListOf<String>()
        var crystal: Int? = null
        var pendingLabel: String? = null

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val lower = line.lowercase()

            if (resourceType == ResourceType.WAVEPLATE && lower.contains("crystal")) {
                val value = crystalValue(line)
                when {
                    value == null -> notes += "Baris crystal tanpa angka: \"$line\"."
                    crystal == null -> crystal = value
                    crystal != value -> notes += "Beberapa nilai crystal terbaca; hanya yang pertama ditampilkan."
                }
                pendingLabel = null
                continue
            }

            val labels = when (resourceType) {
                ResourceType.ORIGINAL_RESIN -> RESIN_LABELS
                ResourceType.WAVEPLATE -> WAVEPLATE_LABELS
                ResourceType.WAVEPLATE_CRYSTAL -> listOf("crystal")
            }
            val isLabelLine = labels.any { lower.contains(it) } &&
                !(resourceType == ResourceType.ORIGINAL_RESIN && RESIN_EXCLUDED.any { lower.contains(it) })

            if (!isLabelLine) {
                val label = pendingLabel
                pendingLabel = null
                if (label != null) {
                    when (val parsed = extract(line)) {
                        is LineParse.Found -> addCandidate(
                            value = parsed.value.value,
                            maximum = parsed.value.maximum,
                            rawLine = "$label | $line",
                            configuredMaximum = configuredMaximum,
                            candidates = candidates,
                            notes = notes
                        )
                        is LineParse.Ambiguous -> notes += "Baris ambigu (${parsed.numbers.joinToString()}): \"$line\"."
                        LineParse.None -> Unit
                    }
                }
                continue
            }

            when (val parsed = extract(line)) {
                is LineParse.Found -> {
                    pendingLabel = null
                    addCandidate(
                        value = parsed.value.value,
                        maximum = parsed.value.maximum,
                        rawLine = line,
                        configuredMaximum = configuredMaximum,
                        candidates = candidates,
                        notes = notes
                    )
                }
                is LineParse.Ambiguous -> {
                    pendingLabel = null
                    notes += "Baris ambigu (${parsed.numbers.joinToString()}): \"$line\"."
                }
                LineParse.None -> pendingLabel = line
            }
        }

        return ScreenshotParseResult(
            candidates = candidates.take(MAX_CANDIDATES),
            crystal = crystal,
            notes = notes.distinct()
        )
    }

    private fun crystalValue(line: String): Int? {
        val clean = line.replace(TIME, " ").replace(PERCENT, " ")
        val pair = PAIR.find(clean)
        if (pair != null) return pair.groupValues[1].toIntOrNull()
        return NUMBER.findAll(clean).map { it.value.toInt() }.lastOrNull()
    }

    private fun extract(line: String): LineParse {
        val clean = line.replace(TIME, " ").replace(PERCENT, " ")
        val pair = PAIR.find(clean)
        if (pair != null) {
            return LineParse.Found(
                LineValue(
                    value = pair.groupValues[1].toInt(),
                    maximum = pair.groupValues[2].toIntOrNull()
                )
            )
        }
        val numbers = NUMBER.findAll(clean).map { it.value.toInt() }.toList()
        return when (numbers.size) {
            0 -> LineParse.None
            1 -> LineParse.Found(LineValue(numbers.single(), null))
            else -> LineParse.Ambiguous(numbers)
        }
    }

    private fun addCandidate(
        value: Int,
        maximum: Int?,
        rawLine: String,
        configuredMaximum: Int,
        candidates: MutableList<ScreenshotCandidate>,
        notes: MutableList<String>
    ) {
        if (value > configuredMaximum) {
            notes += "Nilai $value melebihi maksimum aplikasi $configuredMaximum; diabaikan."
            return
        }
        if (maximum != null && maximum != configuredMaximum) {
            notes += "Maksimum di layar $maximum, konfigurasi aplikasi $configuredMaximum."
        }
        if (candidates.none { it.value == value }) {
            candidates += ScreenshotCandidate(value = value, maximum = maximum, rawLine = rawLine)
        }
    }
}

private data class LineValue(val value: Int, val maximum: Int?)

private sealed interface LineParse {
    data class Found(val value: LineValue) : LineParse
    data class Ambiguous(val numbers: List<Int>) : LineParse
    data object None : LineParse
}
