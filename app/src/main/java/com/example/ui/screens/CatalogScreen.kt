package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.CatalogProductItem
import com.example.util.ReportExporter

private val QUICK_SELL_METHODS = listOf(
    "TUNAI" to "Tunai",
    "QRIS" to "QRIS",
    "GOPAY" to "GoPay",
    "OVO" to "OVO",
    "DANA" to "DANA"
)

@Composable
fun CatalogScreen(
    products: List<CatalogProductItem>,
    onSaveProduct: (
        name: String,
        category: String,
        sellPriceIdr: Long,
        costPriceIdr: Long,
        stockCount: Long
    ) -> Unit,
    onSellProduct: (CatalogProductItem, String) -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Makanan & Minuman") }
    var sellPriceInput by remember { mutableStateOf("") }
    var costPriceInput by remember { mutableStateOf("") }
    var stockInput by remember { mutableStateOf("20") }
    var quickSellMethod by remember { mutableStateOf("TUNAI") }

    val sellPreview = sellPriceInput.toLongOrNull() ?: 0L
    val costPreview = costPriceInput.toLongOrNull() ?: 0L
    val marginPreview = sellPreview - costPreview
    val marginPct = if (sellPreview > 0L) ((marginPreview * 100) / sellPreview).toInt() else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Tambah Produk & Kalkulator Margin HPP", style = MaterialTheme.typography.titleMedium)
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nama Produk / Jasa") },
                        placeholder = { Text("Contoh: Es Kopi Susu 250ml") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("product_name_input")
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Kategori") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sellPriceInput,
                            onValueChange = { sellPriceInput = it.filter(Char::isDigit) },
                            label = { Text("Harga Jual") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("product_sell_price_input")
                        )
                        OutlinedTextField(
                            value = costPriceInput,
                            onValueChange = { costPriceInput = it.filter(Char::isDigit) },
                            label = { Text("Modal / HPP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = stockInput,
                        onValueChange = { stockInput = it.filter(Char::isDigit) },
                        label = { Text("Stok Awal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (sellPreview > 0L) {
                        val isLoss = marginPreview < 0L
                        Surface(
                            color = if (isLoss) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isLoss) {
                                    "Peringatan Rugi: Harga jual di bawah modal (${ReportExporter.formatIdr(marginPreview)})"
                                } else {
                                    "Estimasi Laba Bersih / Unit: ${ReportExporter.formatIdr(marginPreview)} (Margin $marginPct%)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isLoss) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val sell = sellPriceInput.toLongOrNull() ?: 0L
                            if (nameInput.isNotBlank() && sell > 0L) {
                                onSaveProduct(
                                    nameInput,
                                    categoryInput,
                                    sell,
                                    costPriceInput.toLongOrNull() ?: 0L,
                                    stockInput.toLongOrNull() ?: 0L
                                )
                                nameInput = ""
                                sellPriceInput = ""
                                costPriceInput = ""
                            }
                        },
                        enabled = nameInput.isNotBlank() && (sellPriceInput.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_product_button")
                    ) {
                        Icon(Icons.Filled.AddBox, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Produk ke Katalog")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Katalog Produk & Jasa (${products.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_SELL_METHODS.forEach { (code, label) ->
                        FilterChip(
                            selected = quickSellMethod == code,
                            onClick = { quickSellMethod = code },
                            label = { Text("Bayar: $label") }
                        )
                    }
                }
            }
        }

        if (products.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Belum ada produk tersimpan. Tambahkan barang/jasa dagangan Anda agar bisa dijual 1-tap langsung dari menu Kasir atau Katalog.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(products, key = { it.id }) { p ->
                val unitProfit = p.sellPriceIdr - p.costPriceIdr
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
                            Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${p.category} • Stok: ${p.stockCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Jual ${ReportExporter.formatIdr(p.sellPriceIdr)} • Untung ${ReportExporter.formatIdr(unitProfit)}/pcs",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (unitProfit < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(onClick = { onSellProduct(p, quickSellMethod) }) {
                            Icon(Icons.Filled.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Jual 1x")
                        }
                    }
                }
            }
        }
    }
}
