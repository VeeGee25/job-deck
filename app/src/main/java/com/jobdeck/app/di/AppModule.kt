package com.jobdeck.app.di

import android.content.Context
import androidx.room.Room
import com.jobdeck.app.core.data.OfflineQuickCopyRepository
import com.jobdeck.app.core.data.OfflineProfileRepository
import com.jobdeck.app.core.data.OfflineResumeRepository
import com.jobdeck.app.core.data.ProfileRepository
import com.jobdeck.app.core.data.QuickCopyRepository
import com.jobdeck.app.core.data.ResumeRepository
import com.jobdeck.app.core.database.ApplyPilotDatabase
import com.jobdeck.app.core.database.ProfileDao
import com.jobdeck.app.core.database.QuickCopyDao
import com.jobdeck.app.core.database.ResumeDao
import com.jobdeck.app.core.document.MlKitResumeTextExtractor
import com.jobdeck.app.core.document.ResumeTextExtractor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindQuickCopyRepository(
        repository: OfflineQuickCopyRepository,
    ): QuickCopyRepository

    @Binds
    @Singleton
    abstract fun bindProfileRepository(repository: OfflineProfileRepository): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindResumeRepository(repository: OfflineResumeRepository): ResumeRepository

    @Binds
    @Singleton
    abstract fun bindResumeTextExtractor(extractor: MlKitResumeTextExtractor): ResumeTextExtractor
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ApplyPilotDatabase =
        Room.databaseBuilder(context, ApplyPilotDatabase::class.java, "applypilot.db").build()

    @Provides
    fun provideQuickCopyDao(database: ApplyPilotDatabase): QuickCopyDao = database.quickCopyDao()

    @Provides
    fun provideProfileDao(database: ApplyPilotDatabase): ProfileDao = database.profileDao()

    @Provides
    fun provideResumeDao(database: ApplyPilotDatabase): ResumeDao = database.resumeDao()
}
