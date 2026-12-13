package com.gamepulse.domain.model

enum class ProviderClassification {
    MANUAL,
    OFFICIAL,
    COMMUNITY,
    UNOFFICIAL,
    EXPERIMENTAL,
    UNAVAILABLE
}

enum class ProviderAvailability {
    AVAILABLE,
    CREDENTIALS_REQUIRED,
    UNAVAILABLE
}

data class ProviderStatus(
    val game: Game,
    val sourceId: String,
    val displayName: String,
    val classification: ProviderClassification,
    val availability: ProviderAvailability,
    val detail: String
) {
    init {
        require(sourceId.isNotBlank()) { "sourceId must not be blank" }
        require(displayName.isNotBlank()) { "displayName must not be blank" }
        require(detail.isNotBlank()) { "detail must not be blank" }
    }
}

object ProviderStatusCatalog {
    const val MANUAL_SOURCE_ID: String = "manual"
    const val HOYOLAB_SOURCE_ID: String = "hoyolab"
    const val WUWA_LAUNCHER_SOURCE_ID: String = "wuwa-launcher"

    private val manualGenshin = ProviderStatus(
        game = Game.GENSHIN,
        sourceId = MANUAL_SOURCE_ID,
        displayName = "Input manual",
        classification = ProviderClassification.MANUAL,
        availability = ProviderAvailability.AVAILABLE,
        detail = "Nilai Resin diisi pengguna dan disimpan lokal. Selalu tersedia."
    )

    private val hoyolab = ProviderStatus(
        game = Game.GENSHIN,
        sourceId = HOYOLAB_SOURCE_ID,
        displayName = "HoYoLAB Real-Time Notes",
        classification = ProviderClassification.UNOFFICIAL,
        availability = ProviderAvailability.CREDENTIALS_REQUIRED,
        detail = "Butuh cookie sesi HoYoLAB dan header DS. Endpoint tidak terdokumentasi resmi."
    )

    private val manualWuwa = ProviderStatus(
        game = Game.WUTHERING_WAVES,
        sourceId = MANUAL_SOURCE_ID,
        displayName = "Input manual",
        classification = ProviderClassification.MANUAL,
        availability = ProviderAvailability.AVAILABLE,
        detail = "Nilai Waveplate diisi pengguna dan disimpan lokal. Selalu tersedia."
    )

    private val wuwaLauncher = ProviderStatus(
        game = Game.WUTHERING_WAVES,
        sourceId = WUWA_LAUNCHER_SOURCE_ID,
        displayName = "Kuro launcher widget",
        classification = ProviderClassification.COMMUNITY,
        availability = ProviderAvailability.CREDENTIALS_REQUIRED,
        detail = "Butuh oauthCode, playerId, dan region dari cache launcher. API tidak terdokumentasi."
    )

    val all: List<ProviderStatus> = listOf(manualGenshin, hoyolab, manualWuwa, wuwaLauncher)

    fun forGame(game: Game): List<ProviderStatus> = all.filter { it.game == game }
}
