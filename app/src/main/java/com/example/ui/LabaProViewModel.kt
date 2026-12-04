package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiSupportService
import com.example.ai.MarketAnalysisReport
import com.example.data.local.AppPreferences
import com.example.data.local.LocalAnalyticsEventEntity
import com.example.data.local.PreferencesManager
import com.example.data.remote.AdCampaignItem
import com.example.data.remote.BusinessTransaction
import com.example.data.remote.CatalogProductItem
import com.example.data.remote.FirestoreUserProfile
import com.example.data.remote.LabaProRepository
import com.example.data.remote.LedgerEntryItem
import com.example.data.remote.NetworkConnectivityObserver
import com.example.data.remote.SupportChatItem
import com.example.security.E2eeCryptoManager
import com.example.ui.theme.ThemeMode
import com.example.util.NotificationHelper
import com.example.util.ReportExporter
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "zKasVM"

sealed interface AiMarketState {
    data object Idle : AiMarketState
    data object Loading : AiMarketState
    data class Success(val report: MarketAnalysisReport) : AiMarketState
    data class Error(val message: String) : AiMarketState
}

sealed interface SupportChatState {
    data object Idle : SupportChatState
    data object Loading : SupportChatState
    data class Streaming(val partialReply: String) : SupportChatState
    data class Error(val message: String) : SupportChatState
}

data class LedgerSummary(
    val totalIncomeIdr: Long = 0L,
    val totalExpenseIdr: Long = 0L,
    val netProfitIdr: Long = 0L,
    val openDebtIdr: Long = 0L,
    val openDebtCount: Int = 0,
    val totalEntries: Int = 0
)

data class DashboardMetrics(
    val totalRevenueIdr: Long = 0L,
    val subscriptionRevenueIdr: Long = 0L,
    val adRevenueIdr: Long = 0L,
    val directSaleRevenueIdr: Long = 0L,
    val monthlyTargetIdr: Long = 2_000_000L,
    val progressRatio: Float = 0f,
    val successTxCount: Int = 0,
    val pendingTxCount: Int = 0,
    val activeSubscribersEstimate: Int = 0,
    val conversionRatePercent: Double = 0.0,
    val avgSessionDurationSec: Double = 0.0
)

class LabaProViewModel(
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val repository: LabaProRepository,
    private val prefs: PreferencesManager,
    private val networkObserver: NetworkConnectivityObserver,
    private val crypto: E2eeCryptoManager,
    private val aiService: GeminiSupportService
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkObserver.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkObserver.isCurrentlyOnline())

    val appPreferences: StateFlow<AppPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    val ledgerEntries: StateFlow<List<LedgerEntryItem>> = repository.observeLedgerEntries(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val products: StateFlow<List<CatalogProductItem>> = repository.observeProducts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<BusinessTransaction>> = repository.observeTransactions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adCampaigns: StateFlow<List<AdCampaignItem>> = repository.observeAdCampaigns(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val analyticsEvents: StateFlow<List<LocalAnalyticsEventEntity>> = repository.observeAnalyticsEvents(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val supportMessages: StateFlow<List<SupportChatItem>> = repository.observeSupportMessages(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.observePendingSyncCount(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _userProfile = MutableStateFlow<FirestoreUserProfile?>(null)
    val userProfile: StateFlow<FirestoreUserProfile?> = _userProfile.asStateFlow()

    private val _syncStatusMessage = MutableStateFlow<String?>(null)
    val syncStatusMessage: StateFlow<String?> = _syncStatusMessage.asStateFlow()

    private val _aiMarketState = MutableStateFlow<AiMarketState>(AiMarketState.Idle)
    val aiMarketState: StateFlow<AiMarketState> = _aiMarketState.asStateFlow()

    private val _supportChatState = MutableStateFlow<SupportChatState>(SupportChatState.Idle)
    val supportChatState: StateFlow<SupportChatState> = _supportChatState.asStateFlow()

    val e2eFingerprint: String = crypto.getKeyFingerprint()

    val ledgerSummary: StateFlow<LedgerSummary> = ledgerEntries
        .combine(products) { entries, _ ->
            val income = entries.filter { it.entryType == "INCOME" || (it.entryType == "DEBT" && it.settled) }
                .sumOf { it.amountIdr }
            val expense = entries.filter { it.entryType == "EXPENSE" }.sumOf { it.amountIdr }
            val costOfGoods = entries.filter { it.entryType == "INCOME" }.sumOf { it.costIdr }
            val openDebts = entries.filter { it.entryType == "DEBT" && !it.settled }
            LedgerSummary(
                totalIncomeIdr = income,
                totalExpenseIdr = expense + costOfGoods,
                netProfitIdr = income - (expense + costOfGoods),
                openDebtIdr = openDebts.sumOf { it.amountIdr },
                openDebtCount = openDebts.size,
                totalEntries = entries.size
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LedgerSummary())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        transactions,
        adCampaigns,
        analyticsEvents,
        userProfile,
        appPreferences
    ) { txList, campaigns, events, profile, prefsSnap ->
        val successTxs = txList.filter { it.status == "BERHASIL" }
        val subRev = successTxs.filter { it.type == "SUBSCRIPTION" }.sumOf { it.amountIdr }
        val adTxRev = successTxs.filter { it.type == "AD_REVENUE" }.sumOf { it.amountIdr }
        val campaignRev = campaigns.sumOf { it.revenueIdr }
        val directRev = successTxs.filter { it.type == "DIRECT_SALE" }.sumOf { it.amountIdr }
        val totalRev = subRev + adTxRev + campaignRev + directRev
        val target = if (prefsSnap.pendingSettingsSync) {
            prefsSnap.cachedMonthlyTargetIdr
        } else {
            profile?.monthlyTargetIdr ?: prefsSnap.cachedMonthlyTargetIdr
        }
        val ratio = if (target > 0) (totalRev.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f

        val impressions = events.count { it.funnelStage == "IMPRESSION" } + campaigns.sumOf { it.impressions }.toInt()
        val converted = events.count { it.funnelStage == "CONVERTED" } + successTxs.size
        val convRate = if (impressions > 0) (converted * 100.0) / impressions else if (converted > 0) 100.0 else 0.0
        val avgDurSec = if (events.isNotEmpty()) events.map { it.durationMs }.average() / 1000.0 else 0.0

        DashboardMetrics(
            totalRevenueIdr = totalRev,
            subscriptionRevenueIdr = subRev,
            adRevenueIdr = adTxRev + campaignRev,
            directSaleRevenueIdr = directRev,
            monthlyTargetIdr = target,
            progressRatio = ratio,
            successTxCount = successTxs.size,
            pendingTxCount = txList.count { it.status == "TERTUNDA" },
            activeSubscribersEstimate = successTxs.count { it.type == "SUBSCRIPTION" },
            conversionRatePercent = convRate,
            avgSessionDurationSec = avgDurSec
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DashboardMetrics())

    init {
        startCloudListeners()
        observeNetworkAutoSync()
    }

    private fun startCloudListeners() {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = userDisplayName,
                email = userEmail
            )
        }
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId).collect { result ->
                result.onSuccess { profile ->
                    if (profile != null) {
                        _userProfile.value = profile
                        if (!appPreferences.value.pendingSettingsSync) {
                            prefs.updateCachedPlanSettings(
                                activePlan = profile.activePlan,
                                monthlyTargetIdr = profile.monthlyTargetIdr,
                                adTargetingEnabled = profile.adTargetingEnabled,
                                pendingSync = false
                            )
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.observeCloudLedgerSync(currentUserId).collect { result ->
                result.onFailure { Log.w(TAG, "Ledger sync error: ${it.message}") }
            }
        }
        viewModelScope.launch {
            repository.observeCloudProductsSync(currentUserId).collect { result ->
                result.onFailure { Log.w(TAG, "Products sync error: ${it.message}") }
            }
        }
        viewModelScope.launch {
            repository.observeCloudSyncFeed(currentUserId).collect { result ->
                result.onFailure { Log.w(TAG, "Transactions sync error: ${it.message}") }
            }
        }
        viewModelScope.launch {
            repository.observeCloudCampaignsSync(currentUserId).collect { result ->
                result.onFailure { Log.w(TAG, "Campaigns sync error: ${it.message}") }
            }
        }
        viewModelScope.launch {
            repository.observeCloudSupportSync(currentUserId).collect { result ->
                result.onFailure { Log.w(TAG, "Support sync error: ${it.message}") }
            }
        }
    }

    private fun observeNetworkAutoSync() {
        viewModelScope.launch {
            combine(isOnline, appPreferences) { online, pref ->
                online && pref.autoSyncEnabled
            }.distinctUntilChanged().collect { shouldSync ->
                if (shouldSync) {
                    val synced = repository.syncPendingChanges(currentUserId).getOrNull() ?: 0
                    if (synced > 0) {
                        _syncStatusMessage.value = "$synced data offline otomatis tersinkron ke cloud (E2E)."
                    }
                }
            }
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            if (!isOnline.value) {
                _syncStatusMessage.value = "Mode offline aktif — catatan aman di perangkat dan akan sinkron otomatis saat online."
                return@launch
            }
            val result = repository.syncPendingChanges(currentUserId)
            result.onSuccess { count ->
                _syncStatusMessage.value = if (count > 0) {
                    "$count data berhasil disinkronkan ke cloud."
                } else {
                    "Semua buku kas & produk sudah tersinkron."
                }
            }.onFailure { err ->
                _syncStatusMessage.value = "Sinkronisasi tertunda: ${err.localizedMessage}"
            }
        }
    }

    fun clearStatusMessage() {
        _syncStatusMessage.value = null
    }

    fun recordScreenAnalytics(screenName: String, stage: String = "IMPRESSION", durationMs: Long = 1200L) {
        viewModelScope.launch {
            repository.logAnalyticsEvent(
                userId = currentUserId,
                eventName = "view_$screenName",
                funnelStage = stage,
                screenName = screenName,
                durationMs = durationMs,
                isOnline = isOnline.value
            )
        }
    }

    // --- CONSUMER CASHIER / LEDGER / CATALOG ACTIONS ---

    fun addLedgerEntry(
        context: Context,
        title: String,
        category: String,
        entryType: String,
        paymentMethod: String,
        amountIdr: Long,
        costIdr: Long,
        plainNote: String
    ) {
        viewModelScope.launch {
            val settled = entryType != "DEBT"
            val res = repository.addLedgerEntry(
                userId = currentUserId,
                title = title,
                category = category,
                entryType = entryType,
                paymentMethod = paymentMethod,
                amountIdr = amountIdr,
                costIdr = costIdr,
                settled = settled,
                plainNote = plainNote,
                isOnline = isOnline.value
            )
            repository.logAnalyticsEvent(
                userId = currentUserId,
                eventName = "ledger_${entryType.lowercase()}",
                funnelStage = if (entryType == "INCOME") "CONVERTED" else "RETENTION",
                screenName = "Kasir",
                durationMs = 1500L,
                isOnline = isOnline.value
            )
            res.onSuccess { item ->
                if (entryType == "INCOME" && appPreferences.value.txNotificationsEnabled) {
                    NotificationHelper.notifyTransactionSuccess(
                        context = context,
                        customerName = item.title,
                        amountFormatted = ReportExporter.formatIdr(item.amountIdr),
                        method = item.paymentMethod
                    )
                }
                _syncStatusMessage.value = if (isOnline.value) {
                    "Tercatat & tersinkron: ${item.title} (${ReportExporter.formatIdr(item.amountIdr)})"
                } else {
                    "Tersimpan offline: ${item.title} (${ReportExporter.formatIdr(item.amountIdr)})"
                }
            }
        }
    }

    fun sellFromProduct(
        context: Context,
        product: CatalogProductItem,
        paymentMethod: String
    ) {
        viewModelScope.launch {
            repository.addLedgerEntry(
                userId = currentUserId,
                title = "Jual ${product.name}",
                category = product.category,
                entryType = "INCOME",
                paymentMethod = paymentMethod,
                amountIdr = product.sellPriceIdr,
                costIdr = product.costPriceIdr,
                settled = true,
                plainNote = "Penjualan cepat dari katalog (${product.name})",
                isOnline = isOnline.value
            )
            if (product.stockCount > 0L) {
                repository.saveCatalogProduct(
                    userId = currentUserId,
                    existingId = product.id,
                    name = product.name,
                    category = product.category,
                    sellPriceIdr = product.sellPriceIdr,
                    costPriceIdr = product.costPriceIdr,
                    stockCount = (product.stockCount - 1L).coerceAtLeast(0L),
                    active = product.active,
                    createdAtMs = product.createdAtMs,
                    isOnline = isOnline.value
                )
            }
            if (appPreferences.value.txNotificationsEnabled) {
                NotificationHelper.notifyTransactionSuccess(
                    context = context,
                    customerName = product.name,
                    amountFormatted = ReportExporter.formatIdr(product.sellPriceIdr),
                    method = paymentMethod
                )
            }
            _syncStatusMessage.value = "Terjual 1x ${product.name} via $paymentMethod!"
        }
    }

    fun settleDebt(entry: LedgerEntryItem, paymentMethod: String) {
        viewModelScope.launch {
            repository.markLedgerSettled(entry, paymentMethod, isOnline.value)
            _syncStatusMessage.value = "Kasbon \"${entry.title}\" ditandai LUNAS via $paymentMethod."
        }
    }

    fun saveProduct(
        name: String,
        category: String,
        sellPriceIdr: Long,
        costPriceIdr: Long,
        stockCount: Long
    ) {
        viewModelScope.launch {
            repository.saveCatalogProduct(
                userId = currentUserId,
                name = name,
                category = category,
                sellPriceIdr = sellPriceIdr,
                costPriceIdr = costPriceIdr,
                stockCount = stockCount,
                isOnline = isOnline.value
            )
            _syncStatusMessage.value = "Produk \"$name\" ditambahkan ke katalog."
        }
    }

    fun recordTargetedAdClick(partnerName: String) {
        viewModelScope.launch {
            repository.logAnalyticsEvent(
                userId = currentUserId,
                eventName = "ad_click_$partnerName",
                funnelStage = "CLICK",
                screenName = "Kasir",
                durationMs = 800L,
                isOnline = isOnline.value
            )
            _syncStatusMessage.value = "Info promo mitra ($partnerName) dibuka. Upgrade Pro untuk bebas iklan."
        }
    }

    // --- MONETIZATION & OWNER ANALYTICS ---

    fun processLocalPayment(
        context: Context,
        customerName: String,
        type: String,
        planTier: String,
        paymentMethod: String,
        amountIdr: Long,
        note: String
    ) {
        viewModelScope.launch {
            val res = repository.recordTransaction(
                userId = currentUserId,
                customerName = customerName,
                type = type,
                planTier = planTier,
                paymentMethod = paymentMethod,
                amountIdr = amountIdr,
                status = "BERHASIL",
                plainNote = note.ifBlank { "Langganan $planTier via $paymentMethod" },
                isOnline = isOnline.value
            )
            if (type == "SUBSCRIPTION" && (planTier == "PRO" || planTier == "BISNIS")) {
                repository.updateBusinessSettings(
                    userId = currentUserId,
                    monthlyTargetIdr = dashboardMetrics.value.monthlyTargetIdr,
                    activePlan = planTier,
                    adTargetingEnabled = false,
                    isOnline = isOnline.value
                )
            }
            repository.logAnalyticsEvent(
                userId = currentUserId,
                eventName = "checkout_$paymentMethod",
                funnelStage = "CONVERTED",
                screenName = "Paket",
                durationMs = 2400L,
                isOnline = isOnline.value
            )
            res.onSuccess { tx ->
                if (appPreferences.value.txNotificationsEnabled) {
                    NotificationHelper.notifyTransactionSuccess(
                        context = context,
                        customerName = tx.customerName,
                        amountFormatted = ReportExporter.formatIdr(tx.amountIdr),
                        method = tx.paymentMethod
                    )
                }
                _syncStatusMessage.value = "Pembayaran ${ReportExporter.formatIdr(tx.amountIdr)} ($paymentMethod) berhasil!"
            }
        }
    }

    fun createOrUpdateAdCampaign(
        existingId: String? = null,
        name: String,
        segment: String,
        impressions: Long,
        clicks: Long,
        conversions: Long,
        revenueIdr: Long,
        active: Boolean
    ) {
        viewModelScope.launch {
            repository.saveAdCampaign(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                segment = segment,
                impressions = impressions,
                clicks = clicks,
                conversions = conversions,
                revenueIdr = revenueIdr,
                active = active,
                isOnline = isOnline.value
            )
            repository.logAnalyticsEvent(
                userId = currentUserId,
                eventName = "ad_campaign_saved",
                funnelStage = "CLICK",
                screenName = "Owner",
                durationMs = 900L,
                isOnline = isOnline.value
            )
            _syncStatusMessage.value = "Kampanye iklan \"$name\" diperbarui."
        }
    }

    fun updateBusinessSettings(monthlyTargetIdr: Long, activePlan: String, adTargetingEnabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateBusinessSettings(
                userId = currentUserId,
                monthlyTargetIdr = monthlyTargetIdr,
                activePlan = activePlan,
                adTargetingEnabled = adTargetingEnabled,
                isOnline = isOnline.value
            )
            res.onSuccess {
                _syncStatusMessage.value = if (isOnline.value) {
                    "Pengaturan paket & target diperbarui."
                } else {
                    "Paket & target disimpan offline."
                }
            }.onFailure { err ->
                _syncStatusMessage.value = "Disimpan offline; gagal sinkron cloud: ${err.localizedMessage}"
            }
        }
    }

    fun runAiMarketAnalysis(sector: String) {
        viewModelScope.launch {
            _aiMarketState.value = AiMarketState.Loading
            try {
                val report = aiService.generateMarketAnalysis(
                    businessSector = sector.ifBlank { "Warung Sembako & Toko Online UMKM Indonesia" },
                    targetMonthlyIdr = dashboardMetrics.value.monthlyTargetIdr,
                    currentRevenueIdr = dashboardMetrics.value.totalRevenueIdr
                )
                _aiMarketState.value = AiMarketState.Success(report)
                repository.logAnalyticsEvent(
                    userId = currentUserId,
                    eventName = "ai_market_analysis",
                    funnelStage = "RETENTION",
                    screenName = "Owner",
                    durationMs = 1500L,
                    isOnline = isOnline.value
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI market analysis timed out", e)
                _aiMarketState.value = AiMarketState.Error("Analisis AI melewati batas waktu. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI market analysis failed", e)
                _aiMarketState.value = AiMarketState.Error(
                    e.localizedMessage ?: "Gagal menjalankan analisis pasar Gemini."
                )
            }
        }
    }

    fun sendSupportMessage(channel: String, message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return

        viewModelScope.launch {
            repository.saveSupportMessage(
                userId = currentUserId,
                sender = "USER",
                channel = channel,
                plainBody = clean,
                isOnline = isOnline.value
            )

            if (channel == "LIVE_CHAT") {
                _syncStatusMessage.value = if (isOnline.value) {
                    "Pesan obrolan langsung terkirim & terenkripsi E2E."
                } else {
                    "Pesan obrolan langsung disimpan offline dan akan dikirim saat online."
                }
                return@launch
            }

            if (!isOnline.value) {
                _supportChatState.value = SupportChatState.Error(
                    "Asisten AI membutuhkan internet. Pertanyaan Anda tersimpan di antrean offline."
                )
                return@launch
            }

            _supportChatState.value = SupportChatState.Loading
            try {
                val history = supportMessages.value
                    .filter { it.channel == "AI_CHATBOT" }
                    .takeLast(8)
                    .map { item ->
                        val role = if (item.sender == "USER") "user" else "model"
                        content(role) { text(item.decryptedBody) }
                    }

                var finalReply = ""
                aiService.streamSupportReply(history = history, userMessage = clean)
                    .catch { throw it }
                    .collect { partial ->
                        finalReply = partial
                        _supportChatState.value = SupportChatState.Streaming(partial)
                    }

                if (finalReply.isNotBlank()) {
                    repository.saveSupportMessage(
                        userId = currentUserId,
                        sender = "AI_BOT",
                        channel = "AI_CHATBOT",
                        plainBody = finalReply,
                        isOnline = isOnline.value
                    )
                    _supportChatState.value = SupportChatState.Idle
                } else {
                    _supportChatState.value = SupportChatState.Error("Asisten AI tidak mengembalikan jawaban.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _supportChatState.value = SupportChatState.Error("Respons AI habis waktu. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _supportChatState.value = SupportChatState.Error(
                    e.localizedMessage ?: "Gagal menghubungi asisten AI."
                )
            }
        }
    }

    fun sendTestRetentionNotification(context: Context) {
        val summary = ledgerSummary.value
        val sent = NotificationHelper.notifyDailyRetention(
            context = context,
            progressPercent = if (summary.totalEntries > 0) 100 else 0,
            remainingFormatted = "Laba bersih saat ini ${ReportExporter.formatIdr(summary.netProfitIdr)}"
        )
        _syncStatusMessage.value = if (sent) {
            "Notifikasi pengingat catat kas dikirim!"
        } else {
            "Aktifkan izin notifikasi terlebih dahulu."
        }
    }

    fun sendUpdateNotification(context: Context) {
        val sent = NotificationHelper.notifyAppUpdate(
            context = context,
            versionNote = "z-kas v2.5: Kalkulator HPP, Kasbon 1-Tap Lunas, & Ekspor PDF/CSV Offline!"
        )
        _syncStatusMessage.value = if (sent) {
            "Notifikasi pembaruan aplikasi dikirim!"
        } else {
            "Aktifkan izin notifikasi terlebih dahulu."
        }
    }

    fun exportCsv(context: Context) {
        val res = ReportExporter.exportCsvAndShare(
            context = context,
            ledgerEntries = ledgerEntries.value,
            transactions = transactions.value,
            campaigns = adCampaigns.value,
            monthlyTargetIdr = dashboardMetrics.value.monthlyTargetIdr
        )
        res.onSuccess {
            _syncStatusMessage.value = "Laporan CSV siap dibagikan (${it.name})."
        }.onFailure {
            _syncStatusMessage.value = "Gagal mengekspor CSV: ${it.localizedMessage}"
        }
    }

    fun exportPdf(context: Context) {
        val res = ReportExporter.exportPdfAndShare(
            context = context,
            businessName = userDisplayName.ifBlank { "Usaha z-kas" },
            ledgerEntries = ledgerEntries.value,
            transactions = transactions.value,
            campaigns = adCampaigns.value,
            monthlyTargetIdr = dashboardMetrics.value.monthlyTargetIdr
        )
        res.onSuccess {
            _syncStatusMessage.value = "Laporan PDF siap dibagikan (${it.name})."
        }.onFailure {
            _syncStatusMessage.value = "Gagal mengekspor PDF: ${it.localizedMessage}"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setTxNotifications(enabled: Boolean) {
        viewModelScope.launch { prefs.setTxNotifications(enabled) }
    }

    fun setRetentionNotifications(enabled: Boolean) {
        viewModelScope.launch { prefs.setRetentionNotifications(enabled) }
    }

    fun setUpdateNotifications(enabled: Boolean) {
        viewModelScope.launch { prefs.setUpdateNotifications(enabled) }
    }

    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSync(enabled) }
    }
}
