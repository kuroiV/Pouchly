package com.pouchly.app.di

import android.content.Context
import androidx.room.Room
import com.pouchly.app.core.config.AppConfig
import com.pouchly.app.data.local.db.ApiKeyMetadataDao
import com.pouchly.app.data.local.db.ArtifactDao
import com.pouchly.app.data.local.db.ConversationDao
import com.pouchly.app.data.local.db.McpServerDao
import com.pouchly.app.data.local.db.MessageDao
import com.pouchly.app.data.local.db.PouchlyDatabase
import com.pouchly.app.data.repository.ApiKeyRepositoryImpl
import com.pouchly.app.data.repository.ArtifactRepositoryImpl
import com.pouchly.app.data.repository.ChatRepositoryImpl
import com.pouchly.app.data.repository.McpRepositoryImpl
import com.pouchly.app.data.repository.SettingsRepositoryImpl
import com.pouchly.app.domain.repository.ApiKeyRepository
import com.pouchly.app.domain.repository.ArtifactRepository
import com.pouchly.app.domain.repository.ChatRepository
import com.pouchly.app.domain.repository.McpRepository
import com.pouchly.app.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PouchlyDatabase =
        Room.databaseBuilder(context, PouchlyDatabase::class.java, AppConfig.DATABASE_NAME)
            .addMigrations(PouchlyDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideConversationDao(db: PouchlyDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: PouchlyDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideApiKeyMetadataDao(db: PouchlyDatabase): ApiKeyMetadataDao = db.apiKeyMetadataDao()

    @Provides
    fun provideMcpServerDao(db: PouchlyDatabase): McpServerDao = db.mcpServerDao()

    @Provides
    fun provideArtifactDao(db: PouchlyDatabase): ArtifactDao = db.artifactDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindApiKeyRepository(impl: ApiKeyRepositoryImpl): ApiKeyRepository

    @Binds
    @Singleton
    abstract fun bindMcpRepository(impl: McpRepositoryImpl): McpRepository

    @Binds
    @Singleton
    abstract fun bindArtifactRepository(impl: ArtifactRepositoryImpl): ArtifactRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
