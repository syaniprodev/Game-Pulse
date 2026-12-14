package com.gamepulse.ui.util

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.gamepulse.R
import com.gamepulse.core.validation.ManualEntryError
import com.gamepulse.data.importer.CocImportError
import com.gamepulse.data.remote.hoyolab.HoYoLabError
import com.gamepulse.domain.model.ProviderAvailability
import com.gamepulse.domain.model.ProviderClassification
import com.gamepulse.domain.model.ResourceType
import com.gamepulse.domain.model.SyncStatus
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

@StringRes
fun VillageType.labelRes(): Int = when (this) {
    VillageType.HOME_VILLAGE -> R.string.clash_home_village
    VillageType.BUILDER_BASE -> R.string.clash_builder_base
}

@Composable
fun VillageType.toVillageLabel(): String = stringResource(labelRes())

fun CocImportError.toMessage(resources: Resources): String = when (this) {
    CocImportError.InvalidJson -> resources.getString(R.string.clash_import_invalid_json)
    CocImportError.EmptyDocument -> resources.getString(R.string.clash_import_empty_document)
    CocImportError.NoEntries -> resources.getString(R.string.clash_import_no_entries)
    CocImportError.TooManyEntries -> resources.getString(R.string.clash_import_too_many_entries)
    CocImportError.TooLarge -> resources.getString(R.string.clash_import_too_large)
    CocImportError.TooDeep -> resources.getString(R.string.clash_import_too_deep)
    is CocImportError.InvalidEntry -> resources.getString(R.string.clash_import_invalid_entry, path, field, reason)
}

fun ManualEntryError.toMessage(resources: Resources): String = when (this) {
    ManualEntryError.Blank -> resources.getString(R.string.entry_blank)
    ManualEntryError.NotANumber -> resources.getString(R.string.entry_not_number)
    is ManualEntryError.OutOfRange -> resources.getString(R.string.entry_out_of_range, minimum, maximum)
}

@StringRes
fun UpgradeCategory.labelRes(): Int = when (this) {
    UpgradeCategory.BUILDER -> R.string.clash_builder
    UpgradeCategory.LABORATORY -> R.string.clash_laboratory
    UpgradeCategory.PET_HOUSE -> R.string.clash_pet_house
    UpgradeCategory.MASTER_BUILDER -> R.string.clash_master_builder
    UpgradeCategory.STAR_LABORATORY -> R.string.clash_star_laboratory
    UpgradeCategory.OTHER -> R.string.clash_other
}

fun ResourceType.toLabel(): String = when (this) {
    ResourceType.ORIGINAL_RESIN -> "Resin"
    ResourceType.WAVEPLATE -> "Waveplate"
    ResourceType.WAVEPLATE_CRYSTAL -> "Waveplate Crystal"
}

@StringRes
fun SyncStatus.labelRes(): Int = when (this) {
    SyncStatus.MANUAL -> R.string.resource_status_manual
    SyncStatus.SYNCED -> R.string.resource_status_synced
    SyncStatus.STALE -> R.string.resource_status_stale
    SyncStatus.OFFLINE -> R.string.resource_status_offline
    SyncStatus.UNKNOWN -> R.string.resource_status_unknown
}

@StringRes
fun ProviderClassification.labelRes(): Int = when (this) {
    ProviderClassification.MANUAL -> R.string.provider_manual
    ProviderClassification.OFFICIAL -> R.string.provider_official
    ProviderClassification.COMMUNITY -> R.string.provider_community
    ProviderClassification.UNOFFICIAL -> R.string.provider_unofficial
    ProviderClassification.EXPERIMENTAL -> R.string.provider_experimental
    ProviderClassification.UNAVAILABLE -> R.string.provider_unavailable
}

@StringRes
fun ProviderAvailability.labelRes(): Int = when (this) {
    ProviderAvailability.AVAILABLE -> R.string.provider_status_available
    ProviderAvailability.CREDENTIALS_REQUIRED -> R.string.provider_status_credentials_required
    ProviderAvailability.UNAVAILABLE -> R.string.provider_status_unavailable
}

fun HoYoLabError.toMessage(resources: Resources): String = when (this) {
    is HoYoLabError.SessionExpired -> resources.getString(R.string.hoyolab_expired, retcode)
    is HoYoLabError.ServerRejected -> resources.getString(R.string.hoyolab_rejected, retcode, message)
    is HoYoLabError.MalformedResponse -> resources.getString(R.string.hoyolab_malformed, detail)
    is HoYoLabError.Transport -> resources.getString(R.string.sync_connection_failed, detail)
    is HoYoLabError.Storage -> resources.getString(R.string.sync_storage_failed, detail)
}
