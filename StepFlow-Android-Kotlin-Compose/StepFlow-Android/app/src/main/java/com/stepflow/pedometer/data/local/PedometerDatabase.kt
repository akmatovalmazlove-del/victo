package com.stepflow.pedometer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.stepflow.pedometer.data.local.dao.StepsDao
import com.stepflow.pedometer.data.local.entity.DailyRecordEntity
import com.stepflow.pedometer.data.local.entity.HourlyActivityEntity

@Database(
    entities = [
        DailyRecordEntity::class,
        HourlyActivityEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PedometerDatabase : RoomDatabase() {

    abstract fun stepsDao(): StepsDao

    companion object {
        @Volatile
        private var INSTANCE: PedometerDatabase? = null

        fun getInstance(context: Context): PedometerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PedometerDatabase::class.java,
                    "stepflow_pedometer.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
