package com.moontir.app.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Singleton penyedia klien Retrofit & OkHttp untuk komunikasi HTTP ke backend FastAPI Moontir.
 * Mendukung penggantian baseUrl secara dinamis dari menu Pengaturan di halaman Profil.
 */
object ApiClient {
    private var currentBaseUrl: String? = null
    private var currentService: MoontirApiService? = null

    // Klien HTTP dengan logging request/response serta timeout 15 detik agar tidak menggantung
    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    // Mengembalikan instance MoontirApiService; membangun ulang Retrofit hanya jika baseUrl berubah
    fun getService(baseUrl: String): MoontirApiService {
        val sanitized = if (!baseUrl.endsWith("/")) "$baseUrl/" else baseUrl
        if (currentService == null || currentBaseUrl != sanitized) {
            currentBaseUrl = sanitized
            val retrofit = Retrofit.Builder()
                .baseUrl(sanitized)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            currentService = retrofit.create(MoontirApiService::class.java)
        }
        return currentService!!
    }
}
