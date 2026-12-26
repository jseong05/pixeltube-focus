package com.pixeltube.focus.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChannelGroupEntity::class,
        SubscriptionEntity::class,
        VideoEntity::class,
        QueueItemEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelGroupDao(): ChannelGroupDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun videoDao(): VideoDao
    abstract fun queueDao(): QueueDao
}
