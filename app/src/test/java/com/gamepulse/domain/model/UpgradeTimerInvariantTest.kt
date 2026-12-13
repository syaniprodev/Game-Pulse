package com.gamepulse.domain.model

import java.time.Instant
import org.junit.Assert.assertThrows
import org.junit.Test

class UpgradeTimerInvariantTest {
    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")

    @Test
    fun petHouseBelongsToHomeVillageOnly() {
        assertThrows(IllegalArgumentException::class.java) {
            timer(UpgradeCategory.PET_HOUSE, VillageType.BUILDER_BASE)
        }
        timer(UpgradeCategory.PET_HOUSE, VillageType.HOME_VILLAGE)
    }

    @Test
    fun builderBaseCategoriesRejectHomeVillage() {
        assertThrows(IllegalArgumentException::class.java) {
            timer(UpgradeCategory.MASTER_BUILDER, VillageType.HOME_VILLAGE)
        }
        assertThrows(IllegalArgumentException::class.java) {
            timer(UpgradeCategory.STAR_LABORATORY, VillageType.HOME_VILLAGE)
        }
    }

    @Test
    fun otherCategoryAcceptsEitherVillage() {
        timer(UpgradeCategory.OTHER, VillageType.HOME_VILLAGE)
        timer(UpgradeCategory.OTHER, VillageType.BUILDER_BASE)
    }

    private fun timer(category: UpgradeCategory, village: VillageType) = UpgradeTimer(
        villageType = village,
        category = category,
        itemName = "Test upgrade",
        finishAt = now.plusSeconds(60),
        updatedAt = now,
        sourceId = "test"
    )
}
