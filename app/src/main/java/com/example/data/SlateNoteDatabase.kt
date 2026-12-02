package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FolderEntity::class, NotebookEntity::class, PageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SlateNoteDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun notebookDao(): NotebookDao
    abstract fun pageDao(): PageDao

    companion object {
        @Volatile
        private var INSTANCE: SlateNoteDatabase? = null

        fun getInstance(context: Context): SlateNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SlateNoteDatabase::class.java,
                    "slatenote.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
