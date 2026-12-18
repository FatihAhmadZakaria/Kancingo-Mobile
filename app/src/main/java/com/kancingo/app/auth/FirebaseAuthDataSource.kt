package com.kancingo.app.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface FirebaseAuthDataSource {
    fun getCurrentUser(): AuthUser?
    fun observeAuthState(): Flow<AuthUser?>
    suspend fun register(email: String, password: String): AuthUser
    suspend fun login(email: String, password: String): AuthUser
    fun logout()
    suspend fun getIdToken(forceRefresh: Boolean = false): String
}

/**
 * Wraps the configured Android FirebaseAuth SDK.
 * Session persistence is handled natively by FirebaseAuth; tokens and passwords are never cached manually.
 */
class FirebaseAuthDataSourceImpl(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
) : FirebaseAuthDataSource {

    override fun getCurrentUser(): AuthUser? = firebaseAuth.currentUser?.toAuthUser()

    override fun observeAuthState(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toAuthUser())
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    override suspend fun register(email: String, password: String): AuthUser {
        val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Pengguna gagal dibuat di Firebase.")
        return user.toAuthUser()
    }

    override suspend fun login(email: String, password: String): AuthUser {
        val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Gagal memperoleh sesi pengguna.")
        return user.toAuthUser()
    }

    override fun logout() {
        firebaseAuth.signOut()
    }

    override suspend fun getIdToken(forceRefresh: Boolean): String {
        val user = firebaseAuth.currentUser
            ?: throw IllegalStateException("Pengguna belum login.")
        val tokenResult = user.getIdToken(forceRefresh).await()
        return tokenResult.token
            ?: throw IllegalStateException("Firebase ID Token tidak tersedia.")
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        email = email,
        isEmailVerified = isEmailVerified,
    )
}
