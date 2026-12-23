package com.example.data.remote

import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/** Read-only authenticated client for the first Yuna D1 profile endpoint. */
interface AppDataApi {
    @GET("v1/app/me")
    suspend fun getMyProfile(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>

    @GET("v1/app/conversations")
    suspend fun getConversations(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 30
    ): Response<ResponseBody>

    @GET("v1/app/notifications")
    suspend fun getNotifications(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 10,
        @Query("before") before: String? = null
    ): Response<ResponseBody>

    @GET("v1/app/conversations/{conversationId}/messages")
    suspend fun getMessages(
        @Header("Authorization") authorization: String,
        @Path("conversationId") conversationId: String,
        @Query("limit") limit: Int = 30,
        @Query("before") before: String? = null
    ): Response<ResponseBody>
}

class AppDataClient(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val api: AppDataApi = Retrofit.Builder()
        .baseUrl(BuildConfig.APP_DATA_API_BASE_URL)
        .build()
        .create(AppDataApi::class.java)
) {
    private suspend fun authorizationHeader(): String {
        val user = auth.currentUser ?: throw IllegalStateException("Sign in required")
        val token = user.getIdToken(false).await().token
            ?: throw IllegalStateException("Could not obtain Firebase ID token")
        return "Bearer $token"
    }

    suspend fun getCurrentUserProfile(): Response<ResponseBody> =
        api.getMyProfile(authorizationHeader())

    suspend fun getConversations(limit: Int = 30): Response<ResponseBody> =
        api.getConversations(authorizationHeader(), limit)

    suspend fun getMessages(
        conversationId: String,
        limit: Int = 30,
        before: String? = null
    ): Response<ResponseBody> = api.getMessages(authorizationHeader(), conversationId, limit, before)
}
