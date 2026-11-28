package app.rydd.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Task::class, Project::class, Area::class, ChecklistItem::class, Tag::class, TaskTag::class, Heading::class, Tombstone::class],
    version = 10,
    autoMigrations = [
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
    ],
)
@TypeConverters(Converters::class)
abstract class RyddDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun projects(): ProjectDao
    abstract fun areas(): AreaDao
    abstract fun checklist(): ChecklistDao
    abstract fun tags(): TagDao
    abstract fun headings(): HeadingDao
    abstract fun backup(): BackupDao
    abstract fun sync(): SyncDao

    companion object {
        fun create(context: Context) = Room.databaseBuilder(context, RyddDatabase::class.java, "rydd.db")
            // No schemas before 3, nothing real was stored then.
            .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2)
            .addMigrations(Migration9To10)
            .addCallback(
                object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        SyncTriggers.forEach(db::execSQL)
                    }
                },
            )
            .build()
    }
}
