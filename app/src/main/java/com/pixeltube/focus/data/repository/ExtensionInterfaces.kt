package com.pixeltube.focus.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extension seam for future Google OAuth 2.0 (Credential Manager + YouTube Data API v3).
 */
interface AuthRepository {
    val isSignedIn: Flow<Boolean>
    val accountLabel: Flow<String?>
    suspend fun signIn(): Result<Unit>
    suspend fun signOut()
}

/**
 * Extension seam for future Supabase cloud sync (notes, groups, watch states).
 */
interface SyncRepository {
    val lastSyncedAtMillis: Flow<Long?>
    suspend fun pushPendingChanges(): Result<Unit>
    suspend fun pullRemoteChanges(): Result<Unit>
}

@Singleton
class LocalOnlyAuthRepository @Inject constructor() : AuthRepository {
    override val isSignedIn: Flow<Boolean> = MutableStateFlow(false)
    override val accountLabel: Flow<String?> = MutableStateFlow("로컬 모드 (OAuth 미연결)")
    override suspend fun signIn(): Result<Unit> = Result.failure(
        UnsupportedOperationException("Phase 2에서 Google OAuth 연동 예정")
    )
    override suspend fun signOut() = Unit
}

@Singleton
class NoOpSyncRepository @Inject constructor() : SyncRepository {
    private val lastSynced = MutableStateFlow<Long?>(null)
    override val lastSyncedAtMillis: Flow<Long?> = lastSynced
    override suspend fun pushPendingChanges(): Result<Unit> = Result.success(Unit)
    override suspend fun pullRemoteChanges(): Result<Unit> = Result.success(Unit)
}
