package com.moontir.app

import android.app.Application
import com.moontir.app.data.local.SessionManager
import com.moontir.app.data.repository.MoontirRepository

/**
 * Kelas Application utama Moontir yang dijalankan pertama kali oleh sistem Android
 * sebelum Activity atau komponen lain dibuat.
 * Berfungsi sebagai penyedia dependensi global (Service Locator sederhana) untuk SessionManager dan Repository.
 */
class MoontirApplication : Application() {

    // Pengelola sesi lokal (token, profil user, preferensi tema/bahasa, kendaraan & order offline)
    lateinit var sessionManager: SessionManager
        private set

    // Pusat pengambilan & pengolahan data (mengatur mode Standalone Offline maupun Remote API)
    lateinit var repository: MoontirRepository
        private set

    override fun onCreate() {
        super.onCreate()
        // Simpan referensi instance global agar dapat diakses dari ViewModel atau helper
        instance = this
        // Inisialisasi SharedPreferences melalui SessionManager
        sessionManager = SessionManager(this)
        // Inisialisasi Repository dengan menyuntikkan SessionManager
        repository = MoontirRepository(sessionManager)
    }

    companion object {
        // Referensi singleton MoontirApplication yang aktif selama siklus hidup aplikasi
        lateinit var instance: MoontirApplication
            private set
    }
}
