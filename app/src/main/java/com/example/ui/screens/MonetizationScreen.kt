package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.AdCampaignItem
import com.example.util.ReportExporter
import java.util.Locale

private data class SubscriptionTierOption(
    val code: String,
    val title: String,
    val priceIdr: Long,
    val description: String
)

private val TIER_OPTIONS = listOf(
    SubscriptionTierOption("PRO", "z-kas Pro", 25_000L, "Bebas iklan + Ekspor PDF/CSV KUR + Kalkulator Margin"),
    SubscriptionTierOption("BISNIS", "z-kas Bisnis", 59_000L, "Multi-perangkat + Prioritas AI + E2E Vault"),
    SubscriptionTierOption("IKLAN_TERTARGET", "Sponsor Iklan Mitra", 250_000L, "Penempatan iklan tertarget UMKM 50rb impresi")
)

private val LOCAL_PAYMENT_METHODS = listOf(
    "QRIS" to "QRIS Nasional",
    "GOPAY" to "GoPay",
    "OVO" to "OVO",
    "DANA" to "DANA",
    "BCA_VA" to "BCA VA",
    "MANDIRI_VA" to "Mandiri VA",
    "KARTU" to "Kartu / Gateway"
)

@Composable
fun MonetizationScreen(
    activePlan: String,
    campaigns: List<AdCampaignItem>,
    onProcessPayment: (
        customerName: String,
        type: String,
        planTier: String,
        paymentMethod: String,
        amountIdr: Long,
        note: String
    ) -> Unit,
    onSwitchToFreeTier: () -> Unit,
    onSaveCampaign: (
        existingId: String?,
        name: String,
        segment: String,
        impressions: Long,
        clicks: Long,
        conversions: Long,
        revenueIdr: Long,
        active: Boolean
    ) -> Unit,
    onNavigateToMarket: () -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    var customerName by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf(TIER_OPTIONS.first()) }
    var selectedMethod by remember { mutableStateOf("QRIS") }
    var customAmountText by remember { mutableStateOf("25000") }
    var noteText by remember { mutableStateOf("") }

    // Targeted Ad Campaign form state
    var showCampaignForm by remember { mutableStateOf(false) }
    var campName by remember { mutableStateOf("") }
    var campSegment by remember { mutableStateOf("Warung Sembako & Kuliner UMKM") }
    var campImpressions by remember { mutableStateOf("18000") }
    var campClicks by remember { mutableStateOf("640") }
    var campConversions by remember { mutableStateOf("28") }
    var campRevenue by remember { mutableStateOf("450000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Plan & Market Strategy Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Status Paket Saat Ini: $activePlan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (activePlan == "GRATIS_IKLAN") {
                            "Anda memakai paket Gratis (didukung iklan mitra UMKM). Upgrade ke Pro Rp 25.000/bln untuk menghapus iklan."
                        } else {
                            "Paket berbayar aktif (Bebas Iklan). 80 pengguna Pro saja sudah memberi owner Rp 2.000.000/bulan!"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onNavigateToMarket,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Analisis Pasar 2 Jt")
                        }
                        if (activePlan != "GRATIS_IKLAN") {
                            OutlinedButton(
                                onClick = onSwitchToFreeTier,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Simulasi Mode Gratis")
                            }
                        }
                    }
                }
            }
        }

        // 1. Local Payment Gateway & Subscription Checkout
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Payments,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Paket Langganan & Pembayaran Lokal",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = "Bayar langganan z-kas atau catat sponsor iklan via QRIS, e-wallet, maupun Virtual Account Indonesia. Transaksi memicu notifikasi & terenkripsi E2E.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TIER_OPTIONS.forEach { option ->
                            val selected = selectedTier.code == option.code
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedTier = option
                                    customAmountText = option.priceIdr.toString()
                                },
                                label = {
                                    Text("${option.title} (${ReportExporter.formatIdr(option.priceIdr)})")
                                }
                            )
                        }
                    }

                    Text(
                        text = selectedTier.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Nama Pelanggan / Bisnis") },
                        placeholder = { Text("Contoh: Toko Maju Jaya") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_customer_input")
                    )

                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { customAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Nominal Transaksi (IDR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input")
                    )

                    Text(
                        text = "Metode Pembayaran Lokal & Pihak Ketiga:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LOCAL_PAYMENT_METHODS.forEach { (code, label) ->
                            FilterChip(
                                selected = selectedMethod == code,
                                onClick = { selectedMethod = code },
                                leadingIcon = if (code == "QRIS") {
                                    { Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Catatan Faktur (Terenkripsi AES-256-GCM)") },
                        placeholder = { Text("Opsional — hanya bisa dibaca di perangkat tepercaya") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val amount = customAmountText.toLongOrNull() ?: 0L
                    Button(
                        onClick = {
                            val txType = if (selectedTier.code == "IKLAN_TERTARGET") "AD_REVENUE" else "SUBSCRIPTION"
                            onProcessPayment(
                                customerName.ifBlank { "Pelanggan ${selectedMethod}" },
                                txType,
                                selectedTier.code,
                                selectedMethod,
                                amount,
                                noteText
                            )
                            customerName = ""
                            noteText = ""
                        },
                        enabled = amount > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("process_payment_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Proses Bayar ${ReportExporter.formatIdr(amount)} ($selectedMethod)")
                    }
                }
            }
        }

        // 2. Targeted Advertising Manager
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.AdsClick,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Iklan Tertarget (${campaigns.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                OutlinedButton(
                    onClick = { showCampaignForm = !showCampaignForm },
                    modifier = Modifier.testTag("toggle_campaign_form_button")
                ) {
                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showCampaignForm) "Tutup" else "Buat Kampanye")
                }
            }
        }

        if (showCampaignForm) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Kampanye Iklan Tertarget Baru", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = campName,
                            onValueChange = { campName = it },
                            label = { Text("Nama Kampanye") },
                            placeholder = { Text("Contoh: Promo Upgrade Pro Akhir Pekan") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = campSegment,
                            onValueChange = { campSegment = it },
                            label = { Text("Segmen Target Audiens") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = campImpressions,
                                onValueChange = { campImpressions = it.filter(Char::isDigit) },
                                label = { Text("Impresi") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = campClicks,
                                onValueChange = { campClicks = it.filter(Char::isDigit) },
                                label = { Text("Klik") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = campConversions,
                                onValueChange = { campConversions = it.filter(Char::isDigit) },
                                label = { Text("Konversi") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = campRevenue,
                                onValueChange = { campRevenue = it.filter(Char::isDigit) },
                                label = { Text("Pendapatan (IDR)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Button(
                            onClick = {
                                onSaveCampaign(
                                    null,
                                    campName.ifBlank { "Kampanye Iklan Tertarget" },
                                    campSegment.ifBlank { "Pengguna Gratis" },
                                    campImpressions.toLongOrNull() ?: 0L,
                                    campClicks.toLongOrNull() ?: 0L,
                                    campConversions.toLongOrNull() ?: 0L,
                                    campRevenue.toLongOrNull() ?: 0L,
                                    true
                                )
                                campName = ""
                                showCampaignForm = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_campaign_button")
                        ) {
                            Text("Simpan & Aktifkan Kampanye")
                        }
                    }
                }
            }
        }

        if (campaigns.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Belum ada kampanye iklan tertarget. Tekan \"Buat Kampanye\" untuk melacak impresi, CTR, dan pendapatan iklan per segmen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(campaigns, key = { it.id }) { campaign ->
                val ctr = if (campaign.impressions > 0) {
                    String.format(Locale.US, "%.2f%%", (campaign.clicks * 100.0) / campaign.impressions)
                } else "0.00%"
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(campaign.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Segmen: ${campaign.segment}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Impresi: ${campaign.impressions} • Klik: ${campaign.clicks} (CTR $ctr) • Konversi: ${campaign.conversions}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Pendapatan: ${ReportExporter.formatIdr(campaign.revenueIdr)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Switch(
                            checked = campaign.active,
                            onCheckedChange = { newActive ->
                                onSaveCampaign(
                                    campaign.id,
                                    campaign.name,
                                    campaign.segment,
                                    campaign.impressions,
                                    campaign.clicks,
                                    campaign.conversions,
                                    campaign.revenueIdr,
                                    newActive
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
