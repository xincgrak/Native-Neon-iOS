package com.example.data

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data object NoCredentialAvailable : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

object GoogleAuthManager {
    private const val TAG = "GoogleAuth"

    suspend fun attemptAutoSignIn(context: Context): GoogleSignInOutcome {
        val webClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return executeCredentialRequest(context, credentialManager, request)
    }

    suspend fun signInInteractive(activityContext: Context): GoogleSignInOutcome {
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activityContext)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        return executeCredentialRequest(activityContext, credentialManager, request)
    }

    private suspend fun executeCredentialRequest(
        context: Context,
        credentialManager: CredentialManager,
        request: GetCredentialRequest
    ): GoogleSignInOutcome {
        return try {
            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Error("Google sign-in succeeded without a user session.")
                }
            } else {
                GoogleSignInOutcome.Error("Unsupported credential type returned by Google Sign-In.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled by user", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google accounts found for CredentialManager", e)
            GoogleSignInOutcome.NoCredentialAvailable
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error during Google sign-in", e)
            GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: e.message ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase credential sign-in failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Failed to link Google account.")
        }
    }

    suspend fun signOut(context: Context, detachListenersFirst: suspend () -> Unit = {}) {
        withContext(NonCancellable) {
            detachListenersFirst()
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { err ->
                Log.w(TAG, "Could not clear CredentialManager state cleanly", err)
            }
            Firebase.auth.signOut()
        }
    }
}
