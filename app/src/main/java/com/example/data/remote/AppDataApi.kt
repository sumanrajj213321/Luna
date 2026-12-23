package com.example.data.remote

import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header

/** Read-only authenticated client for the first Yuna D1 profile endpoint. */
interface AppDataApi {
    @GET("v1/app/me")
    suspend fun getMyProfile(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>
}

class AppDataClient(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val api: AppDataApi = Retrofit.Builder()
        .baseUrl(BuildConfig.APP_DATA_API_BASE_URL)
        .build()
        .create(AppDataApi::class.java)
) {
    suspend fun getCurrentUserProfile(): Response<ResponseBody> {
        val user = auth.currentUser ?: throw IllegalStateException("Sign in required")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not obtain Firebase ID token")
        return api.getMyProfile("Bearer $token")
    }
}
