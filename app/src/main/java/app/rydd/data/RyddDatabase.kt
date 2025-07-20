package app.rydd.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Task::class, Project::class, Area::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class RyddDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun projects(): ProjectDao
    abstract fun areas(): AreaDao

    companion object {
        fun create(context: Context) = Room.databaseBuilder(context, RyddDatabase::class.java, "rydd.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
