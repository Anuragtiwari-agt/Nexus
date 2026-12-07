package com.nexusremote.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PairedComputerEntity::class, ActivityLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NexusDatabase : RoomDatabase() {
    abstract fun pairedComputerDao(): PairedComputerDao
    abstract fun activityLogDao(): ActivityLogDao
}
