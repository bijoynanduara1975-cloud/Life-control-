package com.example.data.sync

/**
 * Optional cloud sync abstraction so LifeControl stays 100% offline-first on Room,
 * while making it straightforward to plug in a Firebase Firestore implementation later.
 */
interface CloudSyncAdapter {
    val isConnected: Boolean
    val statusLabel: String
    suspend fun pushPendingChanges(): Result<Unit>
    suspend fun pullRemoteSnapshot(): Result<Unit>
}

class LocalOnlySyncAdapter : CloudSyncAdapter {
    override val isConnected: Boolean = false
    override val statusLabel: String = "Offline (Room Local Storage)"

    override suspend fun pushPendingChanges(): Result<Unit> = Result.success(Unit)

    override suspend fun pullRemoteSnapshot(): Result<Unit> = Result.success(Unit)
}
