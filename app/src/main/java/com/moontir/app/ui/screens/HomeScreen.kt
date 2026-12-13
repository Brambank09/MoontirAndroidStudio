package com.moontir.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.random.Random
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moontir.app.R
import com.moontir.app.data.model.Order
import com.moontir.app.data.model.Service
import com.moontir.app.data.model.User
import com.moontir.app.ui.components.MoontirCategoryCircle
import com.moontir.app.ui.components.MoontirOrderCard
import com.moontir.app.ui.components.MoontirServiceCard
import com.moontir.app.ui.i18n.AppI18n
import com.moontir.app.ui.theme.MoontirTheme
import com.moontir.app.ui.theme.SubtleEmergencyRed
import java.util.Calendar

// Mengembalikan teks sambutan sesuai jam perangkat (pagi, siang, sore, malam) dalam bahasa ID/EN
fun getTimeBasedGreeting(hourOfDay: Int, isIndonesian: Boolean): String {
    return if (isIndonesian) {
        when (hourOfDay) {
            in 4..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }
    } else {
        when (hourOfDay) {
            in 4..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Good Night"
        }
    }
}

// Layar Beranda utama: sambutan waktu, hero banner, pesanan aktif, kategori cepat, banner darurat, & rekomendasi
@Composable
fun HomeScreen(
    user: User,
    services: List<Service>,
    orders: List<Order>,
    isIndonesian: Boolean,
    onBookClick: (Service?) -> Unit,
    onNavigateServices: (String) -> Unit,
    onNavigateOrders: () -> Unit,
    onOpenOrderInvoice: (Order) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MoontirTheme.colors
    val strings = AppI18n.current

    val firstName = user.name.split(" ").firstOrNull() ?: user.name
    val activeOrder = orders.firstOrNull { it.status != "completed" }
    val recommendedServices = remember(services) {
        services.filter { it.group != "emergency" }.shuffled(Random(42)).take(4)
    }
    val recentOrders = orders.take(2)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp + navBarBottom),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header (time-aware greeting)
        item {
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val greeting = getTimeBasedGreeting(currentHour, isIndonesian)
            Column {
                Text(
                    text = "$greeting, $firstName.",
                    color = colors.onSurface,
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.subtitle,
                    color = colors.onSurfaceSecondary,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                )
            }
        }

        // Hero Banner
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceSecondary,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.heroKicker,
                            color = colors.moonGlow,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.heroTitle,
                            color = colors.onSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.heroSub,
                            color = colors.onSurfaceSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { onBookClick(null) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brand,
                                contentColor = colors.onBrand
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = strings.shopNow,
                                color = colors.onBrand,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.hero_mechanic),
                        contentDescription = "Car care",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }

        // Active Service Card (if active)
        if (activeOrder != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceTertiary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateOrders() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.success)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.active,
                                color = colors.onSurfaceSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = activeOrder.serviceName,
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${activeOrder.scheduleDate} · ${activeOrder.scheduleTime}",
                                color = colors.muted,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Section: Explore Our Services
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.exploreCollection,
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = strings.viewAll,
                    color = colors.moonGlow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateServices("all") }
                )
            }
        }

        // Category Circles Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                MoontirCategoryCircle(
                    icon = Icons.Outlined.Build,
                    label = strings.groupCarService,
                    onClick = { onNavigateServices("car_service") }
                )
                MoontirCategoryCircle(
                    icon = Icons.Outlined.AutoAwesome,
                    label = strings.groupDetail,
                    onClick = { onNavigateServices("detail") }
                )
                MoontirCategoryCircle(
                    icon = Icons.Outlined.DarkMode,
                    label = strings.groupSpecial,
                    onClick = { onNavigateServices("special") }
                )
            }
        }

        // Emergency Service Banner (Unified with Moontir palette; subtle muted red icon accent only)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceSecondary,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateServices("emergency") }
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SubtleEmergencyRed.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = SubtleEmergencyRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.emergencyBannerTag,
                                color = colors.moonGlow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = strings.emergencyBannerTitle,
                                color = colors.onSurface,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = colors.onSurfaceSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.emergencyBannerSub,
                        color = colors.onSurfaceSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.emergencyBannerPrice,
                        color = colors.moonGlow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onNavigateServices("emergency") },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brand,
                            contentColor = colors.onBrand
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.emergencyBannerAction,
                            color = colors.onBrand,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.1.sp
                        )
                    }
                }
            }
        }

        // Recommended Services Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.recommendedServices.uppercase(),
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = strings.viewAll,
                    color = colors.moonGlow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateServices("all") }
                )
            }
        }

        items(recommendedServices) { service ->
            MoontirServiceCard(
                service = service,
                isIndonesian = isIndonesian,
                onBookClick = { onBookClick(service) }
            )
        }

        // Recent Orders Section (if any)
        if (recentOrders.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentOrders.uppercase(),
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = strings.viewAll,
                        color = colors.moonGlow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onNavigateOrders() }
                    )
                }
            }

            items(recentOrders) { order ->
                MoontirOrderCard(
                    order = order,
                    strings = strings,
                    onClick = { onOpenOrderInvoice(order) }
                )
            }
        }
    }
}
