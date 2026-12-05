package com.example.recloth.data.auth

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.recloth.BuildConfig
import com.example.recloth.R
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AuthUser(
    val uid: String,
    val displayName: String?,
    val photoUrl: String?,
)

sealed interface SignInResult {
    data object Success : SignInResult
    data object Cancelled : SignInResult
    data class Failure(@StringRes val message: Int) : SignInResult
}

interface AuthRepository {
    /** False when the build has no Firebase config; the UI then offers guest browsing. */
    val isSignInAvailable: Boolean
    val currentUser: StateFlow<AuthUser?>

    /** [activityContext] must be an Activity: Credential Manager shows its account picker from it. */
    suspend fun signIn(activityContext: Context): SignInResult
    fun signOut()
}

class FirebaseAuthRepository(
    context: Context,
    private val appScope: CoroutineScope,
) : AuthRepository {

    private val appContext = context.applicationContext

    override val isSignInAvailable: Boolean =
        BuildConfig.FIREBASE_CONFIGURED &&
            BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() &&
            FirebaseApp.getApps(appContext).isNotEmpty()

    // Never touch FirebaseAuth when Firebase isn't initialised: getInstance() would throw.
    private val firebaseAuth: FirebaseAuth? = if (isSignInAvailable) FirebaseAuth.getInstance() else null
    private val credentialManager by lazy { CredentialManager.create(appContext) }

    private val _currentUser = MutableStateFlow(firebaseAuth?.currentUser?.toAuthUser())
    override val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    init {
        firebaseAuth?.addAuthStateListener { _currentUser.value = it.currentUser?.toAuthUser() }
    }

    override suspend fun signIn(activityContext: Context): SignInResult {
        val auth = firebaseAuth ?: return SignInResult.Failure(R.string.login_firebase_missing)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credential = credentialManager.getCredential(activityContext, request).credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                Log.w(TAG, "Unexpected credential type: ${credential.type}")
                return SignInResult.Failure(R.string.login_error_generic)
            }
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
            // Publish immediately rather than waiting for the auth-state listener's next post.
            _currentUser.value = user?.toAuthUser()
            SignInResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            SignInResult.Failure(R.string.login_error_no_account)
        } catch (e: FirebaseNetworkException) {
            SignInResult.Failure(R.string.login_error_network)
        } catch (e: Exception) {
            Log.w(TAG, "Google sign-in failed", e)
            SignInResult.Failure(R.string.login_error_generic)
        }
    }

    override fun signOut() {
        firebaseAuth?.signOut()
        // Update synchronously so screens reacting to the user don't see a stale signed-in value.
        _currentUser.value = null
        // Clearing the credential state outlives whichever screen asked for the sign-out.
        appScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't clear credential state", e)
            }
        }
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}

private fun FirebaseUser.toAuthUser() = AuthUser(
    uid = uid,
    displayName = displayName?.takeIf { it.isNotBlank() },
    photoUrl = photoUrl?.toString(),
)

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        val error = task.exception
        when {
            error != null -> cont.resumeWithException(error)
            task.isCanceled -> cont.cancel()
            else -> cont.resume(task.result)
        }
    }
}
