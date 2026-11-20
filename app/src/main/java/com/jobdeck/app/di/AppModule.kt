package com.jobdeck.app.di

import android.content.Context
import androidx.room.Room
import com.jobdeck.app.core.data.OfflineQuickCopyRepository
import com.jobdeck.app.core.data.OfflineResumeRepository
import com.jobdeck.app.core.data.QuickCopyRepository
import com.jobdeck.app.core.data.ResumeRepository
import com.jobdeck.app.core.data.GeneratedContentRepository
import com.jobdeck.app.core.data.OfflineGeneratedContentRepository
import com.jobdeck.app.core.database.ApplyPilotDatabase
import com.jobdeck.app.core.database.QuickCopyDao
import com.jobdeck.app.core.database.ResumeDao
import com.jobdeck.app.core.database.GeneratedContentDao
import com.jobdeck.app.core.ai.AiGenerationRepository
import com.jobdeck.app.core.ai.ChatGptAuthRepository
import com.jobdeck.app.core.ai.OpenAiApiService
import com.jobdeck.app.core.ai.OpenAiAuthService
import com.jobdeck.app.core.ai.OpenAiChatGptAuthRepository
import com.jobdeck.app.core.ai.OpenAiEndpoints
import com.jobdeck.app.core.ai.OpenAiGenerationRepository
import com.jobdeck.app.core.document.MlKitResumeTextExtractor
import com.jobdeck.app.core.document.ResumeTextExtractor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient
import retrofit2.Retrofit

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
    abstract fun bindResumeRepository(repository: OfflineResumeRepository): ResumeRepository

    @Binds
    @Singleton
    abstract fun bindGeneratedContentRepository(
        repository: OfflineGeneratedContentRepository,
    ): GeneratedContentRepository

    @Binds
    @Singleton
    abstract fun bindChatGptAuthRepository(
        repository: OpenAiChatGptAuthRepository,
    ): ChatGptAuthRepository

    @Binds
    @Singleton
    abstract fun bindAiGenerationRepository(
        repository: OpenAiGenerationRepository,
    ): AiGenerationRepository

    @Binds
    @Singleton
    abstract fun bindResumeTextExtractor(extractor: MlKitResumeTextExtractor): ResumeTextExtractor
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideOpenAiAuthService(client: OkHttpClient): OpenAiAuthService = Retrofit.Builder()
        .baseUrl(OpenAiEndpoints.AUTH_BASE)
        .client(client)
        .build()
        .create(OpenAiAuthService::class.java)

    @Provides
    @Singleton
    fun provideOpenAiApiService(client: OkHttpClient): OpenAiApiService = Retrofit.Builder()
        .baseUrl(OpenAiEndpoints.API_BASE)
        .client(client)
        .build()
        .create(OpenAiApiService::class.java)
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
    fun provideResumeDao(database: ApplyPilotDatabase): ResumeDao = database.resumeDao()

    @Provides
    fun provideGeneratedContentDao(database: ApplyPilotDatabase): GeneratedContentDao =
        database.generatedContentDao()
}
