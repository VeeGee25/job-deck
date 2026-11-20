package com.jobdeck.app.core.ai

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Streaming
import retrofit2.http.Url

interface OpenAiAuthService {
    @FormUrlEncoded
    @POST("api/accounts/oauth/token")
    suspend fun exchangeCode(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("client_id") clientId: String,
        @Field("code") code: String,
        @Field("code_verifier") codeVerifier: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("resource") resource: String = OpenAiEndpoints.RESOURCE,
    ): Response<ResponseBody>

    @FormUrlEncoded
    @POST("api/accounts/oauth/token")
    suspend fun refresh(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("client_id") clientId: String,
        @Field("refresh_token") refreshToken: String,
        @Field("resource") resource: String = OpenAiEndpoints.RESOURCE,
    ): Response<ResponseBody>

    @GET(".well-known/openid-configuration")
    suspend fun discovery(): Response<ResponseBody>

    @FormUrlEncoded
    @POST
    suspend fun revoke(
        @Url endpoint: String,
        @Field("token") token: String,
        @Field("token_type_hint") tokenTypeHint: String = "refresh_token",
        @Field("client_id") clientId: String,
    ): Response<ResponseBody>
}

interface OpenAiApiService {
    @GET("v1/models")
    suspend fun models(@Header("Authorization") authorization: String): Response<ResponseBody>

    @Streaming
    @POST("v1/responses")
    fun responses(
        @Header("Authorization") authorization: String,
        @Body body: RequestBody,
    ): Call<ResponseBody>
}

object OpenAiEndpoints {
    const val AUTH_BASE = "https://auth.openai.com/"
    const val API_BASE = "https://api.openai.com/"
    const val AUTHORIZE = "https://auth.openai.com/api/accounts/authorize"
    const val JWKS = "https://auth.openai.com/.well-known/jwks.json"
    const val ISSUER = "https://auth.openai.com"
    const val RESOURCE = "https://api.openai.com/v1"
}
