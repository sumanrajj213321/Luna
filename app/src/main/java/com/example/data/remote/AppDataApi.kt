package com.example.data.remote

import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header

/**
 * Read-only entry point for the authenticated D1 profile API.
 *
 * Callers must still validate the response and retain their Firestore fallback
 * until the D1 profile mapping and live-data migration are fully verified.
 */
interface AppDataApi {
    @GET("v1/app/me")
    suspend fun getMyProfile(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>

    companion object {
        fun create(auth: FirebaseAuth = FirebaseAuth.getInstance()): AppDataApi {
            val retrofit = Retrofit.Builder()
                .baseUrl(BuildConfig.APP_DATA_API_BASE_URL)
                .build()
            val service = retrofit.create(AppDataApi::class.java)
            return object : AppDataApi {
                override suspend fun getMyProfile(authorization: String): Response<ResponseBody> =
                    service.getMyProfile(authorization)

                suspend fun getCurrentUserProfile(): Response<ResponseBody> {
                    val user = auth.currentUser
                        ?: throw IllegalStateException("Sign in required")
                    val token = user.getIdToken(false).await().token
                        ?: throw IllegalStateException("Could not obtain Firebase ID token")
                    return service.getMyProfile("Bearer $token")
                }
            }
        }
    }
}
