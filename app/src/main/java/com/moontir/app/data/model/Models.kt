package com.moontir.app.data.model

import com.google.gson.annotations.SerializedName

// Data profil pengguna yang terautentikasi
data class User(
    val id: String,
    val name: String,
    val email: String
)

// Respons server/lokal setelah proses login atau registrasi berhasil
data class AuthResponse(
    val token: String,
    val user: User
)

// Payload permintaan registrasi akun baru
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

// Payload permintaan login
data class LoginRequest(
    val email: String,
    val password: String
)

// Payload pembaruan nama pengguna di halaman Profil
data class ProfileUpdateRequest(
    val name: String
)

// Model katalog layanan servis beserta versi teks Inggris & Indonesia (bilingual)
// @SerializedName memetakan field JSON snake_case ke properti camelCase Kotlin
data class Service(
    val id: String,
    val group: String,
    val name: String,
    @SerializedName("name_id") val nameId: String,
    val category: String,
    @SerializedName("category_id") val categoryId: String,
    val description: String,
    @SerializedName("description_id") val descriptionId: String,
    val duration: String,
    @SerializedName("duration_id") val durationId: String,
    val price: Long,
    val featured: Boolean,
    val features: List<String> = emptyList()
)

// Model kendaraan milik pengguna yang tersimpan di Garasi
data class Vehicle(
    val id: String,
    val nickname: String,
    val make: String,
    val model: String,
    val year: String,
    val plate: String,
    val type: String,
    @SerializedName("created_at") val createdAt: String? = null
)

// Payload tambah/ubah data kendaraan tanpa field id
data class VehiclePayload(
    val nickname: String,
    val make: String,
    val model: String,
    val year: String,
    val plate: String,
    val type: String
)

// Alamat lokasi servis lengkap dengan koordinat GPS/pin peta (latitude & longitude)
data class Address(
    val label: String,
    val latitude: Double? = null,
    val longitude: Double? = null
)

// Satu baris komponen biaya pada rincian invoice/quote
data class InvoiceItem(
    val label: String,
    @SerializedName("label_id") val labelId: String? = null,
    val amount: Long
)

// Data ulasan bintang (1–5) dan catatan feedback untuk pesanan yang telah selesai
data class Rating(
    val stars: Int,
    val note: String = "",
    @SerializedName("rated_at") val ratedAt: String? = null
)

// Input pengiriman rating baru ke repository/server
data class RatingInput(
    val stars: Int,
    val note: String = ""
)

// Satu titik riwayat progres pengerjaan pada timeline pesanan (misal: paid, dispatch, completed)
data class StatusHistoryItem(
    val key: String,
    val label: String,
    @SerializedName("label_id") val labelId: String? = null,
    val at: String
)

// Model utama pesanan layanan (mencakup layanan, kendaraan, alamat, jadwal, invoice, pembayaran, & rating)
data class Order(
    val id: String,
    @SerializedName("service_id") val serviceId: String,
    @SerializedName("service_name") val serviceName: String,
    val vehicle: Vehicle,
    val address: Address,
    @SerializedName("schedule_date") val scheduleDate: String,
    @SerializedName("schedule_time") val scheduleTime: String,
    val notes: String = "",
    val status: String,
    @SerializedName("status_history") val statusHistory: List<StatusHistoryItem> = emptyList(),
    val items: List<InvoiceItem> = emptyList(),
    val total: Long,
    @SerializedName("payment_status") val paymentStatus: String,
    @SerializedName("payment_method") val paymentMethod: String? = "pay_after_service",
    @SerializedName("payment_reference") val paymentReference: String? = null,
    @SerializedName("created_at") val createdAt: String,
    val rating: Rating? = null
)

// Payload pengiriman pesanan baru saat user mengonfirmasi booking
data class OrderCreate(
    @SerializedName("service_id") val serviceId: String,
    @SerializedName("vehicle_id") val vehicleId: String,
    val address: Address,
    @SerializedName("schedule_date") val scheduleDate: String,
    @SerializedName("schedule_time") val scheduleTime: String,
    val notes: String = "",
    @SerializedName("payment_method") val paymentMethod: String = "pay_after_service",
    @SerializedName("payment_status") val paymentStatus: String = "unpaid",
    @SerializedName("payment_reference") val paymentReference: String? = null
)

// Hasil kalkulasi estimasi biaya (rincian item, pengali tipe mobil, biaya dasar, & pajak/penanganan)
data class Quote(
    val items: List<InvoiceItem>,
    val total: Long,
    val multiplier: Double,
    @SerializedName("vehicle_type") val vehicleType: String,
    val base: Long,
    val surcharge: Long
)

// Permintaan hitung quote ke API server
data class QuoteRequest(
    @SerializedName("service_id") val serviceId: String,
    @SerializedName("vehicle_type") val vehicleType: String = "Sedan"
)

// Hasil pencarian alamat atau reverse-geocode dari OpenStreetMap Nominatim / Android Geocoder
data class GeocodeResult(
    @SerializedName("displayName") val displayName: String,
    val latitude: Double,
    val longitude: Double,
    @SerializedName("osmId") val osmId: Long? = null
)

// Identitas kartu debit/kredit yang disimpan lokal di Profil untuk pengisian otomatis saat checkout
data class SavedCard(
    val cardNumber: String = "",
    val cardHolder: String = "",
    val expiry: String = "",
    val cvv: String = ""
)
