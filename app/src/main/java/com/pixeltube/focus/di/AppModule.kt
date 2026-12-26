package com.pixeltube.focus.di

import android.content.Context
import androidx.room.Room
import com.pixeltube.focus.data.local.AppDatabase
import com.pixeltube.focus.data.local.ChannelGroupDao
import com.pixeltube.focus.data.local.QueueDao
import com.pixeltube.focus.data.local.SubscriptionDao
import com.pixeltube.focus.data.local.VideoDao
import com.pixeltube.focus.data.repository.AuthRepository
import com.pixeltube.focus.data.repository.LocalOnlyAuthRepository
import com.pixeltube.focus.data.repository.NoOpSyncRepository
import com.pixeltube.focus.data.repository.SyncRepository
import com.pixeltube.focus.player.PlaybackController
import com.pixeltube.focus.player.PlaybackProvider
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
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "pixeltube_focus.db"
        ).addMigrations(AppDatabase.MIGRATION_1_2).build()

    @Provides
    fun provideChannelGroupDao(db: AppDatabase): ChannelGroupDao = db.channelGroupDao()

    @Provides
    fun provideSubscriptionDao(db: AppDatabase): SubscriptionDao = db.subscriptionDao()

    @Provides
    fun provideVideoDao(db: AppDatabase): VideoDao = db.videoDao()

    @Provides
    fun provideQueueDao(db: AppDatabase): QueueDao = db.queueDao()

    @Provides
    fun provideVideoNoteDao(db: AppDatabase): com.pixeltube.focus.data.local.VideoNoteDao =
        db.videoNoteDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: LocalOnlyAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: NoOpSyncRepository): SyncRepository

    @Binds
    @Singleton
    abstract fun bindPlaybackProvider(impl: PlaybackController): PlaybackProvider
}
