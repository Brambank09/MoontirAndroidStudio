package com.moontir.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moontir.app.data.model.Service
import com.moontir.app.ui.components.MoontirCategorySortButton
import com.moontir.app.ui.components.MoontirServiceCard
import com.moontir.app.ui.i18n.AppI18n
import com.moontir.app.ui.theme.MoontirTheme

// Layar katalog layanan: pencarian teks, tombol sort kategori dropdown, daftar grup layanan, & popup detail
@Composable
fun ServicesScreen(
    services: List<Service>,
    isIndonesian: Boolean,
    initialFilter: String = "all",
    onBookClick: (Service) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MoontirTheme.colors
    val strings = AppI18n.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var serviceForDetail by remember { mutableStateOf<Service?>(null) }

    val filterGroups = listOf(
        "all" to if (isIndonesian) "Semua Layanan" else "All Services",
        "emergency" to strings.groupEmergency,
        "car_service" to strings.groupCarService,
        "detail" to strings.groupDetail,
        "special" to strings.groupSpecial
    )

    val q = searchQuery.trim().lowercase()
    val filteredServices = services.filter { service ->
        if (selectedFilter != "all") {
            val matches = service.group == selectedFilter || (selectedFilter == "car_service" && service.group == "light")
            if (!matches) return@filter false
        }
        if (q.isEmpty()) return@filter true
        val haystack = "${service.name} ${service.nameId} ${service.description} ${service.descriptionId} ${service.category} ${service.categoryId}".lowercase()
        haystack.contains(q)
    }

    val grouped = filteredServices.groupBy { it.group }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp + navBarBottom),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = strings.services.replaceFirstChar { it.uppercase() },
                    color = colors.onSurface,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isIndonesian) "Pilih perawatan yang sesuai kendaraanmu." else "Find the right care package for your car.",
                    color = colors.muted,
                    fontSize = 14.sp
                )
            }
        }

        // Search Bar + Sort Dropdown Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchServices, color = colors.muted, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.muted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = colors.muted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceTertiary,
                        unfocusedContainerColor = colors.surfaceTertiary,
                        focusedBorderColor = colors.brand,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface
                    ),
                    modifier = Modifier.weight(1f).height(52.dp)
                )

                MoontirCategorySortButton(
                    selectedCategory = selectedFilter,
                    options = filterGroups,
                    contentDescription = if (isIndonesian) "Sortir kategori layanan" else "Sort service categories",
                    onSelectCategory = { selectedFilter = it }
                )
            }
        }

        // Grouped Services
        if (filteredServices.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceTertiary,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (isIndonesian) "Tidak ada layanan cocok" else "No matching services",
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isIndonesian) "Coba kata kunci atau kategori lain." else "Try another keyword or category.",
                            color = colors.muted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val categories = listOf("emergency", "car_service", "detail", "special")
            categories.forEach { catKey ->
                val list = if (catKey == "car_service") {
                    (grouped["car_service"] ?: emptyList()) + (grouped["light"] ?: emptyList())
                } else {
                    grouped[catKey] ?: emptyList()
                }
                if (list.isNotEmpty()) {
                    item {
                        val groupTitle = when (catKey) {
                            "emergency" -> strings.groupEmergency
                            "car_service" -> strings.groupCarService
                            "detail" -> strings.groupDetail
                            else -> strings.groupSpecial
                        }
                        Text(
                            text = groupTitle.uppercase(),
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    }

                    items(list) { service ->
                        MoontirServiceCard(
                            service = service,
                            isIndonesian = isIndonesian,
                            onBookClick = { onBookClick(service) },
                            onCardClick = { serviceForDetail = service }
                        )
                    }
                }
            }
        }
    }

    if (serviceForDetail != null) {
        ServiceDetailDialog(
            service = serviceForDetail,
            isIndonesian = isIndonesian,
            onDismiss = { serviceForDetail = null },
            onBookClick = { selected ->
                serviceForDetail = null
                onBookClick(selected)
            }
        )
    }
}
