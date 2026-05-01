package com.pose.camera.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [PoseEntity::class], version = 1, exportSchema = false)
abstract class PoseDatabase : RoomDatabase() {
    abstract fun poseDao(): PoseDao
}
