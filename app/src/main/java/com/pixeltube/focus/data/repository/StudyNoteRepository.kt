package com.pixeltube.focus.data.repository

import com.pixeltube.focus.data.local.VideoNoteDao
import com.pixeltube.focus.data.local.VideoNoteEntity
import com.pixeltube.focus.data.model.VideoNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyNoteRepository @Inject constructor(
    private val noteDao: VideoNoteDao
) {
    fun observeNotesForVideo(videoId: String): Flow<List<VideoNote>> =
        noteDao.observeForVideo(videoId).map { list -> list.map { it.toDomain() } }

    fun observeAllNotes(): Flow<List<VideoNote>> =
        noteDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun addNote(
        videoId: String,
        videoTitle: String,
        timestampSec: Int,
        content: String
    ) {
        val trimmed = content.trim()
        if (videoId.isBlank() || trimmed.isEmpty()) return
        noteDao.insert(
            VideoNoteEntity(
                videoId = videoId,
                videoTitle = videoTitle,
                timestampSec = timestampSec.coerceAtLeast(0),
                content = trimmed
            )
        )
    }

    suspend fun deleteNote(id: Long) {
        noteDao.deleteById(id)
    }

    private fun VideoNoteEntity.toDomain() = VideoNote(
        id = id,
        videoId = videoId,
        videoTitle = videoTitle,
        timestampSec = timestampSec,
        content = content,
        createdAtMillis = createdAtMillis
    )
}
