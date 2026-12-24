package com.kancingo.app.data.session

import com.kancingo.app.data.remote.UserMeDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds the backend user reference and policy_limits for the active app session.
 * Intentionally kept in-memory only; never stores passwords or Firebase ID Tokens.
 */
interface BackendSessionStore {
    val session: StateFlow<UserMeDto?>
    fun getForFirebaseUid(firebaseUid: String): UserMeDto?
    fun save(user: UserMeDto)
    fun clear()
}

class InMemoryBackendSessionStore : BackendSessionStore {

    private val _session = MutableStateFlow<UserMeDto?>(null)
    override val session: StateFlow<UserMeDto?> = _session.asStateFlow()

    override fun getForFirebaseUid(firebaseUid: String): UserMeDto? {
        val current = _session.value ?: return null
        return if (current.firebaseUid == firebaseUid) current else null
    }

    override fun save(user: UserMeDto) {
        _session.value = user
    }

    override fun clear() {
        _session.value = null
    }
}

object AppBackendSessionStore {
    val instance: BackendSessionStore = InMemoryBackendSessionStore()
}
