package com.gamepulse.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gamepulse.core.notification.ReminderRequestCodeStore
import com.gamepulse.core.notification.ReminderScheduler
import com.gamepulse.core.security.KeystoreSecretCodec
import com.gamepulse.data.SavedSettings
import com.gamepulse.data.SettingsRepository
import com.gamepulse.data.backup.BackupRepository
import com.gamepulse.data.backup.BackupRestoreResult
import com.gamepulse.data.importer.COC_EXPORT_SOURCE_ID
import com.gamepulse.data.local.GamePulseDatabaseProvider
import com.gamepulse.data.ocr.MlKitOcrEngine
import com.gamepulse.data.ocr.OcrEngine
import com.gamepulse.data.provider.ManualResourceProvider
import com.gamepulse.data.provider.ScreenshotResourceProvider
import com.gamepulse.data.remote.hoyolab.HoYoLabClient
import com.gamepulse.data.remote.hoyolab.HoYoLabCredentialStore
import com.gamepulse.data.remote.hoyolab.HoYoLabResourceProvider
import com.gamepulse.data.remote.hoyolab.HttpUrlConnectionTransport
import com.gamepulse.data.remote.wuwa.HttpUrlConnectionWuwaTransport
import com.gamepulse.data.remote.wuwa.WuwaCredentialStore
import com.gamepulse.data.remote.wuwa.WuwaLauncherClient
import com.gamepulse.data.remote.wuwa.WuwaLauncherResourceProvider
import com.gamepulse.data.repository.RoomResourceRepository
import com.gamepulse.data.repository.RoomUpgradeTimerRepository
import com.gamepulse.domain.model.ResourceConfig
import com.gamepulse.domain.model.ResourceSnapshot
import com.gamepulse.domain.model.UpgradeTimer
import com.gamepulse.domain.reminder.ReminderPlanner
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.model.ThemeMode
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the app-level data state (settings, snapshots, upgrade timers) and exposes the
 * user actions screens can invoke. Composables stay stateless with respect to
 * persistence and never touch repositories directly.
 */
class GamePulseViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val database = GamePulseDatabaseProvider.get(application)
    private val resourceRepository = RoomResourceRepository(database.resourceSnapshotDao())
    private val timerRepository = RoomUpgradeTimerRepository(database.upgradeTimerDao())
    private val backupRepository = BackupRepository(application, database, settingsRepository)
    private val manualProvider = ManualResourceProvider(resourceRepository)
    private val screenshotProvider = ScreenshotResourceProvider(resourceRepository)
    private val reminderScheduler = ReminderScheduler(application)
    private val reminderRequestCodes = ReminderRequestCodeStore(application)

    val hoYoLabStore = HoYoLabCredentialStore(application, KeystoreSecretCodec())
    val hoYoLabProvider =
        HoYoLabResourceProvider(HoYoLabClient(HttpUrlConnectionTransport()), resourceRepository)

    val wuwaStore = WuwaCredentialStore(application, KeystoreSecretCodec())
    val wuwaProvider =
        WuwaLauncherResourceProvider(WuwaLauncherClient(HttpUrlConnectionWuwaTransport()), resourceRepository)

    val ocrEngine: OcrEngine = MlKitOcrEngine(application)

    val settings: StateFlow<SavedSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedSettings()
    )

    val snapshots: StateFlow<List<ResourceSnapshot>> = resourceRepository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val upgradeTimers: StateFlow<List<UpgradeTimer>> = timerRepository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        // Re-plan reminders from the same StateFlow subscriptions the UI reads, so each
        // Room flow keeps exactly one observer instead of a second direct collection.
        viewModelScope.launch {
            combine(snapshots, upgradeTimers) { snapshots, timers ->
                snapshots to timers
            }.collect { (resourceSnapshots, upgradeTimersList) ->
                withContext(Dispatchers.IO) {
                    reminderScheduler.reschedule(
                        ReminderPlanner.plan(
                            resourceSnapshots,
                            upgradeTimersList,
                            Instant.now(),
                            reminderRequestCodes
                        )
                    )
                }
            }
        }
    }

    fun setGlassMode(mode: GlassMode) {
        viewModelScope.launch { settingsRepository.setGlassMode(mode.name) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode.name) }
    }

    fun setAccent(game: String, primaryHex: String, secondaryHex: String) {
        viewModelScope.launch { settingsRepository.setAccent(game, primaryHex, secondaryHex) }
    }

    suspend fun saveResourceValue(config: ResourceConfig, value: Int): Result<Unit> =
        manualProvider.save(config, value)

    suspend fun saveScreenshotValue(config: ResourceConfig, value: Int): Result<Unit> =
        screenshotProvider.save(config, value)

    suspend fun saveTimer(timer: UpgradeTimer): Result<Long> = timerRepository.save(timer)

    suspend fun deleteTimer(id: Long): Result<Unit> = timerRepository.delete(id)

    suspend fun replaceImportedTimers(timers: List<UpgradeTimer>): Result<Unit> =
        timerRepository.replaceBySource(COC_EXPORT_SOURCE_ID, timers)

    suspend fun correctTimer(id: Long, finishAt: Instant, updatedAt: Instant): Result<Unit> =
        timerRepository.updateFinishAt(id, finishAt, updatedAt)

    suspend fun exportBackup(uri: Uri): Result<Unit> = backupRepository.export(uri)

    suspend fun restoreBackup(uri: Uri): Result<BackupRestoreResult> = backupRepository.restore(uri)
}
