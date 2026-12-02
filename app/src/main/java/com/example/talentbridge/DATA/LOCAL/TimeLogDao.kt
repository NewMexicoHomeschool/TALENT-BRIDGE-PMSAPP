package com.example.talentbridge.DATA.LOCAL

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeLogDao {

    @Query("SELECT * FROM time_logs WHERE clockOutMillis IS NULL LIMIT 1")
    fun getActiveShift(): Flow<TimeLogEntity?>

    @Query("SELECT * FROM time_logs ORDER BY clockInMillis DESC")
    fun getAllTimeLogs(): Flow<List<TimeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeLog(log: TimeLogEntity): Long

    @Update
    suspend fun updateTimeLog(log: TimeLogEntity)
}
