package com.example.data.api

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.GeminiRequest
import com.example.data.model.GeminiResponse
import com.example.security.SecureKeyStoreHelper
import com.squareup.moshi.Moshi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST("v1beta/models/$GEMINI_MODEL_ID:generateContent")
    suspend fun generateContent(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse

    @Streaming
    @POST("v1beta/models/$GEMINI_MODEL_ID:streamGenerateContent")
    suspend fun streamGenerateContent(
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest,
        @Query("alt") alt: String = "sse"
    ): Response<ResponseBody>

    companion object {
        const val GEMINI_MODEL_ID = "gemini-4-hydrogen"
    }
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    @Volatile
    private var androidPackageName: String? = null

    @Volatile
    private var androidCertSha1: String? = null

    fun configureAppIdentity(context: Context) {
        if (androidPackageName != null) return
        val appCtx = context.applicationContext
        androidPackageName = appCtx.packageName
        androidCertSha1 = SecureKeyStoreHelper.computeAppCertSha1Hex(appCtx)
    }

    private val appIdentityInterceptor = Interceptor { chain ->
        val builder = chain.request().newBuilder()
        androidPackageName?.let { pkg ->
            builder.header("X-Android-Package", pkg)
        }
        androidCertSha1?.let { cert ->
            builder.header("X-Android-Cert", cert)
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        redactHeader("x-goog-api-key")
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(appIdentityInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    internal val moshi: Moshi = Moshi.Builder().build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}
