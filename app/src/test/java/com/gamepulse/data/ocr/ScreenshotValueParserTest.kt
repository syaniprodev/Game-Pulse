package com.gamepulse.data.ocr

import com.gamepulse.domain.model.ResourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotValueParserTest {

    private fun parseGenshin(text: String) =
        ScreenshotValueParser.parse(text, ResourceType.ORIGINAL_RESIN, 200)

    private fun parseWuwa(text: String) =
        ScreenshotValueParser.parse(text, ResourceType.WAVEPLATE, 240)

    @Test
    fun parsesResinPair() {
        val result = parseGenshin("Original Resin\n120/200")

        assertEquals(listOf(120), result.candidates.map { it.value })
        assertEquals(200, result.candidates.single().maximum)
    }

    @Test
    fun parsesSpacedPairAndLoneNumber() {
        assertEquals(120, parseGenshin("Original Resin 120 / 200").candidates.single().value)
        assertEquals(87, parseGenshin("Resin 87").candidates.single().value)
    }

    @Test
    fun ignoresUnlabelledNumbers() {
        assertTrue(parseGenshin("120/200").candidates.isEmpty())
    }

    @Test
    fun ignoresOtherResinKinds() {
        assertTrue(parseGenshin("Condensed Resin 5").candidates.isEmpty())
        assertTrue(parseGenshin("Fragile Resin 3").candidates.isEmpty())
    }

    @Test
    fun rejectsValueAboveConfiguredMaximum() {
        val result = parseGenshin("Original Resin 250/300")

        assertTrue(result.candidates.isEmpty())
        assertTrue(result.notes.any { it.contains("melebihi") })
    }

    @Test
    fun keepsValueWhenScreenMaximumDiffers() {
        val result = parseGenshin("Original Resin 100/160")

        assertEquals(100, result.candidates.single().value)
        assertTrue(result.notes.any { it.contains("160") })
    }

    @Test
    fun parsesWaveplateAndSeparatesCrystal() {
        val result = parseWuwa("Waveplate\n100 / 240\nWaveplate Crystal 320")

        assertEquals(100, result.candidates.single().value)
        assertEquals(320, result.crystal)
    }

    @Test
    fun crystalLineIsNotTreatedAsWaveplate() {
        val result = parseWuwa("Waveplate Crystal 320")

        assertTrue(result.candidates.isEmpty())
        assertEquals(320, result.crystal)
    }

    @Test
    fun ignoresRecoveryTimerOnLabelLine() {
        val result = parseWuwa("Waveplate 180, berikutnya 5:59")

        assertEquals(180, result.candidates.single().value)
    }

    @Test
    fun skipsAmbiguousLine() {
        val result = parseWuwa("Waveplate 180 240")

        assertTrue(result.candidates.isEmpty())
        assertTrue(result.notes.any { it.contains("ambigu") })
    }

    @Test
    fun deduplicatesRepeatedValues() {
        val result = parseGenshin("Resin 120\nOriginal Resin 120/200")

        assertEquals(1, result.candidates.size)
    }

    @Test
    fun rejectsNegativeNumbers() {
        assertTrue(parseGenshin("Resin -5").candidates.isEmpty())
    }

    @Test
    fun parsesValueOnLineAfterLabel() {
        val result = parseWuwa("Waveplate\n133")

        assertEquals(133, result.candidates.single().value)
    }

    @Test
    fun pendingLabelOnlyAppliesToNextLine() {
        val result = parseWuwa("Waveplate\nTidak ada data\n100")

        assertTrue(result.candidates.isEmpty())
    }
}
