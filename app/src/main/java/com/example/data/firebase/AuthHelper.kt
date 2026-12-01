package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthHelper {
    private const val TAG = "VibePlayAuth"

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientIdResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (clientIdResId == 0) {
            onUnauthenticated()
            return
        }
        val clientId = context.getString(clientIdResId)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: (String) -> Unit = {}
    ) {
        val clientIdResId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (clientIdResId == 0) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val clientId = context.getString(clientIdResId)
        scope.launch {
            try {
                val activity = context as? Activity
                if (activity == null) {
                    onAuthError("Sign-in requires an active screen context.")
                    return@launch
                }

                // This function is called only after the user taps the
                // "Continue with Google" button. Use Google's dedicated button
                // flow here: unlike GetGoogleIdOption's bottom sheet, this flow
                // supports account re-authentication when Google requires it.
                val signInOption = GetSignInWithGoogleOption.Builder(
                    serverClientId = clientId
                ).build()
                val signInRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()

                val cred = credentialManager.getCredential(
                    activity,
                    signInRequest
                ).credential

                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type received.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled("${e.javaClass.simpleName}: ${e.message ?: "No additional details"}")
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }


    fun signInWithEmail(
        email: String,
        password: String,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val result = Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
                val user = result.user ?: throw IllegalStateException("Could not load your account.")
                user.reload().await()
                if (!user.isEmailVerified) {
                    Firebase.auth.signOut()
                    throw IllegalStateException("EMAIL_NOT_VERIFIED: Verify your email with the 6-digit code during sign-up before signing in.")
                }
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Email sign-in failed.")
            }
        }
    }



    private suspend fun otpWorkerRequest(path: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL("https://vibeplay-agora-token.sumanrajj213321.workers.dev/auth/" + path)
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val response = if (text.isBlank()) JSONObject() else JSONObject(text)
            if (status !in 200..299) {
                throw IllegalStateException(response.optString("error").ifBlank { "Request failed ($status)." })
            }
            response
        } finally {
            connection.disconnect()
        }
    }

    fun sendSignupOtp(
        email: String,
        scope: CoroutineScope,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val result = otpWorkerRequest("send-otp", JSONObject().put("email", email.trim()))
                onSuccess(result.optString("message", "Verification code sent. Check your email."))
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Could not send verification code.")
            }
        }
    }

    fun verifyOtpAndCreateAccount(
        email: String,
        password: String,
        otp: String,
        scope: CoroutineScope,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val normalizedEmail = email.trim()
                val verified = otpWorkerRequest(
                    "verify-otp",
                    JSONObject().put("email", normalizedEmail).put("otp", otp.trim())
                )
                val verificationToken = verified.optString("verificationToken")
                if (verificationToken.length != 64) {
                    throw IllegalStateException("Could not verify the code. Request a new one.")
                }
                otpWorkerRequest(
                    "complete-signup",
                    JSONObject().put("email", normalizedEmail)
                        .put("password", password)
                        .put("verificationToken", verificationToken)
                )
                Firebase.auth.signInWithEmailAndPassword(normalizedEmail, password).await()
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Could not verify code and create account.")
            }
        }
    }

    fun sendPasswordResetEmail(email: String, scope: CoroutineScope, onSuccess: () -> Unit, onError: (String) -> Unit) {
        scope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(email.trim()).await()
                onSuccess()
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Could not send password reset email.")
            }
        }
    }

    fun linkEmailToCurrentAccount(
        email: String,
        password: String,
        scope: CoroutineScope,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val user = Firebase.auth.currentUser
                    ?: throw IllegalStateException("Please sign in before linking an email.")
                val credential = EmailAuthProvider.getCredential(email.trim(), password)
                user.linkWithCredential(credential).await()
                onSuccess("Email linked successfully.")
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Unable to link this email. It may already belong to another account.")
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onBeforeSignOut: suspend () -> Unit = {},
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    onBeforeSignOut()
                } catch (e: Exception) {
                    Log.w(TAG, "Pre-signout cleanup warning: ${e.message}")
                }
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
