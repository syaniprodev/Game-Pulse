package com.gamepulse.domain.reminder

import com.gamepulse.domain.model.Game
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.model.VillageType
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlannerTest {

    private val now: Instant = Instant.parse("2026-01-01T00:00:00Z")

    private fun snapshot(
        current: Int,
        maximum: Int = 200,
        intervalMinutes: Long = 8
    ) = ResourceSnapshot(
        game = Game.GENSHIN,
        resourceType = ResourceType.ORIGINAL_RESIN,
        currentValue = current,
        maximumValue = maximum,
        observedAt = now,
        regenerationInterval = Duration.ofMinutes(intervalMinutes),
        sourceId = "test"
    )

    private fun timer(id: Long = 7L, finishAt: Instant) = UpgradeTimer(
        id = id,
        villageType = VillageType.HOME_VILLAGE,
        category = UpgradeCategory.BUILDER,
        itemName = "Archer Tower",
        finishAt = finishAt,
        updatedAt = now,
        sourceId = "manual"
    )

    @Test
    fun `thresholds are derived from the absolute timestamp`() {
        val reminders = ReminderPlanner.plan(listOf(snapshot(current = 100)), emptyList(), now)

        assertEquals(listOf(80, 90, 100), reminders.map { it.key.substringAfterLast(':').toInt() })
        assertEquals(
            listOf(
                now.plusSeconds(60 * 480),
                now.plusSeconds(80 * 480),
                now.plusSeconds(100 * 480)
            ),
            reminders.map { it.triggerAt }
        )
    }

    @Test
    fun `reached thresholds are skipped`() {
        val reminders = ReminderPlanner.plan(listOf(snapshot(current = 170)), emptyList(), now)

        assertEquals(listOf("90", "100"), reminders.map { it.key.substringAfterLast(':') })
        assertEquals(now.plusSeconds(10 * 480), reminders.first().triggerAt)
    }

    @Test
    fun `full resource plans no reminder`() {
        assertTrue(ReminderPlanner.plan(listOf(snapshot(current = 200)), emptyList(), now).isEmpty())
    }

    @Test
    fun `future timer plans completion at finishAt`() {
        val finishAt = now.plus(Duration.ofHours(1))
        val reminders = ReminderPlanner.plan(emptyList(), listOf(timer(finishAt = finishAt)), now)

        assertEquals(1, reminders.size)
        assertEquals(ReminderKind.TIMER_COMPLETE, reminders.single().kind)
        assertEquals(finishAt, reminders.single().triggerAt)
    }

    @Test
    fun `past timer and unsaved timer are skipped`() {
        val reminders = ReminderPlanner.plan(
            emptyList(),
            listOf(
                timer(id = 1L, finishAt = now.minusSeconds(1)),
                timer(id = 0L, finishAt = now.plusSeconds(60))
            ),
            now
        )

        assertTrue(reminders.isEmpty())
    }

    @Test
    fun `request codes are stable across replans and unique within a plan`() {
        val snapshots = listOf(snapshot(current = 100))
        val timers = listOf(timer(finishAt = now.plusSeconds(3600)))
        val first = ReminderPlanner.plan(snapshots, timers, now)
        val second = ReminderPlanner.plan(snapshots, timers, now)

        assertEquals(first.map { it.requestCode }, second.map { it.requestCode })
        assertEquals(first.size, first.map { it.requestCode }.distinct().size)
        assertEquals(first.size, first.map { it.key }.distinct().size)
    }
}
