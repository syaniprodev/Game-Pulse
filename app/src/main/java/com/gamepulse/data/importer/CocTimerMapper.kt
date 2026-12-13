package com.gamepulse.data.importer

import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import com.gamepulse.domain.model.requiredVillage
import java.time.Instant

/**
 * Maps discovered export entries to local timers.
 *
 * Names and villages come from the cross-checked catalog. Categories come from the confirmed
 * export section type. A missing catalog row stays explicit and lowers confidence.
 */
fun CocExportSection.toUpgradeTimers(
    villageType: VillageType,
    importedAt: Instant,
    exportedAt: Instant? = null,
    sourceId: String = COC_EXPORT_SOURCE_ID
): List<UpgradeTimer> {
    val timerBase = exportedAt ?: importedAt
    val category = categoryFor(villageType)
    val occurrences = mutableMapOf<Int, Int>()
    val totals = entries.groupingBy { it.dataId }.eachCount()
    return entries.map { entry ->
        val occurrence = (occurrences[entry.dataId] ?: 0) + 1
        occurrences[entry.dataId] = occurrence
        val catalogItem = CocDataCatalog.item(entry.dataId)
        val baseName = buildString {
            append(catalogItem?.name ?: "Data #${entry.dataId}")
            if (path.isNotEmpty()) {
                append(" · ")
                append(key)
            }
        }
        UpgradeTimer(
            villageType = villageType,
            category = category,
            itemName = if (totals.getValue(entry.dataId) > 1) "$baseName ($occurrence)" else baseName,
            levelTarget = entry.level,
            finishAt = timerBase.plusSeconds(entry.remainingSeconds),
            importedAt = importedAt,
            updatedAt = importedAt,
            sourceId = sourceId,
            confidence = if (catalogItem == null || exportedAt == null) {
                TimerConfidence.LOW
            } else {
                TimerConfidence.MEDIUM
            }
        )
    }
}

fun CocExportSection.suggestedVillage(): VillageType? {
    val fromCatalog = entries.mapNotNull { CocDataCatalog.item(it.dataId)?.village }.toSet()
    if (fromCatalog.size == 1) return fromCatalog.single()
    if (fromCatalog.size > 1) return null
    val section = path.lastOrNull()?.lowercase() ?: return null
    return when {
        section.endsWith("2") -> VillageType.BUILDER_BASE
        section in HOME_SECTIONS -> VillageType.HOME_VILLAGE
        else -> null
    }
}

/**
 * Returns the category of this section that cannot live in [villageType], or null when the
 * assignment is valid. Used to reject e.g. a Pet House section assigned to Builder Base before
 * the domain invariant throws during timer construction.
 */
fun CocExportSection.incompatibleCategory(villageType: VillageType): UpgradeCategory? {
    val category = categoryFor(villageType)
    return category.takeIf {
        it.requiredVillage()?.let { required -> required != villageType } == true
    }
}

fun CocExportSection.categoryFor(villageType: VillageType): UpgradeCategory {
    val section = path.lastOrNull()?.lowercase() ?: return UpgradeCategory.OTHER
    return when {
        section == "pets" -> UpgradeCategory.PET_HOUSE
        villageType == VillageType.BUILDER_BASE && section.startsWith("units") -> UpgradeCategory.STAR_LABORATORY
        villageType == VillageType.BUILDER_BASE -> UpgradeCategory.MASTER_BUILDER
        section in LAB_SECTIONS -> UpgradeCategory.LABORATORY
        section in BUILDER_SECTIONS -> UpgradeCategory.BUILDER
        else -> UpgradeCategory.OTHER
    }
}

private val HOME_SECTIONS = setOf(
    "buildings", "traps", "heroes", "units", "spells", "siege_machines", "pets"
)
private val LAB_SECTIONS = setOf("units", "spells", "siege_machines")
private val BUILDER_SECTIONS = setOf("buildings", "traps", "heroes")
