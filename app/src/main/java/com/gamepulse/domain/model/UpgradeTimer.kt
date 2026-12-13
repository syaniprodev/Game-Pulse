package com.gamepulse.domain.model

import java.time.Instant

enum class VillageType {
    HOME_VILLAGE,
    BUILDER_BASE
}

enum class UpgradeCategory {
    BUILDER,
    LABORATORY,
    PET_HOUSE,
    MASTER_BUILDER,
    STAR_LABORATORY,
    OTHER
}

fun UpgradeCategory.requiredVillage(): VillageType? = when (this) {
    UpgradeCategory.BUILDER,
    UpgradeCategory.LABORATORY,
    UpgradeCategory.PET_HOUSE -> VillageType.HOME_VILLAGE
    UpgradeCategory.MASTER_BUILDER,
    UpgradeCategory.STAR_LABORATORY -> VillageType.BUILDER_BASE
    UpgradeCategory.OTHER -> null
}

enum class TimerConfidence {
    HIGH,
    MEDIUM,
    LOW,
    UNKNOWN
}

data class UpgradeTimer(
    val id: Long = 0L,
    val accountId: String? = null,
    val villageType: VillageType? = null,
    val category: UpgradeCategory,
    val itemName: String,
    val levelBefore: Int? = null,
    val levelTarget: Int? = null,
    val startedAt: Instant? = null,
    val finishAt: Instant,
    val importedAt: Instant? = null,
    val updatedAt: Instant,
    val sourceId: String,
    val confidence: TimerConfidence = TimerConfidence.UNKNOWN
) {
    init {
        require(itemName.isNotBlank()) { "itemName must not be blank" }
        require(sourceId.isNotBlank()) { "sourceId must not be blank" }
        require(levelBefore == null || levelBefore >= 0) { "levelBefore must not be negative" }
        require(levelTarget == null || levelTarget >= 0) { "levelTarget must not be negative" }
        val requiredVillage = category.requiredVillage()
        require(requiredVillage == null || villageType == requiredVillage) {
            "$category belongs to $requiredVillage"
        }
    }
}
