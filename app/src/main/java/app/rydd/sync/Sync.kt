package app.rydd.sync

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.rydd.RyddApp
import app.rydd.data.Store
import app.rydd.data.newUid
import app.rydd.settings.Settings
import app.rydd.settings.SyncKind
import app.rydd.settings.SyncSetup
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException
import java.time.Duration
import java.util.concurrent.TimeUnit

enum class SyncResult { DONE, RETRY, FAILED }

// has to stay below KeepDeleted, otherwise a phone that was offline for ages brings deleted to-dos back
private val Stale = Duration.ofDays(300).toMillis()
private val KeepDeleted = Duration.ofDays(365).toMillis()
private val Refresh = Duration.ofDays(7).toMillis()

class Sync(private val context: Context, private val store: Store, private val settings: Settings) {
    private val running = Mutex()
    private val work get() = WorkManager.getInstance(context)

    suspend fun run(): SyncResult = running.withLock {
        val setup = settings.prefs.value.sync ?: return SyncResult.DONE
        try {
            val target = target(setup)
            val device = deviceId()
            val mine = "rydd-$device.json"
            val now = System.currentTimeMillis()
            val others = target.list()
                .filter { it != mine && it.startsWith("rydd-") && it.endsWith(".json") }
                .mapNotNull { name -> target.read(name)?.let(::parse) }
                .filter { it.device != device && it.writtenAt > now - Stale }
            val content = store.exclusive { db ->
                db.sync().forgetDeletedBefore(now - KeepDeleted)
                val merge = merge(db.syncContent(), others.map { it.content })
                if (!merge.isEmpty) db.apply(merge)
                db.syncContent()
            }
            val hash = SyncJson.encodeToString(SyncContent.serializer(), content).hashCode().toString()
            val last = settings.lastWritten()
            // at least once a week, so the other phones don't treat this one as stale
            if (last == null || last.first != hash || now - last.second > Refresh) {
                target.write(mine, SyncJson.encodeToString(SyncFile.serializer(), SyncFile(device = device, writtenAt = now, content = content)))
                settings.synced(now, hash)
            } else {
                settings.synced(now, null)
            }
            SyncResult.DONE
        } catch (e: SyncException) {
            settings.syncFailed(e.reason)
            if (e.reason == SyncError.NETWORK) SyncResult.RETRY else SyncResult.FAILED
        } catch (e: SecurityException) {
            settings.syncFailed(SyncError.FOLDER)
            SyncResult.FAILED
        } catch (e: IOException) {
            settings.syncFailed(if (setup.kind == SyncKind.FOLDER) SyncError.FOLDER else SyncError.NETWORK)
            SyncResult.RETRY
        }
    }

    class Probe(val error: SyncError? = null, val others: Boolean = false)

    suspend fun probe(url: String, user: String, password: String) = probe { WebDavTarget(url, user, password) }

    suspend fun probe(folder: Uri) = probe { FolderTarget(context, folder) }

    private suspend fun probe(target: () -> SyncTarget): Probe = try {
        val mine = "rydd-${deviceId()}.json"
        Probe(others = target().list().any { it != mine && it.startsWith("rydd-") && it.endsWith(".json") })
    } catch (e: SyncException) {
        Probe(e.reason)
    } catch (e: SecurityException) {
        Probe(SyncError.FOLDER)
    }

    fun start() {
        work.enqueueUniquePeriodicWork(
            "sync",
            ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<SyncWorker>(30, TimeUnit.MINUTES).setConstraints(constraints()).build(),
        )
        soon(0)
    }

    // REPLACE restarts the delay, so a burst of edits syncs once at the end
    fun soon(seconds: Long = 10) {
        work.enqueueUniqueWork(
            "sync-soon",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<SyncWorker>().setInitialDelay(seconds, TimeUnit.SECONDS).setConstraints(constraints()).build(),
        )
    }

    fun stop() {
        work.cancelUniqueWork("sync")
        work.cancelUniqueWork("sync-soon")
    }

    private fun constraints(): Constraints {
        val network = settings.prefs.value.sync?.kind == SyncKind.WEBDAV
        return Constraints.Builder().setRequiredNetworkType(if (network) NetworkType.CONNECTED else NetworkType.NOT_REQUIRED).build()
    }

    private suspend fun target(setup: SyncSetup): SyncTarget = when (setup.kind) {
        SyncKind.FOLDER -> FolderTarget(context, setup.folder.orEmpty().toUri())
        SyncKind.WEBDAV -> WebDavTarget(setup.url.orEmpty(), setup.user.orEmpty(), settings.syncPassword() ?: throw SyncException(SyncError.LOGIN))
    }

    // outside Auto Backup, or two phones restored from one backup get the same id and overwrite each other's file
    private fun deviceId(): String {
        val file = File(context.noBackupFilesDir, "sync-device")
        if (!file.exists()) file.writeText(newUid())
        return file.readText().trim()
    }

    private fun parse(text: String): SyncFile? = try {
        SyncJson.decodeFromString(SyncFile.serializer(), text).takeIf { it.format == 1 }
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when ((applicationContext as RyddApp).sync.run()) {
        SyncResult.DONE -> Result.success()
        SyncResult.RETRY -> Result.retry()
        // retrying won't fix a wrong password or a missing folder
        SyncResult.FAILED -> Result.success()
    }
}
