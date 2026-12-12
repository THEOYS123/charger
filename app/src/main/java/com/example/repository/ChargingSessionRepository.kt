package com.example.repository

import com.example.database.ChargingSessionDao
import com.example.database.ChargingSessionEntity
import com.example.database.SessionTelemetryPointEntity
import kotlinx.coroutines.flow.Flow

class ChargingSessionRepository(private val dao: ChargingSessionDao) {

    val allSessions: Flow<List<ChargingSessionEntity>> = dao.observeAllSessions()
    val sessionCount: Flow<Int> = dao.observeSessionCount()
    val pointCount: Flow<Int> = dao.observePointCount()

    fun observeSession(sessionId: Long): Flow<ChargingSessionEntity?> =
        dao.observeSessionById(sessionId)

    fun observeSessionPoints(sessionId: Long): Flow<List<SessionTelemetryPointEntity>> =
        dao.observePointsForSession(sessionId)

    suspend fun getAllSessionsOnce(): List<ChargingSessionEntity> = dao.getAllSessionsOnce()

    suspend fun getSessionById(sessionId: Long): ChargingSessionEntity? = dao.getSessionById(sessionId)

    suspend fun getPointsOnce(sessionId: Long): List<SessionTelemetryPointEntity> =
        dao.getPointsForSessionOnce(sessionId)

    suspend fun getActiveSession(): ChargingSessionEntity? = dao.getActiveSession()

    suspend fun startSession(session: ChargingSessionEntity): Long = dao.insertSession(session)

    suspend fun updateSession(session: ChargingSessionEntity) = dao.updateSession(session)

    suspend fun addPoint(point: SessionTelemetryPointEntity) = dao.insertTelemetryPoint(point)

    suspend fun deleteSession(sessionId: Long) = dao.deleteSessionById(sessionId)

    suspend fun deleteAllSessions() = dao.deleteAllSessions()
}
