package com.gamepulse.data.importer

import com.gamepulse.domain.model.TimerConfidence
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.VillageType
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CocExportParserTest {
    private val parser = CocExportParser()
    private val now: Instant = Instant.parse("2026-12-13T00:00:00Z")

    @Test
    fun parsesStructuralFixtureAndGroupsSections() {
        val result = parser.parse(fixture("structural_v1.json"))

        assertTrue(result is CocParseResult.Success)
        val preview = (result as CocParseResult.Success).preview
        assertEquals(CocExportParser.PARSER_VERSION, preview.parserVersion)
        assertEquals(Instant.ofEpochSecond(1797120000), preview.exportedAt)
        assertEquals(4, preview.totalEntries)
        assertEquals(1, preview.ignoredEntries)
        assertEquals(
            listOf("builderBase/buildings", "homeVillage/buildings", "homeVillage/pets"),
            preview.sections.map { it.key }
        )
        val building = preview.sections
            .first { it.key == "homeVillage/buildings" }
            .entries
            .single()
        assertEquals(1000001, building.dataId)
        assertEquals(5, building.level ?: -1)
        assertEquals(1, building.count ?: -1)
        assertEquals(3600L, building.remainingSeconds)
    }

    @Test
    fun mapsSectionEntriesToVillageTimers() {
        val section = CocExportSection(
            path = listOf("homeVillage", "pets"),
            entries = listOf(CocExportEntry(73000000, level = 1, count = 1, remainingSeconds = 1800))
        )
        val exportedAt = now.minusSeconds(600)

        val timer = section.toUpgradeTimers(VillageType.HOME_VILLAGE, now, exportedAt).single()

        assertEquals(VillageType.HOME_VILLAGE, timer.villageType)
        assertEquals(UpgradeCategory.PET_HOUSE, timer.category)
        assertEquals(exportedAt.plusSeconds(1800), timer.finishAt)
        assertEquals(now, timer.importedAt)
        assertEquals(COC_EXPORT_SOURCE_ID, timer.sourceId)
        assertEquals("L.A.S.S.I · homeVillage/pets", timer.itemName)
        assertEquals(TimerConfidence.MEDIUM, timer.confidence)
    }

    @Test
    fun idleCountsDoNotCreateTimersOrMultiplyATimedRow() {
        val result = parser.parse(
            """{"buildings":[
                {"data":1000015,"lvl":5,"cnt":3},
                {"data":1000015,"lvl":6,"cnt":1,"timer":0},
                {"data":1000015,"lvl":5,"cnt":5,"timer":600}
            ]}"""
        )
        val preview = (result as CocParseResult.Success).preview
        val section = preview.sections.single()

        assertEquals(2, preview.ignoredEntries)
        assertEquals(5, section.entries.single().count)
        val timer = section.toUpgradeTimers(VillageType.HOME_VILLAGE, now, now).single()
        assertEquals(now.plusSeconds(600), timer.finishAt)
    }

    @Test
    fun invalidIdleCountRejectsTheWholePreviewAfterAValidTimer() {
        val result = parser.parse(
            """{"buildings":[{"data":1000015,"timer":600},{"data":1000015,"cnt":-1}]}"""
        )

        assertEquals(
            CocImportError.InvalidEntry("buildings", "cnt", "must be a non-negative integer"),
            (result as CocParseResult.Failure).error
        )
    }

    @Test
    fun unknownTimedIdKeepsItsNumberAndLowConfidenceEvenWithATimestamp() {
        // Synthetic timer: this equipment ID is untimed in the sanitized export.
        val result = parser.parse("""{"timestamp":1797174493,"equipment":[{"data":90000062,"timer":60}]}""")
        val preview = (result as CocParseResult.Success).preview
        val section = preview.sections.single()

        assertNull(section.suggestedVillage())
        val timer = section.toUpgradeTimers(VillageType.HOME_VILLAGE, now, preview.exportedAt).single()
        assertEquals("Data #90000062 · equipment", timer.itemName)
        assertEquals(UpgradeCategory.OTHER, timer.category)
        assertEquals(TimerConfidence.LOW, timer.confidence)
        assertEquals(Instant.ofEpochSecond(1797174553), timer.finishAt)
    }

    @Test
    fun missingExportTimestampFallsBackToImportTime() {
        val section = CocExportSection(
            path = listOf("buildings"),
            entries = listOf(CocExportEntry(1000001, level = 5, count = 1, remainingSeconds = 60))
        )

        val timer = section.toUpgradeTimers(VillageType.HOME_VILLAGE, now).single()

        assertEquals(now.plusSeconds(60), timer.finishAt)
        assertEquals(TimerConfidence.LOW, timer.confidence)
    }

    @Test
    fun duplicateDataIdsGetStableOccurrenceSuffixes() {
        val section = CocExportSection(
            path = listOf("buildings"),
            entries = listOf(
                CocExportEntry(1000044, level = 1, count = null, remainingSeconds = 60),
                CocExportEntry(1000044, level = 2, count = null, remainingSeconds = 120)
            )
        )

        assertEquals(
            listOf("Cannon · buildings (1)", "Cannon · buildings (2)"),
            section.toUpgradeTimers(VillageType.BUILDER_BASE, now).map { it.itemName }
        )
    }

    @Test
    fun sectionVillageAndCategoryFollowConfirmedSectionTypes() {
        val home = CocExportSection(listOf("buildings"), listOf(CocExportEntry(1000001, 18, 1, 60)))
        val builder = CocExportSection(listOf("buildings2"), listOf(CocExportEntry(1000034, 5, 1, 60)))
        val lab = CocExportSection(listOf("units"), listOf(CocExportEntry(4000000, 5, 1, 60)))
        val starLab = CocExportSection(listOf("units2"), listOf(CocExportEntry(4000031, 5, 1, 60)))
        val pets = CocExportSection(listOf("pets"), listOf(CocExportEntry(73000000, 5, 1, 60)))

        assertEquals(VillageType.HOME_VILLAGE, home.suggestedVillage())
        assertEquals(VillageType.BUILDER_BASE, builder.suggestedVillage())
        assertEquals(UpgradeCategory.BUILDER, home.categoryFor(VillageType.HOME_VILLAGE))
        assertEquals(UpgradeCategory.MASTER_BUILDER, builder.categoryFor(VillageType.BUILDER_BASE))
        assertEquals(UpgradeCategory.LABORATORY, lab.categoryFor(VillageType.HOME_VILLAGE))
        assertEquals(UpgradeCategory.STAR_LABORATORY, starLab.categoryFor(VillageType.BUILDER_BASE))
        assertEquals(UpgradeCategory.PET_HOUSE, pets.categoryFor(VillageType.HOME_VILLAGE))
    }

    @Test
    fun oversizedDocumentIsRejectedBeforeParsing() {
        val limited = CocExportParser(maxChars = 64)
        val document = """{"village":[{"data":1,"timer":10,"pad":"${"x".repeat(64)}"}]}"""

        assertEquals(
            CocImportError.TooLarge,
            (limited.parse(document) as CocParseResult.Failure).error
        )
    }

    @Test
    fun petHouseSectionCannotBeAssignedToBuilderBase() {
        val pets = CocExportSection(
            path = listOf("pets"),
            entries = listOf(CocExportEntry(73000000, level = 1, count = 1, remainingSeconds = 60))
        )
        val builder = CocExportSection(
            path = listOf("buildings2"),
            entries = listOf(CocExportEntry(1000034, level = 1, count = 1, remainingSeconds = 60))
        )

        assertEquals(UpgradeCategory.PET_HOUSE, pets.incompatibleCategory(VillageType.BUILDER_BASE))
        assertNull(pets.incompatibleCategory(VillageType.HOME_VILLAGE))
        assertNull(builder.incompatibleCategory(VillageType.BUILDER_BASE))
    }

    @Test
    fun entryWithTimerButNoDataIsRejected() {
        val result = parser.parse("""{"village":[{"timer":10}]}""")

        assertEquals(
            CocImportError.InvalidEntry("village", "data", "missing required entry field"),
            (result as CocParseResult.Failure).error
        )
    }

    @Test
    fun invalidEntryValuesAreRejected() {
        assertEquals(
            CocImportError.InvalidEntry("village", "data", "must be a non-negative integer"),
            (parser.parse("""{"village":[{"data":"1"}]}""") as CocParseResult.Failure).error
        )
        assertEquals(
            CocImportError.InvalidEntry("village", "timer", "must be a non-negative integer"),
            (parser.parse("""{"village":[{"data":1,"timer":-5}]}""") as CocParseResult.Failure).error
        )
        assertEquals(
            CocImportError.InvalidEntry("village", "lvl", "must be a non-negative integer"),
            (parser.parse("""{"village":[{"data":1,"lvl":1.5}]}""") as CocParseResult.Failure).error
        )
    }

    @Test
    fun invalidExportTimestampIsRejected() {
        val result = parser.parse("""{"timestamp":"yesterday","village":[{"data":1}]}""")

        assertEquals(
            CocImportError.InvalidEntry("(root)", "timestamp", "must be a non-negative integer"),
            (result as CocParseResult.Failure).error
        )
    }

    @Test
    fun malformedAndEmptyDocumentsAreRejected() {
        assertEquals(CocImportError.InvalidJson, (parser.parse("{") as CocParseResult.Failure).error)
        assertEquals(CocImportError.InvalidJson, (parser.parse("""{"a":1} trailing""") as CocParseResult.Failure).error)
        assertEquals(CocImportError.EmptyDocument, (parser.parse(" ") as CocParseResult.Failure).error)
        assertEquals(CocImportError.NoEntries, (parser.parse("""{"a":1}""") as CocParseResult.Failure).error)
    }

    @Test
    fun entriesWithoutActiveTimersProduceEmptySectionList() {
        val result = parser.parse("""{"village":[{"data":1,"timer":0},{"data":2}]}""")

        val preview = (result as CocParseResult.Success).preview
        assertTrue(preview.sections.isEmpty())
        assertEquals(2, preview.ignoredEntries)
    }

    @Test
    fun unknownEntryKeysAreReportedNotHidden() {
        val result = parser.parse("""{"village":[{"data":1,"timer":10,"futureField":true}]}""")

        val preview = (result as CocParseResult.Success).preview
        assertEquals(setOf("futureField"), preview.unknownEntryKeys)
    }

    @Test
    fun parsesRealExportFixtureAcrossBothVillages() {
        val result = parser.parse(fixture("export_2026_12_v1.json"))

        assertTrue(result is CocParseResult.Success)
        val preview = (result as CocParseResult.Success).preview
        assertEquals(Instant.ofEpochSecond(1797174493), preview.exportedAt)
        assertEquals(327, preview.totalEntries)
        assertEquals(9, preview.sections.sumOf { it.entries.size })
        assertEquals(318, preview.ignoredEntries)
        assertEquals(
            setOf("helper_cooldown", "helper_recurrent", "weapon", "gear_up", "types"),
            preview.unknownEntryKeys
        )
        assertTrue(preview.sections.any { it.key == "buildings2" })
        assertTrue(preview.sections.any { it.key == "pets" })
    }

    @Test
    fun realExportSectionsSuggestVillagesAndCategories() {
        val preview = (parser.parse(fixture("export_2026_12_v1.json")) as CocParseResult.Success).preview
        val exportedAt = checkNotNull(preview.exportedAt)

        val pets = preview.sections.single { it.key == "pets" }
        assertEquals(VillageType.HOME_VILLAGE, pets.suggestedVillage())
        assertEquals(UpgradeCategory.PET_HOUSE, pets.categoryFor(VillageType.HOME_VILLAGE))
        assertNull(pets.incompatibleCategory(VillageType.HOME_VILLAGE))
        val petTimer = pets.toUpgradeTimers(VillageType.HOME_VILLAGE, now, exportedAt).single()
        assertEquals("Spirit Fox · pets", petTimer.itemName)
        assertEquals(exportedAt.plusSeconds(567361), petTimer.finishAt)
        assertEquals(TimerConfidence.MEDIUM, petTimer.confidence)

        val builderBase = preview.sections.single { it.key == "buildings2" }
        assertEquals(VillageType.BUILDER_BASE, builderBase.suggestedVillage())
        assertEquals(UpgradeCategory.MASTER_BUILDER, builderBase.categoryFor(VillageType.BUILDER_BASE))

        val units = preview.sections.single { it.key == "units" }
        assertEquals(UpgradeCategory.LABORATORY, units.categoryFor(VillageType.HOME_VILLAGE))

        val builderHeroes = preview.sections.single { it.key == "heroes2" }
        assertEquals(VillageType.BUILDER_BASE, builderHeroes.suggestedVillage())
        assertEquals(UpgradeCategory.MASTER_BUILDER, builderHeroes.categoryFor(VillageType.BUILDER_BASE))
    }

    @Test
    fun realExportMapsEachTimedRowOnceFromTheExportTimestamp() {
        val preview = (parser.parse(fixture("export_2026_12_v1.json")) as CocParseResult.Success).preview
        val exportedAt = checkNotNull(preview.exportedAt)
        val timers = preview.sections.flatMap { section ->
            assertTrue(section.entries.all { CocDataCatalog.item(it.dataId) != null })
            assertTrue(section.entries.all { it.count == null })
            section.toUpgradeTimers(checkNotNull(section.suggestedVillage()), now, exportedAt)
        }

        assertEquals(7, timers.count { it.villageType == VillageType.HOME_VILLAGE })
        assertEquals(2, timers.count { it.villageType == VillageType.BUILDER_BASE })
        assertTrue(timers.all { it.confidence == TimerConfidence.MEDIUM })
        assertEquals(
            listOf(58301L, 327612L, 355294L, 370808L, 407693L, 413775L, 461528L, 500181L, 567361L),
            timers.map { it.finishAt.epochSecond - exportedAt.epochSecond }.sorted()
        )
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource("coc/$name")) { "missing fixture $name" }.readText()
}
