package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalAnalyticsEventEntity
import com.example.data.remote.BusinessTransaction
import com.example.data.remote.LedgerEntryItem
import com.example.ui.DashboardMetrics
import com.example.ui.LedgerSummary
import com.example.util.ReportExporter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    ledgerSummary: LedgerSummary,
    ledgerEntries: List<LedgerEntryItem>,
    metrics: DashboardMetrics,
    transactions: List<BusinessTransaction>,
    analyticsEvents: List<LocalAnalyticsEventEntity>,
    isOnline: Boolean,
    pendingSyncCount: Int,
    onManualSync: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onNavigateToMonetize: () -> Unit,
    onNavigateToMarket: () -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Consumer Bookkeeping Report & PDF/CSV Export Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Laporan Keuangan Usaha (z-kas)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "${ledgerEntries.size} catatan",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMiniCard(
                            title = "Laba Bersih",
                            value = ReportExporter.formatIdr(ledgerSummary.netProfitIdr),
                            subtitle = "Pemasukan ${ReportExporter.formatIdr(ledgerSummary.totalIncomeIdr)}",
                            modifier = Modifier.weight(1f)
                        )
                        KpiMiniCard(
                            title = "Modal & Kasbon",
                            value = ReportExporter.formatIdr(ledgerSummary.totalExpenseIdr),
                            subtitle = "Piutang ${ReportExporter.formatIdr(ledgerSummary.openDebtIdr)}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Ekspor Pembukuan & Laporan Admin",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "Unduh atau bagikan buku kas harian, daftar kasbon, serta laporan pendapatan aplikasi dalam format CSV atau PDF (siap untuk pengajuan KUR/pajak).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor CSV")
                        }
                        Button(
                            onClick = onExportPdf,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor PDF")
                        }
                    }
                }
            }
        }

        // 2. Owner Real-Time Monetization Admin Card (Target Rp 2.000.000/month)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_revenue_1796382048462),
                    contentDescription = "Latar dasbor pendapatan owner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xBF052019), Color(0xEC062D23))
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Admin Owner • Target 2 Jt/Bln",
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
                                    text = if (isOnline) "Online • E2E" else "Offline • Antrean $pendingSyncCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Text(
                        text = ReportExporter.formatIdr(metrics.totalRevenueIdr),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    val pct = (metrics.progressRatio * 100).toInt()
                    Text(
                        text = "Pendapatan Aplikasi: ${ReportExporter.formatIdr(metrics.monthlyTargetIdr)} target ($pct% tercapai)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD1FAE5)
                    )

                    LinearProgressIndicator(
                        progress = { metrics.progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50.dp)),
                        color = Color(0xFFFBBF24),
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onNavigateToMonetize,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFBBF24),
                                contentColor = Color(0xFF1F1400)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_revenue_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paket & Iklan")
                        }
                        FilledTonalButton(
                            onClick = onNavigateToMarket,
                            modifier = Modifier.testTag("open_market_analysis_button")
                        ) {
                            Icon(Icons.Filled.Insights, contentDescription = "Analisis Pasar", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Riset Pasar")
                        }
                    }

                    FilledTonalButton(
                        onClick = onManualSync,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_sync_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Sinkronkan data", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (pendingSyncCount > 0) "Sinkronkan Antrean Offline ($pendingSyncCount)" else "Semua Data Tersinkron Cloud")
                    }
                }
            }
        }

        // 3. Owner Monetization KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMiniCard(
                    title = "Langganan Pro/Bisnis",
                    value = ReportExporter.formatIdr(metrics.subscriptionRevenueIdr),
                    subtitle = "${metrics.activeSubscribersEstimate} pelanggan aktif",
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    title = "Iklan Tertarget",
                    value = ReportExporter.formatIdr(metrics.adRevenueIdr),
                    subtitle = "Konversi ${String.format(Locale.US, "%.1f%%", metrics.conversionRatePercent)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Revenue Mix & Usage Efficiency Canvas Chart
        item {
            RevenueMixChartCard(
                metrics = metrics,
                analyticsEvents = analyticsEvents
            )
        }

        // 5. Monetization Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaksi Langganan & Iklan (${transactions.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Terenkripsi E2E",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (transactions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Belum ada transaksi langganan/iklan",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Buka tab Paket untuk simulasi pembayaran paket Pro Rp 25.000/bln via QRIS/GoPay/OVO/DANA/VA atau kelola kampanye iklan tertarget.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(transactions.take(15), key = { it.id }) { tx ->
                TransactionRowCard(tx)
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RevenueMixChartCard(
    metrics: DashboardMetrics,
    analyticsEvents: List<LocalAnalyticsEventEntity>
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val total = (metrics.subscriptionRevenueIdr + metrics.adRevenueIdr + metrics.directSaleRevenueIdr)
        .coerceAtLeast(1L)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Analitik Konversi & Efisiensi Penggunaan",
                style = MaterialTheme.typography.titleMedium
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                val h = size.height
                drawRoundRect(
                    color = trackColor,
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                val subW = (metrics.subscriptionRevenueIdr.toFloat() / total.toFloat()) * size.width
                val adW = (metrics.adRevenueIdr.toFloat() / total.toFloat()) * size.width
                val dirW = (metrics.directSaleRevenueIdr.toFloat() / total.toFloat()) * size.width

                var x = 0f
                if (subW > 0f) {
                    drawRect(color = primaryColor, topLeft = Offset(x, 0f), size = Size(subW, h))
                    x += subW
                }
                if (adW > 0f) {
                    drawRect(color = secondaryColor, topLeft = Offset(x, 0f), size = Size(adW, h))
                    x += adW
                }
                if (dirW > 0f) {
                    drawRect(color = tertiaryColor, topLeft = Offset(x, 0f), size = Size(dirW, h))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendPill("Langganan", primaryColor)
                LegendPill("Iklan", secondaryColor)
                LegendPill("Lainnya", tertiaryColor)
            }

            val impressions = analyticsEvents.count { it.funnelStage == "IMPRESSION" }
            val clicks = analyticsEvents.count { it.funnelStage == "CLICK" }
            val conversions = analyticsEvents.count { it.funnelStage == "CONVERTED" }
            val retention = analyticsEvents.count { it.funnelStage == "RETENTION" }

            Text(
                text = "Pelacakan Funnel: $impressions impresi • $clicks klik • $conversions konversi • $retention retensi • Rata-rata sesi ${String.format(Locale.US, "%.1f", metrics.avgSessionDurationSec)} dtk",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendPill(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TransactionRowCard(tx: BusinessTransaction) {
    val idLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
    val dateFormat = SimpleDateFormat("dd MMM HH:mm", idLocale)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tx.customerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (tx.isE2eEncrypted) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Terenkripsi E2E",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "${tx.planTier} • ${tx.paymentMethod} • ${dateFormat.format(Date(tx.createdAtMs))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (tx.decryptedNote.isNotBlank()) {
                    Text(
                        text = tx.decryptedNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = ReportExporter.formatIdr(tx.amountIdr),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = if (tx.synced) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (tx.synced) "Cloud Sync" else "Offline Queue",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
