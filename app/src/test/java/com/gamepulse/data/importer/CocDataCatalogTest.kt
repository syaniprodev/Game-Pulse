package com.gamepulse.data.importer

import com.gamepulse.domain.model.VillageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CocDataCatalogTest {
    @Test
    fun homeVillageEntitiesKeepTheirNames() {
        val petHouse = CocDataCatalog.item(1000068)
        assertEquals("Pet House", petHouse?.name)
        assertEquals(VillageType.HOME_VILLAGE, petHouse?.village)
        assertEquals("Mighty Yak", CocDataCatalog.item(73000001)?.name)
        assertEquals("Electro Owl", CocDataCatalog.item(73000002)?.name)
    }

    @Test
    fun builderBaseEntitiesStayInBuilderBase() {
        val battleMachine = CocDataCatalog.item(28000003)
        assertEquals("Battle Machine", battleMachine?.name)
        assertEquals(VillageType.BUILDER_BASE, battleMachine?.village)
        val botoShack = CocDataCatalog.item(1000047)
        assertEquals("B.O.T.O's Shack", botoShack?.name)
        assertEquals(VillageType.BUILDER_BASE, botoShack?.village)
    }

    @Test
    fun crossCheckedNewerIdsResolveInTheirVillages() {
        val squadBarracks = CocDataCatalog.item(1000106)
        assertEquals("Squad Barracks", squadBarracks?.name)
        assertEquals(VillageType.HOME_VILLAGE, squadBarracks?.village)
        assertEquals("Barch Squad", CocDataCatalog.item(4000195)?.name)
        assertEquals("Giant Wizard Squad", CocDataCatalog.item(4000196)?.name)
        assertEquals("Wall Breaker Squad", CocDataCatalog.item(4000197)?.name)
    }

    @Test
    fun unknownIdsRemainUnknown() {
        assertNull(CocDataCatalog.item(-1))
    }
}
