package com.moontir.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moontir.app.ui.components.MoontirBottomBar
import com.moontir.app.ui.components.MoontirLogoView
import com.moontir.app.ui.components.MoontirTopBar
import com.moontir.app.ui.i18n.LocalStrings
import com.moontir.app.ui.i18n.getAppStrings
import com.moontir.app.ui.screens.*
import com.moontir.app.ui.theme.MoontirAppTheme
import com.moontir.app.ui.theme.MoontirTheme
import com.moontir.app.ui.theme.rememberAmbientLightState
import com.moontir.app.ui.viewmodel.MainViewModel

/**
 * Activity tunggal (Single-Activity Architecture) aplikasi Moontir berbasis Jetpack Compose.
 * Mengatur:
 * 1. Pengamatan seluruh StateFlow dari MainViewModel (auth, data layanan, garasi, order, tema, bahasa).
 * 2. Aktivasi sensor cahaya sekitar (ambient light) ketika mode tema = "auto".
 * 3. Routing antar halaman Auth, Home, Services, Garage, Orders, Profile, serta modal Booking/Invoice/Rating.
 */
class MainActivity : ComponentActivity() {

    // ViewModel utama yang bertahan terhadap perubahan konfigurasi (misal rotasi layar)
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mengaktifkan tampilan edge-to-edge hingga ke area status bar dan navigation bar
        enableEdgeToEdge()

        setContent {
            // Mengamati state sesi & preferensi pengguna secara reaktif
            val user by viewModel.user.collectAsState()
            val token by viewModel.token.collectAsState()
            val language by viewModel.language.collectAsState()
            val themeMode by viewModel.themeMode.collectAsState()
            val baseUrl by viewModel.baseUrl.collectAsState()
            val isMockMode by viewModel.isMockMode.collectAsState()
            val savedCard by viewModel.savedCard.collectAsState()

            // Mengamati state data utama aplikasi
            val services by viewModel.services.collectAsState()
            val vehicles by viewModel.vehicles.collectAsState()
            val orders by viewModel.orders.collectAsState()
            val currentScreen by viewModel.currentScreen.collectAsState()

            // Mengamati state indikator UI (loading awal, proses async, error, & toast)
            val isLoading by viewModel.isLoading.collectAsState()
            val isBusy by viewModel.isBusy.collectAsState()
            val errorMessage by viewModel.errorMessage.collectAsState()
            val toastMessage by viewModel.toastMessage.collectAsState()

            // Mengamati state buka/tutup modal & bottom sheet
            val isBookingOpen by viewModel.isBookingOpen.collectAsState()
            val preselectedService by viewModel.preselectedService.collectAsState()
            val isAddVehicleOpen by viewModel.isAddVehicleOpen.collectAsState()
            val vehicleToEdit by viewModel.vehicleToEdit.collectAsState()
            val vehicleToDelete by viewModel.vehicleToDelete.collectAsState()
            val orderForInvoice by viewModel.orderForInvoice.collectAsState()
            val orderForRating by viewModel.orderForRating.collectAsState()

            // Memilih kamus terjemahan ("en" atau "id") dan mengingatnya hingga bahasa berubah
            val strings = remember(language) { getAppStrings(language) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Menampilkan notifikasi Snackbar setiap kali toastMessage di ViewModel diisi
            LaunchedEffect(toastMessage) {
                toastMessage?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.clearToast()
                }
            }

            // Membaca sensor cahaya ponsel secara real-time hanya saat themeMode == "auto"
            val ambientLight = rememberAmbientLightState(enabled = themeMode == "auto")

            // Menyuntikkan strings bahasa aktif & tema aktif ke seluruh pohon Composable
            CompositionLocalProvider(LocalStrings provides strings) {
                MoontirAppTheme(
                    themeMode = themeMode,
                    ambientIsDark = ambientLight.isDark
                ) {
                    val colors = MoontirTheme.colors
                    // Floating bottom bar hanya muncul jika user sudah login dan loading awal selesai
                    val showFloatingNav = token != null && user != null && !isLoading
                    // Menghitung jumlah pesanan yang belum selesai untuk indikator badge merah di tab Orders
                    val activeOrderCount = orders.count { it.status != "completed" }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            // Gerbang navigasi utama: Loading -> Auth -> Dashboard Aplikasi
                            when {
                                isLoading -> {
                                    // Splash screen loading awal saat memeriksa sesi & memuat daftar layanan
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        MoontirLogoView(height = 44.dp)
                                        Spacer(modifier = Modifier.height(24.dp))
                                        CircularProgressIndicator(color = colors.brand)
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = strings.welcome.uppercase(),
                                            color = colors.muted,
                                            fontSize = 11.sp,
                                            letterSpacing = 2.sp
                                        )
                                    }
                                }

                                token == null || user == null -> {
                                    // Jika belum ada token / data user, tampilkan halaman Login & Register
                                    AuthScreen(
                                        onLogin = { email, pass -> viewModel.login(email, pass) },
                                        onRegister = { name, email, pass -> viewModel.register(name, email, pass) },
                                        onToggleLanguage = { viewModel.toggleLanguage() },
                                        currentLanguage = language,
                                        busy = isBusy,
                                        errorMessage = errorMessage,
                                        isMockMode = isMockMode
                                    )
                                }

                                else -> {
                                    // Jika sudah login, tampilkan header + konten tab aktif
                                    val currentUser = user!!

                                    Column(modifier = Modifier.fillMaxSize()) {
                                        MoontirTopBar()

                                        // Kontainer halaman tab yang berganti sesuai state currentScreen
                                        Box(modifier = Modifier.weight(1f)) {
                                            when (currentScreen) {
                                                "home" -> {
                                                    HomeScreen(
                                                        user = currentUser,
                                                        services = services,
                                                        orders = orders,
                                                        isIndonesian = language == "id",
                                                        onBookClick = { s ->
                                                            viewModel.preselectedService.value = s
                                                            viewModel.isBookingOpen.value = true
                                                        },
                                                        onNavigateServices = { filter ->
                                                            viewModel.selectedServicesFilter.value = filter
                                                            viewModel.setScreen("services")
                                                        },
                                                        onNavigateOrders = { viewModel.setScreen("orders") },
                                                        onOpenOrderInvoice = { viewModel.orderForInvoice.value = it }
                                                    )
                                                }

                                                "services" -> {
                                                    val servicesFilter by viewModel.selectedServicesFilter.collectAsState()
                                                    ServicesScreen(
                                                        services = services,
                                                        isIndonesian = language == "id",
                                                        initialFilter = servicesFilter,
                                                        onBookClick = { s ->
                                                            viewModel.preselectedService.value = s
                                                            viewModel.isBookingOpen.value = true
                                                        }
                                                    )
                                                }

                                                "garage" -> {
                                                    GarageScreen(
                                                        vehicles = vehicles,
                                                        onAddVehicle = {
                                                            viewModel.vehicleToEdit.value = null
                                                            viewModel.isAddVehicleOpen.value = true
                                                        },
                                                        onEditVehicle = {
                                                            viewModel.vehicleToEdit.value = it
                                                            viewModel.isAddVehicleOpen.value = true
                                                        },
                                                        onDeleteVehicle = {
                                                            viewModel.vehicleToDelete.value = it
                                                        }
                                                    )
                                                }

                                                "orders" -> {
                                                    OrdersScreen(
                                                        orders = orders,
                                                        onOpenInvoice = { viewModel.orderForInvoice.value = it },
                                                        onCompleteOrder = { viewModel.completeOrder(it) },
                                                        onRateOrder = { if (it.status == "completed") viewModel.orderForRating.value = it }
                                                    )
                                                }

                                                "profile" -> {
                                                    ProfileScreen(
                                                        user = currentUser,
                                                        themeMode = themeMode,
                                                        ambientLight = ambientLight,
                                                        currentLanguage = language,
                                                        baseUrl = baseUrl,
                                                        isMockMode = isMockMode,
                                                        savedCard = savedCard,
                                                        busy = isBusy,
                                                        onUpdateName = { viewModel.updateProfile(it) },
                                                        onSelectTheme = { viewModel.setThemeMode(it, hasLightSensor = ambientLight.hasSensor) },
                                                        onToggleLanguage = { viewModel.toggleLanguage() },
                                                        onUpdateBaseUrl = { viewModel.updateBaseUrl(it) },
                                                        onToggleMockMode = { viewModel.toggleMockMode(it) },
                                                        onSaveCard = { num, holder, exp, cvv ->
                                                            viewModel.savePaymentCard(num, holder, exp, cvv)
                                                        },
                                                        onClearCard = { viewModel.clearPaymentCard() },
                                                        onLogout = { viewModel.logout() }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating Pill Bottom Navigation Dock mengambang di bagian bawah layar
                        if (showFloatingNav) {
                            MoontirBottomBar(
                                currentScreen = currentScreen,
                                onNavigate = { viewModel.setScreen(it) },
                                activeOrderCount = activeOrderCount,
                                userInitial = user?.name?.firstOrNull()?.toString(),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        // Snackbar diposisikan di atas floating navbar agar tidak tertutup
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (showFloatingNav) 86.dp else 16.dp)
                        )

                        // Layer Modal & Bottom Sheet Global (Booking, Kendaraan, Invoice, Rating, Hapus)
                        BookingDialog(
                            isOpen = isBookingOpen,
                            initialService = preselectedService,
                            services = services,
                            vehicles = vehicles,
                            savedCard = savedCard,
                            isIndonesian = language == "id",
                            busy = isBusy,
                            errorMessage = errorMessage,
                            onDismiss = {
                                viewModel.isBookingOpen.value = false
                                viewModel.preselectedService.value = null
                                viewModel.clearError()
                            },
                            onAddVehicle = {
                                viewModel.vehicleToEdit.value = null
                                viewModel.isAddVehicleOpen.value = true
                            },
                            onGetQuote = { sId, vType -> viewModel.getQuote(sId, vType) },
                            onGetMultiQuote = { sIds, vType -> viewModel.getQuoteForServices(sIds, vType) },
                            onSearchAddress = { q -> viewModel.searchAddress(q) },
                            onReverseGeocode = { lat, lon -> viewModel.reverseGeocode(lat, lon) },
                            onConfirmOrder = { serviceId, vehicleId, address, date, time, note, paymentMethod, paymentStatus, paymentRef ->
                                viewModel.createOrder(
                                    serviceId = serviceId,
                                    vehicleId = vehicleId,
                                    address = address,
                                    date = date,
                                    time = time,
                                    notes = note,
                                    paymentMethod = paymentMethod,
                                    paymentStatus = paymentStatus,
                                    paymentReference = paymentRef
                                ) {
                                    viewModel.isBookingOpen.value = false
                                    viewModel.preselectedService.value = null
                                }
                            }
                        )

                        VehicleBottomSheet(
                            isOpen = isAddVehicleOpen,
                            vehicleToEdit = vehicleToEdit,
                            busy = isBusy,
                            errorMessage = errorMessage,
                            onDismiss = {
                                viewModel.isAddVehicleOpen.value = false
                                viewModel.vehicleToEdit.value = null
                                viewModel.clearError()
                            },
                            onSave = { nickname, make, model, year, plate, type, editId ->
                                viewModel.saveVehicle(nickname, make, model, year, plate, type, editId)
                            }
                        )

                        InvoiceBottomSheet(
                            order = orderForInvoice,
                            isIndonesian = language == "id",
                            onDismiss = { viewModel.orderForInvoice.value = null },
                            onCompleteOrder = { viewModel.completeOrder(it) },
                            onRateOrder = { if (it.status == "completed") viewModel.orderForRating.value = it }
                        )

                        RatingBottomSheet(
                            order = orderForRating,
                            busy = isBusy,
                            onDismiss = { viewModel.orderForRating.value = null },
                            onSubmitRating = { order, stars, note ->
                                viewModel.submitRating(order, stars, note)
                            }
                        )

                        ConfirmDeleteDialog(
                            vehicle = vehicleToDelete,
                            busy = isBusy,
                            onDismiss = { viewModel.vehicleToDelete.value = null },
                            onConfirm = { viewModel.deleteVehicle(it) }
                        )
                    }
                }
            }
        }
    }
}
