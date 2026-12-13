package com.gamepulse.ui.util

import com.gamepulse.core.validation.ManualEntryError
import com.gamepulse.data.importer.CocImportError
import com.gamepulse.data.remote.hoyolab.HoYoLabError
import com.gamepulse.domain.model.ProviderAvailability
import com.gamepulse.domain.model.ProviderClassification
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.UpgradeCategory
import com.gamepulse.domain.model.VillageType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timestampFormatters =
    java.util.concurrent.ConcurrentHashMap<Pair<Locale, ZoneId>, DateTimeFormatter>()

fun formatTimestamp(instant: Instant): String {
    val locale = Locale.getDefault()
    val zone = ZoneId.systemDefault()
    val formatter = timestampFormatters.getOrPut(locale to zone) {
        DateTimeFormatter.ofPattern("dd MMM HH:mm", locale).withZone(zone)
    }
    return formatter.format(instant)
}

fun VillageType.toVillageLabel(): String = when (this) {
    VillageType.HOME_VILLAGE -> "Home Village"
    VillageType.BUILDER_BASE -> "Builder Base"
}

fun CocImportError.toMessage(): String = when (this) {
    CocImportError.InvalidJson -> "JSON tidak valid. Tempel seluruh isi export."
    CocImportError.EmptyDocument -> "Tempel data export terlebih dahulu."
    CocImportError.NoEntries -> "Tidak ada entri data/lvl/cnt/timer yang dikenali."
    CocImportError.TooManyEntries -> "Export terlalu besar untuk diproses."
    CocImportError.TooLarge -> "File export melebihi batas ukuran parser."
    CocImportError.TooDeep -> "Struktur export terlalu dalam."
    is CocImportError.InvalidEntry -> "Entri $path · field $field: $reason."
}

fun ManualEntryError.toMessage(): String = when (this) {
    ManualEntryError.Blank -> "Isi nilai terlebih dahulu."
    ManualEntryError.NotANumber -> "Masukkan angka bulat."
    is ManualEntryError.OutOfRange -> "Nilai harus antara $minimum dan $maximum."
}

fun UpgradeCategory.toLabel(): String = when (this) {
    UpgradeCategory.BUILDER -> "Builder"
    UpgradeCategory.LABORATORY -> "Laboratory"
    UpgradeCategory.PET_HOUSE -> "Pet House"
    UpgradeCategory.MASTER_BUILDER -> "Master Builder"
    UpgradeCategory.STAR_LABORATORY -> "Star Laboratory"
    UpgradeCategory.OTHER -> "Other"
}

fun ResourceType.toLabel(): String = when (this) {
    ResourceType.ORIGINAL_RESIN -> "Resin"
    ResourceType.WAVEPLATE -> "Waveplate"
    ResourceType.WAVEPLATE_CRYSTAL -> "Waveplate Crystal"
}

fun ProviderClassification.toLabel(): String = when (this) {
    ProviderClassification.MANUAL -> "Manual"
    ProviderClassification.OFFICIAL -> "Official"
    ProviderClassification.COMMUNITY -> "Community"
    ProviderClassification.UNOFFICIAL -> "Unofficial"
    ProviderClassification.EXPERIMENTAL -> "Experimental"
    ProviderClassification.UNAVAILABLE -> "Unavailable"
}

fun ProviderAvailability.toLabel(): String = when (this) {
    ProviderAvailability.AVAILABLE -> "TERSEDIA"
    ProviderAvailability.CREDENTIALS_REQUIRED -> "BUTUH KREDENSIAL"
    ProviderAvailability.UNAVAILABLE -> "TIDAK TERSEDIA"
}

fun HoYoLabError.toMessage(): String = when (this) {
    is HoYoLabError.SessionExpired ->
        "Sesi HoYoLAB kedaluwarsa (kode $retcode). Tempel cookie baru."
    is HoYoLabError.ServerRejected ->
        "HoYoLAB menolak permintaan (kode $retcode): $message"
    is HoYoLabError.MalformedResponse ->
        "Respons HoYoLAB tidak dikenali: $detail"
    is HoYoLabError.Transport ->
        "Koneksi gagal: $detail"
    is HoYoLabError.Storage ->
        "Penyimpanan gagal: $detail"
}
