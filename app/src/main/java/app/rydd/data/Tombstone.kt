package app.rydd.data

import androidx.room.Entity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID

// same format as lower(hex(randomblob(16))) in the migration
fun newUid(): String = UUID.randomUUID().toString().replace("-", "")

fun derivedUid(vararg parts: String): String =
    UUID.nameUUIDFromBytes(parts.joinToString("/").toByteArray()).toString().replace("-", "")

// Without these, a phone that still has the row would add it back.
@Entity(tableName = "tombstones", primaryKeys = ["kind", "uid"])
data class Tombstone(val kind: String, val uid: String, val deletedAt: Long)

private const val Now = "CAST((julianday('now') - 2440587.5) * 86400000 AS INTEGER)"

val SyncedTables = listOf(
    "areas" to "area",
    "projects" to "project",
    "headings" to "heading",
    "tasks" to "task",
    "checklist_items" to "checklist",
    "tags" to "tag",
)

private const val LinkUid = "(SELECT uid FROM tasks WHERE id = ROW.taskId) || '/' || (SELECT uid FROM tags WHERE id = ROW.tagId)"

// in SQL so bulk UPDATEs and foreign key cascades are caught too
// the WHEN skips rows where sync set updatedAt itself
val SyncTriggers: List<String> = SyncedTables.flatMap { (table, kind) ->
    listOf(
        """
        CREATE TRIGGER IF NOT EXISTS sync_${table}_updated AFTER UPDATE ON $table WHEN NEW.updatedAt = OLD.updatedAt
        BEGIN UPDATE $table SET updatedAt = $Now WHERE id = NEW.id; END
        """,
        """
        CREATE TRIGGER IF NOT EXISTS sync_${table}_deleted AFTER DELETE ON $table
        BEGIN INSERT OR REPLACE INTO tombstones (kind, uid, deletedAt) VALUES ('$kind', OLD.uid, $Now); END
        """,
        """
        CREATE TRIGGER IF NOT EXISTS sync_${table}_inserted AFTER INSERT ON $table
        BEGIN DELETE FROM tombstones WHERE kind = '$kind' AND uid = NEW.uid; END
        """,
    )
} + listOf(
    """
    CREATE TRIGGER IF NOT EXISTS sync_task_tags_deleted AFTER DELETE ON task_tags
    WHEN ${LinkUid.replace("ROW", "OLD")} IS NOT NULL
    BEGIN INSERT OR REPLACE INTO tombstones (kind, uid, deletedAt) VALUES ('link', ${LinkUid.replace("ROW", "OLD")}, $Now); END
    """,
    """
    CREATE TRIGGER IF NOT EXISTS sync_task_tags_inserted AFTER INSERT ON task_tags
    BEGIN DELETE FROM tombstones WHERE kind = 'link' AND uid = ${LinkUid.replace("ROW", "NEW")}; END
    """,
)

val Migration9To10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for ((table, _) in SyncedTables) {
            db.execSQL("ALTER TABLE $table ADD COLUMN uid TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE $table ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE $table SET uid = lower(hex(randomblob(16))), updatedAt = $Now")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_${table}_uid ON $table (uid)")
        }
        db.execSQL("ALTER TABLE task_tags ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE task_tags SET updatedAt = $Now")
        db.execSQL("CREATE TABLE IF NOT EXISTS tombstones (kind TEXT NOT NULL, uid TEXT NOT NULL, deletedAt INTEGER NOT NULL, PRIMARY KEY(kind, uid))")
        SyncTriggers.forEach(db::execSQL)
    }
}
