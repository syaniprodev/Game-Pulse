package com.gamepulse.domain.model

import java.time.Duration

object GameMechanics {
    val GenshinResin = ResourceConfig(
        game = Game.GENSHIN,
        resourceType = ResourceType.ORIGINAL_RESIN,
        maximum = 200,
        regenerationInterval = Duration.ofMinutes(8)
    )

    val WuwaWaveplate = ResourceConfig(
        game = Game.WUTHERING_WAVES,
        resourceType = ResourceType.WAVEPLATE,
        maximum = 240,
        regenerationInterval = Duration.ofMinutes(6)
    )

    val all: List<ResourceConfig> = listOf(GenshinResin, WuwaWaveplate)
}
