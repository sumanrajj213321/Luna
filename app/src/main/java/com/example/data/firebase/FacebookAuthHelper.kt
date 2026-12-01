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
        val registryOwner = activity as? androidx.activity.result.ActivityResultRegistryOwner
        if (registryOwner == null) {
            onError("Facebook sign-in requires a ComponentActivity.")
            return
        }
        LoginManager.getInstance().logInWithReadPermissions(
            registryOwner,
            callbackManager,
            listOf("public_profile", "email")
        )
    }
}
