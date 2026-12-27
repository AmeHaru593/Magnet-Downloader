package com.opentorrent.storage
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DownloadTaskEntity::class, SegmentCheckpointEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): DownloadTaskDao
    abstract fun segmentDao(): SegmentCheckpointDao
    companion object {
        fun build(context: Context): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "opentorrent.db").setJournalMode(JournalMode.WRITE_AHEAD_LOGGING).build()
    }
}