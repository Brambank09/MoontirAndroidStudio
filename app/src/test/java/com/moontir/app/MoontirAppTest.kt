package com.moontir.app

import com.google.gson.Gson
import com.moontir.app.data.model.*
import com.moontir.app.ui.components.formatRupiah
import com.moontir.app.ui.i18n.getAppStrings
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.roundToLong

class MoontirAppTest {

    private val gson = Gson()

    @Test
    fun testFormatRupiah() {
        val formatted = formatRupiah(185000L)
        assertTrue(formatted.contains("185.000") || formatted.contains("185,000"))
        assertTrue(formatted.contains("Rp"))
    }

    @Test
    fun testBilingualStrings() {
        val en = getAppStrings("en")
        val id = getAppStrings("id")

        assertEquals("Premium car care.", en.welcome)
        assertEquals("Perawatan mobil premium.", id.welcome)

        assertEquals("Sign in", en.signIn)
        assertEquals("Masuk", id.signIn)

        assertEquals("HOME", en.home)
        assertEquals("BERANDA", id.home)

        assertEquals("GARAGE", en.garage)
        assertEquals("GARASI", id.garage)
    }

    @Test
    fun testServiceJsonParsing() {
        val json = """
            {
                "id": "care",
                "group": "light",
                "name": "Essential Car Care",
                "name_id": "Perawatan Mobil Esensial",
                "category": "Light Service",
                "category_id": "Layanan Cepat",
                "description": "A practical checkup for everyday driving confidence.",
                "description_id": "Pemeriksaan praktis untuk berkendara sehari-hari.",
                "duration": "90 minutes",
                "duration_id": "90 menit",
                "price": 185000,
                "featured": false,
                "features": ["Fluid check", "Battery check", "Tire pressure"]
            }
        """.trimIndent()

        val service = gson.fromJson(json, Service::class.java)
        assertEquals("care", service.id)
        assertEquals("light", service.group)
        assertEquals("Essential Car Care", service.name)
        assertEquals("Perawatan Mobil Esensial", service.nameId)
        assertEquals(185000L, service.price)
        assertEquals(3, service.features.size)
    }

    @Test
    fun testVehicleJsonParsing() {
        val json = """
            {
                "id": "veh-123",
                "nickname": "Daily Sedan",
                "make": "Toyota",
                "model": "Camry",
                "year": "2023",
                "plate": "B 1234 XYZ",
                "type": "Sedan",
                "created_at": "2026-09-28T00:00:00Z"
            }
        """.trimIndent()

        val vehicle = gson.fromJson(json, Vehicle::class.java)
        assertEquals("veh-123", vehicle.id)
        assertEquals("Daily Sedan", vehicle.nickname)
        assertEquals("Toyota", vehicle.make)
        assertEquals("Camry", vehicle.model)
        assertEquals("Sedan", vehicle.type)
    }

    @Test
    fun testQuoteCalculationMatchingBackend() {
        val multipliers = mapOf(
            "Sedan" to 1.0,
            "Hatchback" to 1.0,
            "MPV" to 1.15,
            "SUV" to 1.25,
            "Truck" to 1.40,
            "Pickup" to 1.30
        )

        val basePrice = 275000L // Moon Shine Detail
        val suvMultiplier = multipliers["SUV"]!!
        val calculatedTotal = (Math.round((basePrice * suvMultiplier) / 500.0) * 500).toLong()
        val surcharge = calculatedTotal - basePrice

        assertEquals(344000L, calculatedTotal)
        assertEquals(69000L, surcharge)
        assertTrue(calculatedTotal > basePrice)
    }

    @Test
    fun testOrderJsonParsing() {
        val json = """
            {
                "id": "ord-abc",
                "service_id": "shine",
                "service_name": "Moon Shine Detail",
                "vehicle": {
                    "id": "v1",
                    "nickname": "Innova",
                    "make": "Toyota",
                    "model": "Innova",
                    "year": "2022",
                    "plate": "B 5678 DEF",
                    "type": "MPV"
                },
                "address": {
                    "label": "Jl. Pandanaran 10, Semarang",
                    "latitude": -6.985,
                    "longitude": 110.415
                },
                "schedule_date": "2026-09-29",
                "schedule_time": "09:00 – 11:00",
                "notes": "Gate code #1234",
                "status": "dispatch",
                "status_history": [
                    {
                        "key": "dispatch",
                        "label": "Dispatch confirmed",
                        "label_id": "Dispatch dikonfirmasi",
                        "at": "2026-09-28T05:00:00Z"
                    }
                ],
                "items": [
                    {
                        "label": "Moon Shine Detail",
                        "label_id": "Detail Moon Shine",
                        "amount": 275000
                    },
                    {
                        "label": "Tax and handling fees",
                        "label_id": "Pajak dan biaya penanganan",
                        "amount": 41500
                    }
                ],
                "total": 316500,
                "payment_status": "unpaid",
                "created_at": "2026-09-28T05:00:00Z"
            }
        """.trimIndent()

        val order = gson.fromJson(json, Order::class.java)
        assertEquals("ord-abc", order.id)
        assertEquals("shine", order.serviceId)
        assertEquals("Moon Shine Detail", order.serviceName)
        assertEquals("dispatch", order.status)
        assertEquals(316500L, order.total)
        assertEquals(2, order.items.size)
        assertEquals("Tax and handling fees", order.items[1].label)
        assertEquals("Pajak dan biaya penanganan", order.items[1].labelId)
        assertEquals("unpaid", order.paymentStatus)
    }

    @Test
    fun testEmergencyServicesAndBilingualCategories() {
        val en = getAppStrings("en")
        val id = getAppStrings("id")

        assertEquals("Emergency service", en.groupEmergency)
        assertEquals("Layanan darurat", id.groupEmergency)

        assertEquals("Car service", en.groupCarService)
        assertEquals("Servis mobil", id.groupCarService)

        assertEquals("EMERGENCY SERVICE", en.emergencyBannerTitle)
        assertEquals("LAYANAN DARURAT", id.emergencyBannerTitle)

        assertEquals("App Version", en.appVersion)
        assertEquals("Versi Aplikasi", id.appVersion)

        assertEquals("Complete now", en.completeNow)
        assertEquals("Selesaikan sekarang", id.completeNow)
        assertEquals("Service completed", en.serviceCompleted)
        assertEquals("Servis selesai", id.serviceCompleted)
        assertEquals("Tax and handling fees", en.taxAndHandling)
        assertEquals("Pajak dan biaya penanganan", id.taxAndHandling)
    }

    @Test
    fun testMultiServiceQuoteCalculation() {
        // Test combining Oil Change (290,000) and Full Tune-Up (350,000)
        val oilChangePrice = 290000L
        val tuneUpPrice = 350000L
        val subtotal = oilChangePrice + tuneUpPrice // 640,000

        val multipliers = mapOf("SUV" to 1.25)
        val suvMultiplier = multipliers["SUV"]!!
        val calculatedTotal = (Math.round((subtotal * suvMultiplier) / 500.0) * 500).toLong()
        val surcharge = calculatedTotal - subtotal

        assertEquals(640000L, subtotal)
        assertEquals(800000L, calculatedTotal)
        assertEquals(160000L, surcharge)
    }

    @Test
    fun testEmergencyCategoryIsolationAndDurationCalculation() {
        val en = getAppStrings("en")
        val id = getAppStrings("id")

        assertTrue(en.emergencyExclusive.contains("Emergency services cannot be combined"))
        assertTrue(id.emergencyExclusive.contains("Layanan darurat tidak dapat digabungkan"))
        assertEquals("24/7 IMMEDIATE DISPATCH", en.emergencyImmediateTitle)
        assertEquals("LAYANAN DARURAT 24/7 SIAGA", id.emergencyImmediateTitle)

        // Duration calculation: Oil Change (45m) + Full Tune-Up (90m) = 135m (2h 15m)
        val oilChangeMins = 45
        val tuneUpMins = 90
        val totalMins = oilChangeMins + tuneUpMins
        assertEquals(135, totalMins)

        // Start time 09:30 -> 11:45
        val startHour = 9
        val startMin = 30
        val startTotal = startHour * 60 + startMin
        val endTotal = startTotal + totalMins
        val endHour = (endTotal / 60) % 24
        val endMin = endTotal % 60
        val completionStr = String.format(java.util.Locale.US, "%02d:%02d", endHour, endMin)
        assertEquals("11:45", completionStr)

        // Emergency Towing (45m) + Battery Jumper (30m) = 75m (1h 15m)
        val towMins = 45
        val jumpMins = 30
        assertEquals(75, towMins + jumpMins)
    }

    @Test
    fun testOrdersCompletionTimeAndRatingEligibility() {
        val testDate = "2026-09-30"

        // 1. Standard booking: 09:30 – 11:15 (1h 45m)
        val standardSlot = "09:30 – 11:15 (1h 45m)"

        // Case A: Before completion (10:30 AM)
        val calBefore = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 10, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val exceededBefore = com.moontir.app.ui.screens.hasExceededCompletionTime(testDate, standardSlot, calBefore)
        assertFalse(exceededBefore) // Should show "Complete now"

        // Case B: At completion time (11:15 AM)
        val calAt = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 11, 15, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val exceededAt = com.moontir.app.ui.screens.hasExceededCompletionTime(testDate, standardSlot, calAt)
        assertTrue(exceededAt) // Should show "Service completed"

        // Case C: After completion time (12:00 PM)
        val calAfter = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val exceededAfter = com.moontir.app.ui.screens.hasExceededCompletionTime(testDate, standardSlot, calAfter)
        assertTrue(exceededAfter) // Should show "Service completed"

        // 2. Emergency booking: Immediate 24/7 (Est. completion ~15:05)
        val emergencySlot = "Immediate 24/7 (Est. completion ~15:05)"

        // Case A: Before completion (14:45)
        val calEmergBefore = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 14, 45, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertFalse(com.moontir.app.ui.screens.hasExceededCompletionTime(testDate, emergencySlot, calEmergBefore))

        // Case B: After completion (15:10)
        val calEmergAfter = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 15, 10, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertTrue(com.moontir.app.ui.screens.hasExceededCompletionTime(testDate, emergencySlot, calEmergAfter))

        // 3. Past date booking: e.g. 2026-09-25
        val calToday = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.SEPTEMBER, 30, 8, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertTrue(com.moontir.app.ui.screens.hasExceededCompletionTime("2026-09-25", "09:00 - 11:00", calToday))
    }

    @Test
    fun testAmbientLightSensorThemeHysteresis() {
        // Dim light (< 20 lux) switches to dark mode
        assertTrue(com.moontir.app.ui.theme.resolveAmbientDarkTheme(5f, currentlyDark = false))
        assertTrue(com.moontir.app.ui.theme.resolveAmbientDarkTheme(19.9f, currentlyDark = false))

        // Bright light (> 35 lux) switches to light mode
        assertFalse(com.moontir.app.ui.theme.resolveAmbientDarkTheme(36f, currentlyDark = true))
        assertFalse(com.moontir.app.ui.theme.resolveAmbientDarkTheme(400f, currentlyDark = true))

        // Hysteresis band (20..35 lux) preserves existing state to prevent flickering
        assertTrue(com.moontir.app.ui.theme.resolveAmbientDarkTheme(28f, currentlyDark = true))
        assertFalse(com.moontir.app.ui.theme.resolveAmbientDarkTheme(28f, currentlyDark = false))

        // Initial reading with no prior state uses 25 lux midpoint
        assertTrue(com.moontir.app.ui.theme.resolveAmbientDarkTheme(22f, currentlyDark = null))
        assertFalse(com.moontir.app.ui.theme.resolveAmbientDarkTheme(28f, currentlyDark = null))
    }

    @Test
    fun testPaymentSimulationFormattingValidationAndQr() {
        assertEquals("4242 4242 4242 4242", com.moontir.app.ui.screens.formatCardNumber("4242424242424242999"))
        assertEquals("12/28", com.moontir.app.ui.screens.formatCardExpiry("12289"))
        assertEquals("05", com.moontir.app.ui.screens.formatCardExpiry("05"))

        // Valid card input
        assertNull(
            com.moontir.app.ui.screens.validateCardPaymentInput(
                cardNumber = "4242 4242 4242 4242",
                cardHolder = "Demo Cardholder",
                expiry = "12/28",
                cvv = "123",
                isIndonesian = false
            )
        )

        // Invalid cases
        assertNotNull(
            com.moontir.app.ui.screens.validateCardPaymentInput("4242 4242", "Demo", "12/28", "123", false)
        )
        assertNotNull(
            com.moontir.app.ui.screens.validateCardPaymentInput("4242 4242 4242 4242", "", "12/28", "123", true)
        )
        assertNotNull(
            com.moontir.app.ui.screens.validateCardPaymentInput("4242 4242 4242 4242", "Demo", "13/28", "123", false)
        )
        assertNotNull(
            com.moontir.app.ui.screens.validateCardPaymentInput("4242 4242 4242 4242", "Demo", "12/28", "12", false)
        )

        // Deterministic QRIS matrix
        val qr1 = com.moontir.app.ui.screens.generateDeterministicQrMatrix("MOONTIR-QRIS|MTR-QRIS-ABC123|290000")
        val qr2 = com.moontir.app.ui.screens.generateDeterministicQrMatrix("MOONTIR-QRIS|MTR-QRIS-ABC123|290000")
        assertEquals(25, qr1.size)
        assertEquals(25, qr1[0].size)
        // Finder square corners
        assertTrue(qr1[0][0])
        assertTrue(qr1[0][24])
        assertTrue(qr1[24][0])
        // Deterministic match
        for (r in qr1.indices) {
            assertArrayEquals(qr1[r], qr2[r])
        }

        // Bilingual strings check
        val en = getAppStrings("en")
        val id = getAppStrings("id")
        assertEquals("Auto (Light Sensor)", en.themeAuto)
        assertEquals("Auto (Sensor Cahaya)", id.themeAuto)
        assertEquals("Pay after service", en.payAfterService)
        assertEquals("Bayar setelah servis", id.payAfterService)
        assertEquals("Debit / Credit Card", en.cardPayment)
        assertEquals("Kartu Debit / Kredit", id.cardPayment)
        assertEquals("QRIS", en.qrisPayment)
        assertEquals("QRIS", id.qrisPayment)
        assertEquals("Pin Service Location", en.mapPickerTitle)
        assertEquals("Pin Point Lokasi Servis", id.mapPickerTitle)
        assertEquals("Debit / Credit Card", en.savedCardSetting)
        assertEquals("Kartu Debit / Kredit", id.savedCardSetting)
    }

    @Test
    fun testSavedCardSerializationAndAutofillModel() {
        val original = SavedCard(
            cardNumber = "4242 4242 4242 4242",
            cardHolder = "Budi Santoso",
            expiry = "12/28",
            cvv = "321"
        )
        val json = gson.toJson(original)
        val restored = gson.fromJson(json, SavedCard::class.java)
        assertEquals(original.cardNumber, restored.cardNumber)
        assertEquals(original.cardHolder, restored.cardHolder)
        assertEquals(original.expiry, restored.expiry)
        assertEquals(original.cvv, restored.cvv)
        assertNull(
            com.moontir.app.ui.screens.validateCardPaymentInput(
                cardNumber = restored.cardNumber,
                cardHolder = restored.cardHolder,
                expiry = restored.expiry,
                cvv = restored.cvv,
                isIndonesian = true
            )
        )
    }

    @Test
    fun testTimeBasedGreeting() {
        // Indonesian
        assertEquals("Selamat Pagi", com.moontir.app.ui.screens.getTimeBasedGreeting(7, isIndonesian = true))
        assertEquals("Selamat Siang", com.moontir.app.ui.screens.getTimeBasedGreeting(12, isIndonesian = true))
        assertEquals("Selamat Sore", com.moontir.app.ui.screens.getTimeBasedGreeting(16, isIndonesian = true))
        assertEquals("Selamat Malam", com.moontir.app.ui.screens.getTimeBasedGreeting(21, isIndonesian = true))
        assertEquals("Selamat Malam", com.moontir.app.ui.screens.getTimeBasedGreeting(1, isIndonesian = true))

        // English
        assertEquals("Good Morning", com.moontir.app.ui.screens.getTimeBasedGreeting(8, isIndonesian = false))
        assertEquals("Good Afternoon", com.moontir.app.ui.screens.getTimeBasedGreeting(14, isIndonesian = false))
        assertEquals("Good Evening", com.moontir.app.ui.screens.getTimeBasedGreeting(19, isIndonesian = false))
        assertEquals("Good Night", com.moontir.app.ui.screens.getTimeBasedGreeting(23, isIndonesian = false))
    }
}
