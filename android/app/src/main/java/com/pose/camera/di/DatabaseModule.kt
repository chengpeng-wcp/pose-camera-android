package com.pose.camera.di

import android.content.Context
import androidx.room.Room
import com.pose.camera.data.local.PoseDao
import com.pose.camera.data.local.PoseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PoseDatabase =
        Room.databaseBuilder(context, PoseDatabase::class.java, "pose_camera.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun providePoseDao(db: PoseDatabase): PoseDao = db.poseDao()
}
