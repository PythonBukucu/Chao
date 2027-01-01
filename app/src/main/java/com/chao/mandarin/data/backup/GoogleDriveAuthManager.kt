package com.chao.mandarin.data.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.chao.mandarin.data.local.AppPreferencesRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed interface DriveAuthResult {
    data class Authorized(val accessToken: String) : DriveAuthResult
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthResult
    data class Failed(val message: String) : DriveAuthResult
}

/**
 * Modern Google Identity Services AuthorizationClient wrapper requesting only the
 * non-sensitive `drive.file` scope (no legacy GoogleSignInClient).
 */
@Singleton
class GoogleDriveAuthManager @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    private val preferencesRepository: AppPreferencesRepository
) {
    suspend fun requestAuthorization(context: Context): DriveAuthResult =
        suspendCancellableCoroutine { cont ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
                .build()

            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (!cont.isActive) return@addOnSuccessListener
                    val pendingIntent = result.pendingIntent
                    val token = result.accessToken
                    when {
                        result.hasResolution() && pendingIntent != null -> {
                            cont.resume(DriveAuthResult.NeedsConsent(pendingIntent))
                        }
                        !token.isNullOrBlank() -> {
                            cont.resume(DriveAuthResult.Authorized(token))
                        }
                        else -> {
                            cont.resume(DriveAuthResult.Failed("Drive authorization returned no token"))
                        }
                    }
                }
                .addOnFailureListener { err ->
                    if (!cont.isActive) return@addOnFailureListener
                    cont.resume(DriveAuthResult.Failed(err.message ?: "Drive authorization failed"))
                }
        }

    fun extractAccessTokenFromIntent(context: Context, data: Intent?): Result<String> = runCatching {
        require(data != null) { "Authorization canceled" }
        val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        val token = result.accessToken
        require(!token.isNullOrBlank()) { "Google Drive did not return an access token" }
        token
    }

    suspend fun getSilentAccessToken(): String? {
        return when (val res = requestAuthorization(appContext)) {
            is DriveAuthResult.Authorized -> res.accessToken
            is DriveAuthResult.NeedsConsent, is DriveAuthResult.Failed -> null
        }
    }

    suspend fun markConnected(connected: Boolean) {
        preferencesRepository.setDriveConnected(connected)
    }

    suspend fun disconnect() {
        preferencesRepository.setDriveConnected(false)
        preferencesRepository.setDriveAutoOffload(false)
    }

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    }
}
