package com.moontir.app.data.api

import com.moontir.app.data.model.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Kontrak antarmuka REST API Retrofit yang memetakan seluruh endpoint backend Moontir.
 * Endpoint yang membutuhkan autentikasi menerima header "Authorization: Bearer <token>".
 */
interface MoontirApiService {

    // Pendaftaran akun baru -> mengembalikan token JWT dan profil user
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    // Login dengan email & password -> mengembalikan token JWT dan profil user
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    // Mengambil profil pengguna yang sedang login
    @GET("api/me")
    suspend fun getMe(@Header("Authorization") token: String): Response<User>

    // Memperbarui nama tampilan pengguna
    @PATCH("api/me")
    suspend fun updateMe(
        @Header("Authorization") token: String,
        @Body request: ProfileUpdateRequest
    ): Response<User>

    // Mengambil katalog seluruh layanan servis dari server
    @GET("api/services")
    suspend fun getServices(): Response<List<Service>>

    // Menghitung rincian estimasi harga berdasarkan ID layanan dan tipe bodi kendaraan
    @POST("api/quote")
    suspend fun getQuote(@Body request: QuoteRequest): Response<Quote>

    // Mengambil daftar kendaraan milik pengguna (Garasi)
    @GET("api/vehicles")
    suspend fun getVehicles(@Header("Authorization") token: String): Response<List<Vehicle>>

    // Menambahkan kendaraan baru ke Garasi pengguna
    @POST("api/vehicles")
    suspend fun addVehicle(
        @Header("Authorization") token: String,
        @Body payload: VehiclePayload
    ): Response<Vehicle>

    // Mengubah data kendaraan berdasarkan ID
    @PATCH("api/vehicles/{id}")
    suspend fun updateVehicle(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body payload: VehiclePayload
    ): Response<Vehicle>

    // Menghapus kendaraan dari Garasi berdasarkan ID
    @DELETE("api/vehicles/{id}")
    suspend fun deleteVehicle(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Map<String, Any>>

    // Pencarian alamat teks -> koordinat (forward geocoding)
    @GET("api/geocode")
    suspend fun geocode(@Query("q") query: String): Response<List<GeocodeResult>>

    // Konversi koordinat (lat, lon) -> nama jalan/alamat (reverse geocoding)
    @GET("api/reverse-geocode")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double
    ): Response<GeocodeResult>

    // Mengambil riwayat & pesanan aktif milik pengguna
    @GET("api/orders")
    suspend fun getOrders(@Header("Authorization") token: String): Response<List<Order>>

    // Membuat pesanan booking servis baru
    @POST("api/orders")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body order: OrderCreate
    ): Response<Order>

    // Menandai pesanan sebagai selesai dikerjakan
    @POST("api/orders/{id}/complete")
    suspend fun completeOrder(
        @Header("Authorization") token: String,
        @Path("id") id: String
    ): Response<Order>

    // Mengirim rating bintang dan ulasan untuk pesanan yang sudah selesai
    @POST("api/orders/{id}/rating")
    suspend fun rateOrder(
        @Header("Authorization") token: String,
        @Path("id") id: String,
        @Body rating: RatingInput
    ): Response<Order>
}
