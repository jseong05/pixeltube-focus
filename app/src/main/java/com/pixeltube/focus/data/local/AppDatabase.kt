package com.pixeltube.focus.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChannelGroupEntity::class,
        SubscriptionEntity::class,
        VideoEntity::class,
        QueueItemEntity::class,
        VideoNoteEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun channelGroupDao(): ChannelGroupDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun videoDao(): VideoDao
    abstract fun queueDao(): QueueDao
    abstract fun videoNoteDao(): VideoNoteDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `video_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `videoId` TEXT NOT NULL,
                        `videoTitle` TEXT NOT NULL,
                        `timestampSec` INTEGER NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
