package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalLedgerEntryEntity::class,
        LocalProductEntity::class,
        LocalTransactionEntity::class,
        LocalAdCampaignEntity::class,
        LocalAnalyticsEventEntity::class,
        LocalSupportMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LabaProDatabase : RoomDatabase() {
    abstract fun labaProDao(): LabaProDao

    companion object {
        @Volatile
        private var INSTANCE: LabaProDatabase? = null

        fun getInstance(context: Context): LabaProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LabaProDatabase::class.java,
                    "kassaku_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
