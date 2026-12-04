package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.CatalogProductItem
import com.example.data.remote.LedgerEntryItem
import com.example.ui.LedgerSummary
import com.example.util.ReportExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CASHIER_METHODS = listOf(
    "TUNAI" to "Tunai",
    "QRIS" to "QRIS",
    "GOPAY" to "GoPay",
    "OVO" to "OVO",
    "DANA" to "DANA",
    "BCA_VA" to "BCA VA",
    "MANDIRI_VA" to "Mandiri VA"
)

@Composable
fun CashierScreen(
    summary: LedgerSummary,
    entries: List<LedgerEntryItem>,
    products: List<CatalogProductItem>,
    activePlan: String,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onManualSync: () -> Unit,
    onAddLedgerEntry: (
        title: String,
        category: String,
        entryType: String,
        paymentMethod: String,
        amountIdr: Long,
        costIdr: Long,
        note: String
    ) -> Unit,
    onQuickSellProduct: (CatalogProductItem, String) -> Unit,
    onSettleDebt: (LedgerEntryItem, String) -> Unit,
    onAdClick: (String) -> Unit,
    onNavigateToUpgrade: () -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    var selectedType by remember { mutableStateOf("INCOME") }
    var titleInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Penjualan Harian") }
    var amountInput by remember { mutableStateOf("") }
    var costInput by remember { mutableStateOf("") }
    var methodInput by remember { mutableStateOf("QRIS") }
    var noteInput by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }

    val filteredEntries = remember(entries, filterMode) {
        when (filterMode) {
            "INCOME" -> entries.filter { it.entryType == "INCOME" }
            "EXPENSE" -> entries.filter { it.entryType == "EXPENSE" }
            "DEBT" -> entries.filter { it.entryType == "DEBT" }
            else -> entries
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Daily Profit & Kasbon Summary
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_revenue_1796382048462),
                    contentDescription = "Latar buku kas z-kas",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(listOf(Color(0xC2052019), Color(0xEE062D23))))
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Laba Bersih Usaha",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFA7F3D0)
                        )
                        Surface(
                            color = if (isOnline) Color(0xFF047857) else Color(0xFFB45309),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isOnline) "Online • E2E" else "Offline ($pendingSyncCount antre)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Text(
                        text = ReportExporter.formatIdr(summary.netProfitIdr),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pemasukan", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD1FAE5))
                            Text(
                                ReportExporter.formatIdr(summary.totalIncomeIdr),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modal / Keluar", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFDE68A))
                            Text(
                                ReportExporter.formatIdr(summary.totalExpenseIdr),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kasbon Aktif (${summary.openDebtCount})", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCA5A5))
                            Text(
                                ReportExporter.formatIdr(summary.openDebtIdr),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (pendingSyncCount > 0 || !isOnline) {
                        FilledTonalButton(onClick = onManualSync) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sinkronkan Data ($pendingSyncCount)")
                        }
                    }
                }
            }
        }

        // Targeted Native Ad Banner ONLY for Free-Tier Users (drives Ad Revenue OR Pro Upgrade)
        if (activePlan == "GRATIS_IKLAN") {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocalOffer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "IKLAN MITRA UMKM • Grosir Kemasan & Sembako Murah",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Stok ulang warung lebih hemat s/d 12% kirim instan. Ingin aplikasi bebas iklan? Upgrade ke Paket Pro hanya Rp 25.000/bulan.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAdClick("MitraGrosirUMKM") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Lihat Promo")
                            }
                            Button(
                                onClick = onNavigateToUpgrade,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("upgrade_ad_free_button")
                            ) {
                                Text("Bebas Iklan (Pro)")
                            }
                        }
                    }
                }
            }
        }

        // Quick 1-Tap POS from Catalog Products
        if (products.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Kasir Cepat Produk (1-Tap Offline)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        products.filter { it.active }.forEach { product ->
                            FilledTonalButton(
                                onClick = { onQuickSellProduct(product, methodInput) }
                            ) {
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(product.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${ReportExporter.formatIdr(product.sellPriceIdr)} • Stok ${product.stockCount}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Ledger Entry Form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Catat Kas Harian (Bisa Offline)",
                        style = MaterialTheme.typography.titleMedium
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            "INCOME" to "Pemasukan",
                            "EXPENSE" to "Keluar",
                            "DEBT" to "Kasbon"
                        ).forEachIndexed { idx, (code, label) ->
                            SegmentedButton(
                                selected = selectedType == code,
                                onClick = {
                                    selectedType = code
                                    categoryInput = when (code) {
                                        "INCOME" -> "Penjualan Harian"
                                        "EXPENSE" -> "Belanja Stok / Modal"
                                        else -> "Kasbon Pelanggan"
                                    }
                                },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                            ) {
                                Text(label)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = {
                            Text(
                                when (selectedType) {
                                    "DEBT" -> "Nama Pelanggan Kasbon"
                                    "EXPENSE" -> "Keterangan Pengeluaran"
                                    else -> "Nama Barang / Jasa Terjual"
                                }
                            )
                        },
                        placeholder = {
                            Text(
                                when (selectedType) {
                                    "DEBT" -> "Contoh: Pak Budi (Kopi + Rokok)"
                                    "EXPENSE" -> "Contoh: Beli Gas & Galon"
                                    else -> "Contoh: 3x Kopi Susu Gula Aren"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_title_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter(Char::isDigit) },
                            label = { Text("Nominal (IDR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ledger_amount_input")
                        )
                        if (selectedType == "INCOME") {
                            OutlinedTextField(
                                value = costInput,
                                onValueChange = { costInput = it.filter(Char::isDigit) },
                                label = { Text("Modal/HPP (Opsional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CASHIER_METHODS.forEach { (code, label) ->
                            FilterChip(
                                selected = methodInput == code,
                                onClick = { methodInput = code },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Catatan Pribadi (Terenkripsi E2E)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val amt = amountInput.toLongOrNull() ?: 0L
                            if (amt > 0L) {
                                onAddLedgerEntry(
                                    titleInput.ifBlank { categoryInput },
                                    categoryInput,
                                    selectedType,
                                    methodInput,
                                    amt,
                                    costInput.toLongOrNull() ?: 0L,
                                    noteInput
                                )
                                titleInput = ""
                                amountInput = ""
                                costInput = ""
                                noteInput = ""
                            }
                        },
                        enabled = (amountInput.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_ledger_entry_button")
                    ) {
                        Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan ke Buku Kas")
                    }
                }
            }
        }

        // Filter History Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "Semua (${entries.size})",
                    "INCOME" to "Pemasukan",
                    "EXPENSE" to "Pengeluaran",
                    "DEBT" to "Kasbon (${summary.openDebtCount} belum lunas)"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = filterMode == code,
                        onClick = { filterMode = code },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Buku kas masih kosong. Catat penjualan, pengeluaran, atau kasbon pertama Anda di atas — data tersimpan lokal & otomatis sinkron ke cloud.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredEntries, key = { it.id }) { item ->
                LedgerRowCard(
                    item = item,
                    onSettleDebt = { onSettleDebt(item, methodInput) }
                )
            }
        }
    }
}

@Composable
private fun LedgerRowCard(
    item: LedgerEntryItem,
    onSettleDebt: () -> Unit
) {
    val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    val dateText = SimpleDateFormat("dd MMM HH:mm", idLocale).format(Date(item.createdAtMs))

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (item.isE2eEncrypted) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Terenkripsi E2E",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = "${item.category} • ${item.paymentMethod} • $dateText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val amountColor = when {
                        item.entryType == "EXPENSE" -> MaterialTheme.colorScheme.error
                        item.entryType == "DEBT" && !item.settled -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val prefix = if (item.entryType == "EXPENSE") "-" else "+"
                    Text(
                        text = "$prefix${ReportExporter.formatIdr(item.amountIdr)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    Text(
                        text = if (item.synced) "Tersinkron" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.decryptedNote.isNotBlank()) {
                Text(
                    text = item.decryptedNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (item.entryType == "DEBT" && !item.settled) {
                FilledTonalButton(
                    onClick = onSettleDebt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tandai Kasbon Lunas")
                }
            }
        }
    }
}
