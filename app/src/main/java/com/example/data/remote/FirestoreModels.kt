package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val monthlyTargetIdr: Long = 2_000_000L,
    val activePlan: String = "GRATIS_IKLAN",
    val adTargetingEnabled: Boolean = true,
    val e2eKeyFingerprint: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "",
    val entryType: String = "INCOME",
    val paymentMethod: String = "TUNAI",
    val amountIdr: Long = 0L,
    val costIdr: Long = 0L,
    val settled: Boolean = true,
    val encryptedNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreProduct(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "",
    val sellPriceIdr: Long = 0L,
    val costPriceIdr: Long = 0L,
    val stockCount: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val type: String = "SUBSCRIPTION",
    val planTier: String = "PRO",
    val paymentMethod: String = "QRIS",
    val amountIdr: Long = 0L,
    val status: String = "BERHASIL",
    val encryptedNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAdCampaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val segment: String = "",
    val impressions: Long = 0L,
    val clicks: Long = 0L,
    val conversions: Long = 0L,
    val revenueIdr: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAnalyticsEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventName: String = "",
    val funnelStage: String = "IMPRESSION",
    val screenName: String = "",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val channel: String = "AI_CHATBOT",
    val encryptedBody: String = "",
    val previewText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
