package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface XtreamApiService {
    @GET
    suspend fun authenticate(
        @Url apiUrl: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>

    @GET
    suspend fun fetchAction(
        @Url apiUrl: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String,
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>

    @GET
    suspend fun fetchVodInfo(
        @Url apiUrl: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("vod_id") vodId: String,
        @Query("action") action: String = "get_vod_info",
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>

    @GET
    suspend fun fetchSeriesInfo(
        @Url apiUrl: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("series_id") seriesId: String,
        @Query("action") action: String = "get_series_info",
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>

    @Streaming
    @GET
    suspend fun downloadPlaylist(
        @Url playlistUrl: String,
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>

    @Streaming
    @GET
    suspend fun downloadXmltv(
        @Url xmltvUrl: String,
        @Query("username") username: String,
        @Query("password") password: String,
        @Header("User-Agent") userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): Response<ResponseBody>
}

object NetworkClientFactory {
    const val DEFAULT_PLAYER_USER_AGENT = "IPTVSmartersPlayer"

    val USER_AGENT_FALLBACKS = listOf(
        DEFAULT_PLAYER_USER_AGENT,
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36",
        "VLC/3.0.20 LibVLC/3.0.20"
    )

    // Deliberately omits HttpLoggingInterceptor so usernames, passwords, and tokenized
    // playlist URLs are never printed to Logcat.
    fun createOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val original = chain.request()
                val builder = original.newBuilder()
                if (original.header("User-Agent") == null) {
                    builder.header("User-Agent", DEFAULT_PLAYER_USER_AGENT)
                }
                if (original.header("Accept") == null) {
                    builder.header("Accept", "application/json, */*")
                }
                if (original.header("Accept-Language") == null) {
                    builder.header("Accept-Language", "en-US,en;q=0.9")
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    fun createXtreamApiService(client: OkHttpClient): XtreamApiService {
        return Retrofit.Builder()
            .baseUrl("https://placeholder.local/")
            .client(client)
            .build()
            .create(XtreamApiService::class.java)
    }
}
