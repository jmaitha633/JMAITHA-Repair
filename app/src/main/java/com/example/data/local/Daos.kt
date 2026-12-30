package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)
}

@Dao
interface RepairJobDao {
    @Query("SELECT * FROM repair_jobs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RepairJobEntity>>

    @Query("SELECT COUNT(*) FROM repair_jobs")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(job: RepairJobEntity): Long

    @Update
    suspend fun update(job: RepairJobEntity)

    @Delete
    suspend fun delete(job: RepairJobEntity)
}

@Dao
interface DiagnosticLogDao {
    @Query("SELECT * FROM diagnostic_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<DiagnosticLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: DiagnosticLogEntity): Long

    @Query("DELETE FROM diagnostic_logs")
    suspend fun clearAll()
}

@Dao
interface ChecksumRecordDao {
    @Query("SELECT * FROM checksum_records ORDER BY timestamp DESC LIMIT 100")
    fun observeAll(): Flow<List<ChecksumRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ChecksumRecordEntity): Long

    @Delete
    suspend fun delete(record: ChecksumRecordEntity)
}
