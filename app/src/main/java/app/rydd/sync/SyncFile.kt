package app.rydd.sync

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Each phone only writes its own file, so two phones can't overwrite each other.
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SyncFile(
    @EncodeDefault val format: Int = 1,
    val device: String,
    val writtenAt: Long,
    val content: SyncContent,
)

@Serializable
data class SyncContent(
    val areas: List<SyncArea> = emptyList(),
    val projects: List<SyncProject> = emptyList(),
    val headings: List<SyncHeading> = emptyList(),
    val tasks: List<SyncTask> = emptyList(),
    val checklist: List<SyncChecklistItem> = emptyList(),
    val tags: List<SyncTag> = emptyList(),
    val links: List<SyncLink> = emptyList(),
    val deleted: List<SyncDeleted> = emptyList(),
)

interface SyncRow {
    val uid: String
    val updatedAt: Long
}

// rows point to each other by uid, local ids differ per phone
@Serializable
data class SyncArea(override val uid: String, override val updatedAt: Long, val title: String, val sortOrder: Double) : SyncRow

@Serializable
data class SyncProject(
    override val uid: String,
    override val updatedAt: Long,
    val title: String,
    val notes: String = "",
    val area: String? = null,
    val start: String,
    val startDate: String? = null,
    val deadline: String? = null,
    val status: String,
    val completedAt: Long? = null,
    val trashedAt: Long? = null,
    val sortOrder: Double,
    val createdAt: Long,
) : SyncRow

@Serializable
data class SyncHeading(
    override val uid: String,
    override val updatedAt: Long,
    val project: String,
    val title: String,
    val sortOrder: Double,
) : SyncRow

@Serializable
data class SyncTask(
    override val uid: String,
    override val updatedAt: Long,
    val title: String,
    val notes: String = "",
    val start: String,
    val startDate: String? = null,
    val evening: Boolean = false,
    val reminder: String? = null,
    val repeat: String? = null,
    val repeatedFrom: String? = null,
    val deadline: String? = null,
    val project: String? = null,
    val heading: String? = null,
    val area: String? = null,
    val status: String,
    val completedAt: Long? = null,
    val trashedAt: Long? = null,
    val sortOrder: Double,
    val todayOrder: Double,
    val createdAt: Long,
) : SyncRow

@Serializable
data class SyncChecklistItem(
    override val uid: String,
    override val updatedAt: Long,
    val task: String,
    val title: String,
    val done: Boolean,
    val sortOrder: Double,
) : SyncRow

@Serializable
data class SyncTag(override val uid: String, override val updatedAt: Long, val title: String, val sortOrder: Double) : SyncRow

@Serializable
data class SyncLink(val task: String, val tag: String, override val updatedAt: Long) : SyncRow {
    override val uid get() = linkUid(task, tag)
}

@Serializable
data class SyncDeleted(val kind: String, val uid: String, val at: Long)

fun linkUid(task: String, tag: String) = "$task/$tag"

val SyncJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

fun parseSyncFile(text: String): SyncFile? = try {
    SyncJson.decodeFromString(SyncFile.serializer(), text).takeIf { it.format == 1 }
} catch (e: IllegalArgumentException) {
    null
}
