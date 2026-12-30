package com.example.data.local

import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.Locale

class RepairRepository(
    private val customerDao: CustomerDao,
    private val repairJobDao: RepairJobDao,
    private val diagnosticLogDao: DiagnosticLogDao,
    private val checksumRecordDao: ChecksumRecordDao
) {
    val customers: Flow<List<CustomerEntity>> = customerDao.observeAll()
    val repairJobs: Flow<List<RepairJobEntity>> = repairJobDao.observeAll()
    val diagnosticLogs: Flow<List<DiagnosticLogEntity>> = diagnosticLogDao.observeRecent()
    val checksumRecords: Flow<List<ChecksumRecordEntity>> = checksumRecordDao.observeAll()

    suspend fun addCustomer(customer: CustomerEntity): Long = customerDao.insert(customer)
    suspend fun updateCustomer(customer: CustomerEntity) = customerDao.update(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = customerDao.delete(customer)

    suspend fun nextJobReference(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val seq = repairJobDao.countAll() + 1
        return String.format(Locale.US, "JTR-%d-%04d", year, seq)
    }

    suspend fun addRepairJob(job: RepairJobEntity): Long = repairJobDao.insert(job)
    suspend fun updateRepairJob(job: RepairJobEntity) =
        repairJobDao.update(job.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteRepairJob(job: RepairJobEntity) = repairJobDao.delete(job)

    suspend fun logDiagnostic(log: DiagnosticLogEntity): Long = diagnosticLogDao.insert(log)
    suspend fun clearDiagnosticLogs() = diagnosticLogDao.clearAll()

    suspend fun saveChecksumRecord(record: ChecksumRecordEntity): Long =
        checksumRecordDao.insert(record)
    suspend fun deleteChecksumRecord(record: ChecksumRecordEntity) =
        checksumRecordDao.delete(record)
}
