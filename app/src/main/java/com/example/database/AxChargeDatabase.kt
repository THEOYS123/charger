package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChargingSessionEntity::class, SessionTelemetryPointEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AxChargeDatabase : RoomDatabase() {

    abstract fun chargingSessionDao(): ChargingSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AxChargeDatabase? = null

        fun getInstance(context: Context): AxChargeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AxChargeDatabase::class.java,
                    "ax_charge_database.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
