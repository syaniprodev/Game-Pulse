package com.gamepulse.data.backup

import android.content.Context
import android.net.Uri
import com.gamepulse.data.SettingsRepository
import com.gamepulse.data.local.GamePulseDatabase
import java.io.Reader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class BackupRestoreResult(val snapshots: Int, val timers: Int)

/**
 * User-triggered local backup through the Storage Access Framework. Export reads the
 * database and settings; restore validates the whole file before upserting by natural key,
 * so a malformed backup changes nothing.
 */
class BackupRepository(
    context: Context,
    private val database: GamePulseDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun export(uri: Uri): Result<Unit> = ioResult {
        val payload = BackupPayload(
            snapshots = database.resourceSnapshotDao().getAll(),
            timers = database.upgradeTimerDao().getAll(),
            settings = settingsRepository.settings.first()
        )
        val text = BackupCodec.encode(payload, System.currentTimeMillis())
        val stream = resolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Tidak bisa membuka file tujuan.")
        stream.bufferedWriter().use { it.write(text) }
    }

    suspend fun restore(uri: Uri): Result<BackupRestoreResult> = ioResult {
        val text = resolver.openInputStream(uri)?.bufferedReader()?.use { readLimited(it) }
            ?: throw IllegalStateException("Tidak bisa membuka file backup.")
        val payload = BackupCodec.decode(text)
        payload.snapshots.forEach { database.resourceSnapshotDao().save(it) }
        payload.timers.forEach { database.upgradeTimerDao().save(it) }
        settingsRepository.restore(payload.settings)
        BackupRestoreResult(payload.snapshots.size, payload.timers.size)
    }

    private fun readLimited(reader: Reader): String {
        val out = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val read = reader.read(buffer)
            if (read < 0) break
            if (out.length + read > BackupCodec.MAX_BACKUP_CHARS) {
                throw BackupFormatException("File backup terlalu besar.")
            }
            out.append(buffer, 0, read)
        }
        return out.toString()
    }

    private suspend fun <T> ioResult(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
