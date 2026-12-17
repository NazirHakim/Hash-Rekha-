package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PalmReadingEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HastRekhaDatabase : RoomDatabase() {
    abstract fun palmReadingDao(): PalmReadingDao

    companion object {
        @Volatile
        private var INSTANCE: HastRekhaDatabase? = null

        fun getInstance(context: Context): HastRekhaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HastRekhaDatabase::class.java,
                    "hast_rekha_local.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
