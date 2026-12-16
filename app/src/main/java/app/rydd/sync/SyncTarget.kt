package app.rydd.sync

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

interface SyncTarget {
    suspend fun list(): List<String>
    suspend fun read(name: String): String?
    suspend fun write(name: String, text: String)
}

class SyncException(val reason: SyncError, cause: Throwable? = null) : IOException(reason.name, cause)

enum class SyncError { FOLDER, NETWORK, LOGIN, SERVER, FILE }

class FolderTarget(private val context: Context, private val uri: Uri) : SyncTarget {
    private fun folder(): DocumentFile {
        val folder = DocumentFile.fromTreeUri(context, uri)
        if (folder == null || !folder.canWrite()) throw SyncException(SyncError.FOLDER)
        return folder
    }

    override suspend fun list() = withContext(Dispatchers.IO) { folder().listFiles().mapNotNull { it.name } }

    override suspend fun read(name: String) = withContext(Dispatchers.IO) {
        val file = folder().findFile(name) ?: return@withContext null
        context.contentResolver.openInputStream(file.uri)?.use { it.readBytes().decodeToString() }
    }

    override suspend fun write(name: String, text: String) = withContext(Dispatchers.IO) {
        val folder = folder()
        val file = folder.findFile(name) ?: folder.createFile("application/json", name) ?: throw SyncException(SyncError.FOLDER)
        // Some providers don't truncate on "w", which leaves the end of a longer old file behind.
        val out = context.contentResolver.openOutputStream(file.uri, "wt") ?: throw SyncException(SyncError.FOLDER)
        out.use { it.write(text.toByteArray()) }
    }
}
