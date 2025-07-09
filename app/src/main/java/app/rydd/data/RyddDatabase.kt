package app.rydd.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [Task::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class RyddDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao

    companion object {
        fun create(context: Context) = Room.databaseBuilder(context, RyddDatabase::class.java, "rydd.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
