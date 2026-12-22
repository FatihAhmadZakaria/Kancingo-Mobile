package com.kancingo.app.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

interface FirebaseAuthDataSource {
    fun getCurrentUser(): AuthUser?
    fun observeAuthState(): Flow<AuthUser?>
    suspend fun register(email: String, password: String, fullName: String = ""): AuthUser
    suspend fun login(email: String, password: String): AuthUser
    suspend fun signInWithGoogle(googleIdToken: String): AuthUser
    suspend fun sendPasswordResetEmail(email: String)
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

    override suspend fun register(email: String, password: String, fullName: String): AuthUser {
        val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Unable to create user account in Firebase.")
        val trimmedName = fullName.trim()
        if (trimmedName.isNotEmpty()) {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(trimmedName)
                .build()
            user.updateProfile(profileUpdates).await()
        }
        val refreshedUser = firebaseAuth.currentUser ?: user
        return refreshedUser.toAuthUser(
            fallbackDisplayName = trimmedName.ifEmpty { null },
            fallbackProviderId = AuthUser.PROVIDER_PASSWORD,
        )
    }

    override suspend fun login(email: String, password: String): AuthUser {
        val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        val user = result.user ?: throw IllegalStateException("Unable to retrieve authenticated user session.")
        return user.toAuthUser(fallbackProviderId = AuthUser.PROVIDER_PASSWORD)
    }

    override suspend fun signInWithGoogle(googleIdToken: String): AuthUser {
        val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
        val result = firebaseAuth.signInWithCredential(credential).await()
        val user = result.user ?: throw IllegalStateException("Unable to complete Google Sign-In with Firebase.")
        return user.toAuthUser(fallbackProviderId = AuthUser.PROVIDER_GOOGLE)
    }

    override suspend fun sendPasswordResetEmail(email: String) {
        firebaseAuth.sendPasswordResetEmail(email).await()
    }

    override fun logout() {
        firebaseAuth.signOut()
    }

    override suspend fun getIdToken(forceRefresh: Boolean): String {
        val user = firebaseAuth.currentUser
            ?: throw IllegalStateException("User is not signed in.")
        val tokenResult = user.getIdToken(forceRefresh).await()
        return tokenResult.token
            ?: throw IllegalStateException("Firebase ID Token is unavailable.")
    }

    private fun FirebaseUser.toAuthUser(
        fallbackDisplayName: String? = null,
        fallbackProviderId: String = AuthUser.PROVIDER_PASSWORD,
    ): AuthUser {
        val resolvedProvider = providerData
            .map { it.providerId }
            .firstOrNull { it.isNotBlank() && it != "firebase" }
            ?: fallbackProviderId

        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: providerData.firstOrNull { !it.displayName.isNullOrBlank() }?.displayName
            ?: fallbackDisplayName

        val resolvedEmail = email?.takeIf { it.isNotBlank() }
            ?: providerData.firstOrNull { !it.email.isNullOrBlank() }?.email

        return AuthUser(
            uid = uid,
            email = resolvedEmail,
            isEmailVerified = isEmailVerified,
            displayName = resolvedName,
            providerId = resolvedProvider,
        )
    }
}
