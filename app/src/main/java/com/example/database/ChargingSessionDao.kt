package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChargingSessionDao {

    @Query("SELECT * FROM charging_sessions ORDER BY startTimeMillis DESC")
    fun observeAllSessions(): Flow<List<ChargingSessionEntity>>

    @Query("SELECT * FROM charging_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAllSessionsOnce(): List<ChargingSessionEntity>

    @Query("SELECT * FROM charging_sessions WHERE id = :sessionId")
    fun observeSessionById(sessionId: Long): Flow<ChargingSessionEntity?>

    @Query("SELECT * FROM charging_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): ChargingSessionEntity?

    @Query("SELECT * FROM charging_sessions WHERE isActive = 1 ORDER BY startTimeMillis DESC LIMIT 1")
    suspend fun getActiveSession(): ChargingSessionEntity?

    @Query("SELECT * FROM session_telemetry_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    fun observePointsForSession(sessionId: Long): Flow<List<SessionTelemetryPointEntity>>

    @Query("SELECT * FROM session_telemetry_points WHERE sessionId = :sessionId ORDER BY timestampMillis ASC")
    suspend fun getPointsForSessionOnce(sessionId: Long): List<SessionTelemetryPointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChargingSessionEntity): Long

    @Update
    suspend fun updateSession(session: ChargingSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTelemetryPoint(point: SessionTelemetryPointEntity)

    @Query("DELETE FROM charging_sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("DELETE FROM charging_sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT COUNT(*) FROM charging_sessions")
    fun observeSessionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM session_telemetry_points")
    fun observePointCount(): Flow<Int>
}
