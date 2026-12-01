package com.example.data.firebase

import android.app.Activity
import android.content.Intent
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

object FacebookAuthHelper {
    private val callbackManager: CallbackManager = CallbackManager.Factory.create()

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        callbackManager.onActivityResult(requestCode, resultCode, data)
    }

    fun signIn(activity: Activity, onSuccess: () -> Unit, onError: (String) -> Unit) {
        LoginManager.getInstance().registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                val credential = FacebookAuthProvider.getCredential(result.accessToken.token)
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        FirebaseAuth.getInstance().signInWithCredential(credential).await()
                        onSuccess()
                    } catch (error: Exception) {
                        onError(error.localizedMessage ?: "Facebook sign-in failed.")
                    }
                }
            }

            override fun onCancel() {
                onError("Facebook sign-in cancelled.")
            }

            override fun onError(error: FacebookException) {
                onError(error.localizedMessage ?: "Facebook sign-in failed.")
            }
        })
        // Launch through the Activity overload; registering an Activity Result launcher
        // inside a Compose click can crash after the Activity has reached STARTED.
        try {
            LoginManager.getInstance().logInWithReadPermissions(
                activity,
                listOf("public_profile", "email")
            )
        } catch (error: Exception) {
            onError(error.localizedMessage ?: "Unable to open Facebook sign-in.")
        }
    }
}
