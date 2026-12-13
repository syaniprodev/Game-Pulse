package com.gamepulse.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderStatusCatalogTest {

    @Test
    fun everyResourceGameHasAvailableManualInput() {
        listOf(Game.GENSHIN, Game.WUTHERING_WAVES).forEach { game ->
            val manual = ProviderStatusCatalog.forGame(game)
                .filter { it.classification == ProviderClassification.MANUAL }
            assertEquals(1, manual.size)
            assertTrue(manual.single().availability == ProviderAvailability.AVAILABLE)
        }
    }

    @Test
    fun genshinRemoteSourceRequiresCredentials() {
        val hoyolab = ProviderStatusCatalog.forGame(Game.GENSHIN)
            .single { it.sourceId == ProviderStatusCatalog.HOYOLAB_SOURCE_ID }
        assertEquals(ProviderClassification.UNOFFICIAL, hoyolab.classification)
        assertEquals(ProviderAvailability.CREDENTIALS_REQUIRED, hoyolab.availability)
    }

    @Test
    fun wuwaRemoteSourceRequiresCredentials() {
        val launcher = ProviderStatusCatalog.forGame(Game.WUTHERING_WAVES)
            .single { it.sourceId == ProviderStatusCatalog.WUWA_LAUNCHER_SOURCE_ID }
        assertEquals(ProviderClassification.COMMUNITY, launcher.classification)
        assertEquals(ProviderAvailability.CREDENTIALS_REQUIRED, launcher.availability)
    }
}
