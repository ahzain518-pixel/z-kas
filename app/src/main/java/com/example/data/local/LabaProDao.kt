package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LabaProDao {

    // Ledger Entries (Kasir / Pemasukan / Pengeluaran / Kasbon)
    @Query("SELECT * FROM local_ledger_entries WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeLedgerEntries(userId: String): Flow<List<LocalLedgerEntryEntity>>

    @Query("SELECT * FROM local_ledger_entries WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedLedgerEntries(userId: String): List<LocalLedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgerEntry(entry: LocalLedgerEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgerEntries(list: List<LocalLedgerEntryEntity>)

    @Query("SELECT id FROM local_ledger_entries WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedLedgerEntryIds(userId: String): List<String>

    @Query("UPDATE local_ledger_entries SET synced = 1 WHERE id = :id")
    suspend fun markLedgerEntrySynced(id: String)

    // Catalog Products
    @Query("SELECT * FROM local_products WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeProducts(userId: String): Flow<List<LocalProductEntity>>

    @Query("SELECT * FROM local_products WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedProducts(userId: String): List<LocalProductEntity>

    @Query("SELECT id FROM local_products WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedProductIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: LocalProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(list: List<LocalProductEntity>)

    @Query("UPDATE local_products SET synced = 1 WHERE id = :id")
    suspend fun markProductSynced(id: String)

    // Transactions (Subscriptions & Monetization)
    @Query("SELECT * FROM local_transactions WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeTransactions(userId: String): Flow<List<LocalTransactionEntity>>

    @Query("SELECT * FROM local_transactions WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedTransactions(userId: String): List<LocalTransactionEntity>

    @Query("SELECT id FROM local_transactions WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedTransactionIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(tx: LocalTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(list: List<LocalTransactionEntity>)

    @Query("UPDATE local_transactions SET synced = 1 WHERE id = :id")
    suspend fun markTransactionSynced(id: String)

    // Ad Campaigns
    @Query("SELECT * FROM local_ad_campaigns WHERE userId = :userId ORDER BY updatedAtMs DESC")
    fun observeAdCampaigns(userId: String): Flow<List<LocalAdCampaignEntity>>

    @Query("SELECT * FROM local_ad_campaigns WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedAdCampaigns(userId: String): List<LocalAdCampaignEntity>

    @Query("SELECT id FROM local_ad_campaigns WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedAdCampaignIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdCampaign(campaign: LocalAdCampaignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdCampaigns(list: List<LocalAdCampaignEntity>)

    @Query("UPDATE local_ad_campaigns SET synced = 1 WHERE id = :id")
    suspend fun markAdCampaignSynced(id: String)

    // Analytics Events
    @Query("SELECT * FROM local_analytics_events WHERE userId = :userId ORDER BY createdAtMs DESC LIMIT 200")
    fun observeAnalyticsEvents(userId: String): Flow<List<LocalAnalyticsEventEntity>>

    @Query("SELECT * FROM local_analytics_events WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedAnalyticsEvents(userId: String): List<LocalAnalyticsEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnalyticsEvent(event: LocalAnalyticsEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnalyticsEvents(list: List<LocalAnalyticsEventEntity>)

    @Query("UPDATE local_analytics_events SET synced = 1 WHERE id = :id")
    suspend fun markAnalyticsEventSynced(id: String)

    @Query("SELECT synced FROM local_analytics_events WHERE id = :id LIMIT 1")
    suspend fun isAnalyticsEventSynced(id: String): Boolean?

    // Support Messages
    @Query("SELECT * FROM local_support_messages WHERE userId = :userId ORDER BY createdAtMs ASC")
    fun observeSupportMessages(userId: String): Flow<List<LocalSupportMessageEntity>>

    @Query("SELECT * FROM local_support_messages WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedSupportMessages(userId: String): List<LocalSupportMessageEntity>

    @Query("SELECT id FROM local_support_messages WHERE userId = :userId AND synced = 0")
    suspend fun getUnsyncedSupportMessageIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupportMessage(msg: LocalSupportMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupportMessages(list: List<LocalSupportMessageEntity>)

    @Query("UPDATE local_support_messages SET synced = 1 WHERE id = :id")
    suspend fun markSupportMessageSynced(id: String)

    @Query("SELECT synced FROM local_support_messages WHERE id = :id LIMIT 1")
    suspend fun isSupportMessageSynced(id: String): Boolean?

    @Query(
        "SELECT " +
            "(SELECT COUNT(*) FROM local_ledger_entries WHERE userId = :userId AND synced = 0) + " +
            "(SELECT COUNT(*) FROM local_products WHERE userId = :userId AND synced = 0) + " +
            "(SELECT COUNT(*) FROM local_transactions WHERE userId = :userId AND synced = 0) + " +
            "(SELECT COUNT(*) FROM local_ad_campaigns WHERE userId = :userId AND synced = 0) + " +
            "(SELECT COUNT(*) FROM local_analytics_events WHERE userId = :userId AND synced = 0) + " +
            "(SELECT COUNT(*) FROM local_support_messages WHERE userId = :userId AND synced = 0)"
    )
    fun observePendingSyncCount(userId: String): Flow<Int>
}
