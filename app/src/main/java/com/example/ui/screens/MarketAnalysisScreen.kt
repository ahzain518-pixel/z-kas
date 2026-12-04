package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.AiMarketState
import com.example.util.ReportExporter
import kotlin.math.ceil
import kotlin.math.roundToLong

@Composable
fun MarketAnalysisScreen(
    monthlyTargetIdr: Long,
    isOnline: Boolean,
    aiMarketState: AiMarketState,
    onRunAiMarketAnalysis: (String) -> Unit,
    onUpdateMonthlyTarget: (Long) -> Unit,
    onRecordScreenView: () -> Unit
) {
    LaunchedEffect(Unit) { onRecordScreenView() }

    var sectorInput by remember { mutableStateOf("z-kas: Aplikasi Kasir, Pembukuan & Catat Kasbon UMKM Indonesia") }
    var subPriceSlider by remember { mutableFloatStateOf(25f) } // in thousands IDR (Rp 25rb/bln)
    var subscribersSlider by remember { mutableFloatStateOf(65f) }
    var adImpressionsKSlider by remember { mutableFloatStateOf(90f) } // thousand impressions/month

    val priceIdr = subPriceSlider.roundToLong() * 1000L
    val subscribers = subscribersSlider.toInt()
    val subMonthlyIdr = priceIdr * subscribers
    // Realistic Indonesia native ad eCPM ~ Rp 4.500 per 1000 impressions
    val adMonthlyIdr = (adImpressionsKSlider.roundToLong() * 4500L)
    val projectedTotalIdr = subMonthlyIdr + adMonthlyIdr
    val neededSubsAtPrice = if (priceIdr > 0) ceil((monthlyTargetIdr - adMonthlyIdr).coerceAtLeast(0L).toDouble() / priceIdr.toDouble()).toInt() else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Indonesian Market Analysis Overview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "1. Kenapa Warga Indonesia Butuh z-kas?",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    MarketInsightBullet(
                        title = "Celah Pasar: Alternatif POS Mahal & Aplikasi Berat",
                        detail = "Indonesia punya 64+ juta UMKM/warung. Banyak aplikasi POS mematok Rp 150rb–350rb/bulan dan wajib online. z-kas hadir 100% offline-first dengan paket Pro hanya Rp 25.000/bulan via QRIS/e-wallet."
                    )
                    MarketInsightBullet(
                        title = "Fitur Paling Dicari: Catat Kasbon + Laba HPP + Ekspor KUR",
                        detail = "Masalah terbesar pemilik usaha kecil adalah uang pribadi tercampur modal dan lupa menagih kasbon. z-kas memisahkan HPP, mengingatkan kasbon, dan mengekspor laporan PDF/CSV."
                    )
                    MarketInsightBullet(
                        title = "Matematika Untung Owner Rp 2.000.000/Bulan",
                        detail = "Dengan harga Rp 25.000/bln, cukup 80 pelanggan Pro (= Rp 2 jt) atau kombinasi 65 pelanggan Pro (Rp 1,625 jt) + iklan supplier tertarget di tier Gratis (~Rp 405 rb) untuk tembus Rp 2 jt/bulan!"
                    )
                }
            }
        }

        // Section 2: Interactive Rp 2,000,000/Month Simulator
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
                            Icons.Filled.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "2. Simulator Target Rp 2 Jt/Bulan",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Text(
                        text = "Harga Langganan Pro: ${ReportExporter.formatIdr(priceIdr)} / bulan",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = subPriceSlider,
                        onValueChange = { subPriceSlider = it },
                        valueRange = 15f..199f
                    )

                    Text(
                        text = "Jumlah Pelanggan Berbayar: $subscribers akun (${ReportExporter.formatIdr(subMonthlyIdr)})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = subscribersSlider,
                        onValueChange = { subscribersSlider = it },
                        valueRange = 0f..150f
                    )

                    Text(
                        text = "Impresi Iklan Tertarget: ${adImpressionsKSlider.toInt()}rb / bln (${ReportExporter.formatIdr(adMonthlyIdr)})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = adImpressionsKSlider,
                        onValueChange = { adImpressionsKSlider = it },
                        valueRange = 0f..500f
                    )

                    Surface(
                        color = if (projectedTotalIdr >= monthlyTargetIdr) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Proyeksi Laba Kotor Bulanan: ${ReportExporter.formatIdr(projectedTotalIdr)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (projectedTotalIdr >= monthlyTargetIdr) {
                                    "Target ${ReportExporter.formatIdr(monthlyTargetIdr)} tercapai! Surplus ${ReportExporter.formatIdr(projectedTotalIdr - monthlyTargetIdr)}."
                                } else {
                                    "Butuh $neededSubsAtPrice pelanggan paket ini (dengan asumsi iklan saat ini) untuk menembus ${ReportExporter.formatIdr(monthlyTargetIdr)}."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = { onUpdateMonthlyTarget(projectedTotalIdr.coerceAtLeast(2_000_000L)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_target_button")
                    ) {
                        Text("Terapkan Proyeksi Sebagai Target Bisnis")
                    }
                }
            }
        }

        // Section 3: Gemini AI Dynamic Market Analysis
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
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "3. Riset Pasar & Strategi AI (Gemini)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    OutlinedTextField(
                        value = sectorInput,
                        onValueChange = { sectorInput = it },
                        label = { Text("Niche / Model Aplikasi Anda") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = { onRunAiMarketAnalysis(sectorInput) },
                        enabled = isOnline && aiMarketState !is AiMarketState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ai_market_button")
                    ) {
                        if (aiMarketState is AiMarketState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Menganalisis Pasar...")
                        } else {
                            Text(
                                if (isOnline) "Analisis Pasar dengan AI"
                                else "Analisis AI Butuh Koneksi Internet"
                            )
                        }
                    }

                    when (aiMarketState) {
                        is AiMarketState.Error -> {
                            Text(
                                text = aiMarketState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        is AiMarketState.Success -> {
                            val r = aiMarketState.report
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = r.nicheSummary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Harga Rekomendasi: ${ReportExporter.formatIdr(r.recommendedPriceIdr)}/bln • Target: ${r.subscribersNeededFor2M} pelanggan • Potensi Iklan: ${ReportExporter.formatIdr(r.adRevenuePotentialIdr)}/bln",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    r.tacticalSteps.forEachIndexed { idx, step ->
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = "Contoh Copy Notif Retensi: \"${r.retentionHook}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketInsightBullet(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
