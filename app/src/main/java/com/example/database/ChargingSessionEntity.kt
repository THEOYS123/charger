package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "charging_sessions")
data class ChargingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val startLevelPercent: Int,
    val endLevelPercent: Int,
    val durationMillis: Long,
    val avgVoltageV: Double?,
    val avgCurrentMa: Double?,
    val avgPowerWatts: Double?,
    val maxPowerWatts: Double?,
    val avgTemperatureC: Double?,
    val maxTemperatureC: Double?,
    val chargingSource: String,
    val isActive: Boolean = false
)

@Entity(
    tableName = "session_telemetry_points",
    foreignKeys = [
        ForeignKey(
            entity = ChargingSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class SessionTelemetryPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val timestampMillis: Long,
    val levelPercent: Int,
    val voltageV: Double?,
    val currentMa: Double?,
    val powerWatts: Double?,
    val temperatureC: Double?
)
