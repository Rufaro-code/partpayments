package com.zimparkspos.mobile.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import com.zimparkspos.mobile.BuildConfig
import com.zimparkspos.mobile.data.local.AppDatabase
import com.zimparkspos.mobile.data.local.dao.FiscalDeviceDao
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
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            BuildConfig.DB_NAME
        )
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()

    @Provides
    @Singleton
    fun provideFiscalDeviceDao(db: AppDatabase): FiscalDeviceDao =
        db.fiscalDeviceDao()
}