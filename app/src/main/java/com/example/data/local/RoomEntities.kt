package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_ledger_entries")
data class LocalLedgerEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val entryType: String, // INCOME, EXPENSE, DEBT
    val paymentMethod: String, // TUNAI, QRIS, GOPAY, OVO, DANA, BCA_VA, MANDIRI_VA
    val amountIdr: Long,
    val costIdr: Long,
    val settled: Boolean,
    val encryptedNote: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val synced: Boolean = false
)

@Entity(tableName = "local_products")
data class LocalProductEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val sellPriceIdr: Long,
    val costPriceIdr: Long,
    val stockCount: Long,
    val active: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val synced: Boolean = false
)

@Entity(tableName = "local_transactions")
data class LocalTransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val customerName: String,
    val type: String, // SUBSCRIPTION, AD_REVENUE, DIRECT_SALE
    val planTier: String, // GRATIS_IKLAN, PRO, BISNIS, IKLAN_TERTARGET
    val paymentMethod: String,
    val amountIdr: Long,
    val status: String,
    val encryptedNote: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val synced: Boolean = false
)

@Entity(tableName = "local_ad_campaigns")
data class LocalAdCampaignEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val segment: String,
    val impressions: Long,
    val clicks: Long,
    val conversions: Long,
    val revenueIdr: Long,
    val active: Boolean,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val synced: Boolean = false
)

@Entity(tableName = "local_analytics_events")
data class LocalAnalyticsEventEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val eventName: String,
    val funnelStage: String,
    val screenName: String,
    val durationMs: Long,
    val createdAtMs: Long,
    val synced: Boolean = false
)

@Entity(tableName = "local_support_messages")
data class LocalSupportMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val sender: String,
    val channel: String,
    val encryptedBody: String,
    val previewText: String,
    val createdAtMs: Long,
    val synced: Boolean = false
)
