package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerEntity::class,
        RepairJobEntity::class,
        DiagnosticLogEntity::class,
        ChecksumRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JmaithaDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun repairJobDao(): RepairJobDao
    abstract fun diagnosticLogDao(): DiagnosticLogDao
    abstract fun checksumRecordDao(): ChecksumRecordDao

    companion object {
        @Volatile
        private var INSTANCE: JmaithaDatabase? = null

        fun getInstance(context: Context): JmaithaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JmaithaDatabase::class.java,
                    "jmaitha_tech_repair.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
