package com.example.data.remote

import android.util.Log
import com.example.data.local.LabaProDao
import com.example.data.local.LocalAdCampaignEntity
import com.example.data.local.LocalAnalyticsEventEntity
import com.example.data.local.LocalLedgerEntryEntity
import com.example.data.local.LocalProductEntity
import com.example.data.local.LocalSupportMessageEntity
import com.example.data.local.LocalTransactionEntity
import com.example.data.local.PreferencesManager
import com.example.security.E2eeCryptoManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.UUID

private const val TAG = "zKasRepo"

data class LedgerEntryItem(
    val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val entryType: String, // INCOME, EXPENSE, DEBT
    val paymentMethod: String,
    val amountIdr: Long,
    val costIdr: Long,
    val settled: Boolean,
    val decryptedNote: String,
    val isE2eEncrypted: Boolean,
    val createdAtMs: Long,
    val synced: Boolean
)

data class CatalogProductItem(
    val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val sellPriceIdr: Long,
    val costPriceIdr: Long,
    val stockCount: Long,
    val active: Boolean,
    val createdAtMs: Long,
    val synced: Boolean
)

data class BusinessTransaction(
    val id: String,
    val userId: String,
    val customerName: String,
    val type: String,
    val planTier: String,
    val paymentMethod: String,
    val amountIdr: Long,
    val status: String,
    val decryptedNote: String,
    val isE2eEncrypted: Boolean,
    val createdAtMs: Long,
    val synced: Boolean
)

data class AdCampaignItem(
    val id: String,
    val userId: String,
    val name: String,
    val segment: String,
    val impressions: Long,
    val clicks: Long,
    val conversions: Long,
    val revenueIdr: Long,
    val active: Boolean,
    val createdAtMs: Long,
    val synced: Boolean
)

data class SupportChatItem(
    val id: String,
    val sender: String,
    val channel: String,
    val decryptedBody: String,
    val isE2eEncrypted: Boolean,
    val createdAtMs: Long,
    val synced: Boolean
)

class LabaProRepository(
    private val db: FirebaseFirestore,
    private val dao: LabaProDao,
    private val crypto: E2eeCryptoManager,
    private val prefs: PreferencesManager,
    private val auth: FirebaseAuth
) {
    private val syncMutex = Mutex()

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    // --- OFFLINE-FIRST STREAMS ---

    fun observeLedgerEntries(userId: String): Flow<List<LedgerEntryItem>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeLedgerEntries(userId).map { rows ->
            rows.map { row ->
                LedgerEntryItem(
                    id = row.id,
                    userId = row.userId,
                    title = row.title,
                    category = row.category,
                    entryType = row.entryType,
                    paymentMethod = row.paymentMethod,
                    amountIdr = row.amountIdr,
                    costIdr = row.costIdr,
                    settled = row.settled,
                    decryptedNote = crypto.decrypt(row.encryptedNote),
                    isE2eEncrypted = crypto.isEncrypted(row.encryptedNote),
                    createdAtMs = row.createdAtMs,
                    synced = row.synced
                )
            }
        }
    }

    fun observeProducts(userId: String): Flow<List<CatalogProductItem>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeProducts(userId).map { rows ->
            rows.map { row ->
                CatalogProductItem(
                    id = row.id,
                    userId = row.userId,
                    name = row.name,
                    category = row.category,
                    sellPriceIdr = row.sellPriceIdr,
                    costPriceIdr = row.costPriceIdr,
                    stockCount = row.stockCount,
                    active = row.active,
                    createdAtMs = row.createdAtMs,
                    synced = row.synced
                )
            }
        }
    }

    fun observeTransactions(userId: String): Flow<List<BusinessTransaction>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeTransactions(userId).map { rows ->
            rows.map { row ->
                BusinessTransaction(
                    id = row.id,
                    userId = row.userId,
                    customerName = row.customerName,
                    type = row.type,
                    planTier = row.planTier,
                    paymentMethod = row.paymentMethod,
                    amountIdr = row.amountIdr,
                    status = row.status,
                    decryptedNote = crypto.decrypt(row.encryptedNote),
                    isE2eEncrypted = crypto.isEncrypted(row.encryptedNote),
                    createdAtMs = row.createdAtMs,
                    synced = row.synced
                )
            }
        }
    }

    fun observeAdCampaigns(userId: String): Flow<List<AdCampaignItem>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeAdCampaigns(userId).map { rows ->
            rows.map { row ->
                AdCampaignItem(
                    id = row.id,
                    userId = row.userId,
                    name = row.name,
                    segment = row.segment,
                    impressions = row.impressions,
                    clicks = row.clicks,
                    conversions = row.conversions,
                    revenueIdr = row.revenueIdr,
                    active = row.active,
                    createdAtMs = row.createdAtMs,
                    synced = row.synced
                )
            }
        }
    }

    fun observeAnalyticsEvents(userId: String): Flow<List<LocalAnalyticsEventEntity>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeAnalyticsEvents(userId)
    }

    fun observeSupportMessages(userId: String): Flow<List<SupportChatItem>> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observeSupportMessages(userId).map { rows ->
            rows.map { row ->
                SupportChatItem(
                    id = row.id,
                    sender = row.sender,
                    channel = row.channel,
                    decryptedBody = crypto.decrypt(row.encryptedBody),
                    isE2eEncrypted = crypto.isEncrypted(row.encryptedBody),
                    createdAtMs = row.createdAtMs,
                    synced = row.synced
                )
            }
        }
    }

    fun observePendingSyncCount(userId: String): Flow<Int> {
        if (userId.isBlank()) return emptyFlow()
        return dao.observePendingSyncCount(userId)
    }

    // --- CLOUD REALTIME MIRROR LISTENERS ---

    fun observeUserProfile(userId: String): Flow<Result<FirestoreUserProfile?>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(null))
            return@flow
        }
        val path = "users/$userId"
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                val profile = snapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                Result.success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(root, OperationType.GET, path)
                }
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    fun observeCloudLedgerSync(userId: String): Flow<Result<Unit>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(Unit))
            return@flow
        }
        val path = "users/$userId/ledger_entries"
        db.collection("users").document(userId).collection("ledger_entries")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    FirestoreLedgerEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unsyncedIds = dao.getUnsyncedLedgerEntryIds(userId).toSet()
                val entities = remote
                    .filter { it.id !in unsyncedIds }
                    .map { item ->
                        LocalLedgerEntryEntity(
                            id = item.id,
                            userId = item.userId,
                            title = item.title,
                            category = item.category,
                            entryType = item.entryType,
                            paymentMethod = item.paymentMethod,
                            amountIdr = item.amountIdr,
                            costIdr = item.costIdr,
                            settled = item.settled,
                            encryptedNote = item.encryptedNote,
                            createdAtMs = item.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMs = item.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            synced = true
                        )
                    }
                if (entities.isNotEmpty()) dao.upsertLedgerEntries(entities)
                Result.success(Unit)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) handleFirestoreError(root, OperationType.LIST, path)
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    fun observeCloudProductsSync(userId: String): Flow<Result<Unit>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(Unit))
            return@flow
        }
        val path = "users/$userId/products"
        db.collection("users").document(userId).collection("products")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    FirestoreProduct::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unsyncedIds = dao.getUnsyncedProductIds(userId).toSet()
                val entities = remote
                    .filter { it.id !in unsyncedIds }
                    .map { p ->
                        LocalProductEntity(
                            id = p.id,
                            userId = p.userId,
                            name = p.name,
                            category = p.category,
                            sellPriceIdr = p.sellPriceIdr,
                            costPriceIdr = p.costPriceIdr,
                            stockCount = p.stockCount,
                            active = p.active,
                            createdAtMs = p.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMs = p.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            synced = true
                        )
                    }
                if (entities.isNotEmpty()) dao.upsertProducts(entities)
                Result.success(Unit)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) handleFirestoreError(root, OperationType.LIST, path)
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    fun observeCloudSyncFeed(userId: String): Flow<Result<Unit>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(Unit))
            return@flow
        }
        val path = "users/$userId/transactions"
        db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { snapshot ->
                val remoteTxs = snapshot.toObjects(
                    FirestoreTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unsyncedIds = dao.getUnsyncedTransactionIds(userId).toSet()
                val entities = remoteTxs
                    .filter { it.id !in unsyncedIds }
                    .map { tx ->
                        LocalTransactionEntity(
                            id = tx.id,
                            userId = tx.userId,
                            customerName = tx.customerName,
                            type = tx.type,
                            planTier = tx.planTier,
                            paymentMethod = tx.paymentMethod,
                            amountIdr = tx.amountIdr,
                            status = tx.status,
                            encryptedNote = tx.encryptedNote,
                            createdAtMs = tx.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMs = tx.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            synced = true
                        )
                    }
                if (entities.isNotEmpty()) dao.upsertTransactions(entities)
                Result.success(Unit)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) handleFirestoreError(root, OperationType.LIST, path)
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    fun observeCloudCampaignsSync(userId: String): Flow<Result<Unit>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(Unit))
            return@flow
        }
        val path = "users/$userId/ad_campaigns"
        db.collection("users").document(userId).collection("ad_campaigns")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    FirestoreAdCampaign::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unsyncedIds = dao.getUnsyncedAdCampaignIds(userId).toSet()
                val entities = remote
                    .filter { it.id !in unsyncedIds }
                    .map { c ->
                        LocalAdCampaignEntity(
                            id = c.id,
                            userId = c.userId,
                            name = c.name,
                            segment = c.segment,
                            impressions = c.impressions,
                            clicks = c.clicks,
                            conversions = c.conversions,
                            revenueIdr = c.revenueIdr,
                            active = c.active,
                            createdAtMs = c.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtMs = c.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            synced = true
                        )
                    }
                if (entities.isNotEmpty()) dao.upsertAdCampaigns(entities)
                Result.success(Unit)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) handleFirestoreError(root, OperationType.LIST, path)
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    fun observeCloudSupportSync(userId: String): Flow<Result<Unit>> = flow {
        if (userId.isBlank()) {
            emit(Result.success(Unit))
            return@flow
        }
        val path = "users/$userId/support_messages"
        db.collection("users").document(userId).collection("support_messages")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(
                    FirestoreSupportMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val unsyncedIds = dao.getUnsyncedSupportMessageIds(userId).toSet()
                val entities = remote
                    .filter { it.id !in unsyncedIds }
                    .map { m ->
                        LocalSupportMessageEntity(
                            id = m.id,
                            userId = m.userId,
                            sender = m.sender,
                            channel = m.channel,
                            encryptedBody = m.encryptedBody,
                            previewText = m.previewText,
                            createdAtMs = m.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            synced = true
                        )
                    }
                if (entities.isNotEmpty()) dao.upsertSupportMessages(entities)
                Result.success(Unit)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: (error as? Exception) ?: Exception(error)
                if (auth.currentUser?.uid == userId) handleFirestoreError(root, OperationType.LIST, path)
                emit(Result.failure(root))
            }
            .collect { emit(it) }
    }

    // --- PROFILE ---

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String,
        monthlyTargetIdr: Long = 2_000_000L,
        activePlan: String = "GRATIS_IKLAN",
        adTargetingEnabled: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "UID mismatch" }
            val safeName = displayName.trim().ifBlank { "Pemilik Usaha" }.take(80)
            val safeEmail = email.trim().ifBlank { "user@zkas.id" }.take(120)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "monthlyTargetIdr" to monthlyTargetIdr.coerceIn(100_000L, 1_000_000_000L),
                        "activePlan" to activePlan,
                        "adTargetingEnabled" to adTargetingEnabled,
                        "e2eKeyFingerprint" to crypto.getKeyFingerprint().take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "e2eKeyFingerprint" to crypto.getKeyFingerprint().take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBusinessSettings(
        userId: String,
        monthlyTargetIdr: Long,
        activePlan: String,
        adTargetingEnabled: Boolean,
        isOnline: Boolean = true
    ): Result<Unit> {
        val safeTarget = monthlyTargetIdr.coerceIn(100_000L, 1_000_000_000L)
        prefs.updateCachedPlanSettings(
            activePlan = activePlan,
            monthlyTargetIdr = safeTarget,
            adTargetingEnabled = adTargetingEnabled,
            pendingSync = true
        )
        if (!isOnline) {
            return Result.success(Unit)
        }
        val path = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "UID mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "monthlyTargetIdr" to safeTarget,
                    "activePlan" to activePlan,
                    "adTargetingEnabled" to adTargetingEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            prefs.updateCachedPlanSettings(
                activePlan = activePlan,
                monthlyTargetIdr = safeTarget,
                adTargetingEnabled = adTargetingEnabled,
                pendingSync = false
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- OFFLINE-FIRST CONSUMER LEDGER & CATALOG WRITES ---

    suspend fun addLedgerEntry(
        userId: String,
        title: String,
        category: String,
        entryType: String,
        paymentMethod: String,
        amountIdr: Long,
        costIdr: Long,
        settled: Boolean,
        plainNote: String,
        isOnline: Boolean
    ): Result<LocalLedgerEntryEntity> {
        val now = System.currentTimeMillis()
        val entity = LocalLedgerEntryEntity(
            id = newDocId("led"),
            userId = userId,
            title = title.trim().ifBlank { "Transaksi Kasir" }.take(100),
            category = category.trim().ifBlank { "Umum" }.take(60),
            entryType = entryType,
            paymentMethod = paymentMethod,
            amountIdr = amountIdr.coerceIn(0L, 500_000_000L),
            costIdr = costIdr.coerceIn(0L, 500_000_000L),
            settled = settled,
            encryptedNote = crypto.encrypt(plainNote.trim().take(600)).take(2048),
            createdAtMs = now,
            updatedAtMs = now,
            synced = false
        )
        dao.upsertLedgerEntry(entity)
        if (isOnline) syncLedgerEntryToCloud(entity)
        return Result.success(entity)
    }

    suspend fun markLedgerSettled(
        entry: LedgerEntryItem,
        paymentMethod: String,
        isOnline: Boolean
    ): Result<Unit> {
        val now = System.currentTimeMillis()
        val updated = LocalLedgerEntryEntity(
            id = entry.id,
            userId = entry.userId,
            title = entry.title,
            category = entry.category,
            entryType = entry.entryType,
            paymentMethod = paymentMethod,
            amountIdr = entry.amountIdr,
            costIdr = entry.costIdr,
            settled = true,
            encryptedNote = crypto.encrypt("${entry.decryptedNote} [Lunas via $paymentMethod]".trim().take(600)).take(2048),
            createdAtMs = entry.createdAtMs,
            updatedAtMs = now,
            synced = false
        )
        dao.upsertLedgerEntry(updated)
        if (isOnline) syncLedgerEntryToCloud(updated)
        return Result.success(Unit)
    }

    suspend fun saveCatalogProduct(
        userId: String,
        existingId: String? = null,
        name: String,
        category: String,
        sellPriceIdr: Long,
        costPriceIdr: Long,
        stockCount: Long,
        active: Boolean = true,
        createdAtMs: Long? = null,
        isOnline: Boolean
    ): Result<LocalProductEntity> {
        val now = System.currentTimeMillis()
        val entity = LocalProductEntity(
            id = existingId?.takeIf { it.isNotBlank() } ?: newDocId("prd"),
            userId = userId,
            name = name.trim().ifBlank { "Produk UMKM" }.take(80),
            category = category.trim().ifBlank { "Minuman & Makanan" }.take(60),
            sellPriceIdr = sellPriceIdr.coerceIn(0L, 500_000_000L),
            costPriceIdr = costPriceIdr.coerceIn(0L, 500_000_000L),
            stockCount = stockCount.coerceIn(0L, 10_000_000L),
            active = active,
            createdAtMs = createdAtMs ?: now,
            updatedAtMs = now,
            synced = false
        )
        dao.upsertProduct(entity)
        if (isOnline) syncProductToCloud(entity)
        return Result.success(entity)
    }

    // --- MONETIZATION, ADS, ANALYTICS & SUPPORT WRITES ---

    suspend fun recordTransaction(
        userId: String,
        customerName: String,
        type: String,
        planTier: String,
        paymentMethod: String,
        amountIdr: Long,
        status: String,
        plainNote: String,
        isOnline: Boolean
    ): Result<LocalTransactionEntity> {
        val now = System.currentTimeMillis()
        val entity = LocalTransactionEntity(
            id = newDocId("tx"),
            userId = userId,
            customerName = customerName.trim().ifBlank { "Pengguna z-kas" }.take(80),
            type = type,
            planTier = planTier,
            paymentMethod = paymentMethod,
            amountIdr = amountIdr.coerceIn(0L, 500_000_000L),
            status = status,
            encryptedNote = crypto.encrypt(plainNote.trim().take(600)).take(2048),
            createdAtMs = now,
            updatedAtMs = now,
            synced = false
        )
        dao.upsertTransaction(entity)
        if (isOnline) syncTransactionToCloud(entity)
        return Result.success(entity)
    }

    suspend fun saveAdCampaign(
        userId: String,
        existingId: String? = null,
        name: String,
        segment: String,
        impressions: Long,
        clicks: Long,
        conversions: Long,
        revenueIdr: Long,
        active: Boolean,
        isOnline: Boolean
    ): Result<LocalAdCampaignEntity> {
        val now = System.currentTimeMillis()
        val entity = LocalAdCampaignEntity(
            id = existingId?.takeIf { it.isNotBlank() } ?: newDocId("ad"),
            userId = userId,
            name = name.trim().ifBlank { "Iklan Supplier UMKM" }.take(80),
            segment = segment.trim().ifBlank { "Pengguna Paket Gratis" }.take(60),
            impressions = impressions.coerceIn(0L, 100_000_000L),
            clicks = clicks.coerceIn(0L, 100_000_000L),
            conversions = conversions.coerceIn(0L, 100_000_000L),
            revenueIdr = revenueIdr.coerceIn(0L, 500_000_000L),
            active = active,
            createdAtMs = now,
            updatedAtMs = now,
            synced = false
        )
        dao.upsertAdCampaign(entity)
        if (isOnline) syncCampaignToCloud(entity)
        return Result.success(entity)
    }

    suspend fun logAnalyticsEvent(
        userId: String,
        eventName: String,
        funnelStage: String,
        screenName: String,
        durationMs: Long,
        isOnline: Boolean
    ) {
        val now = System.currentTimeMillis()
        val entity = LocalAnalyticsEventEntity(
            id = newDocId("evt"),
            userId = userId,
            eventName = eventName.trim().ifBlank { "page_view" }.take(64),
            funnelStage = funnelStage,
            screenName = screenName.trim().ifBlank { "Kasir" }.take(64),
            durationMs = durationMs.coerceIn(0L, 86_400_000L),
            createdAtMs = now,
            synced = false
        )
        dao.upsertAnalyticsEvent(entity)
        if (isOnline) syncAnalyticsEventToCloud(entity)
    }

    suspend fun saveSupportMessage(
        userId: String,
        sender: String,
        channel: String,
        plainBody: String,
        isOnline: Boolean
    ): LocalSupportMessageEntity {
        val now = System.currentTimeMillis()
        val cleanBody = plainBody.trim().take(1500)
        val entity = LocalSupportMessageEntity(
            id = newDocId("msg"),
            userId = userId,
            sender = sender,
            channel = channel,
            encryptedBody = crypto.encrypt(cleanBody).take(4096),
            previewText = cleanBody.replace("\n", " ").take(120),
            createdAtMs = now,
            synced = false
        )
        dao.upsertSupportMessage(entity)
        if (isOnline) syncSupportMessageToCloud(entity)
        return entity
    }

    // --- AUTO-SYNC PENDING OFFLINE QUEUE ---

    suspend fun syncPendingChanges(userId: String): Result<Int> = syncMutex.withLock {
        try {
            val uid = requireUid()
            if (uid != userId) return@withLock Result.success(0)
            var syncedCount = 0

            dao.getUnsyncedLedgerEntries(userId).forEach { entry ->
                if (syncLedgerEntryToCloudLocked(entry).isSuccess) syncedCount++
            }
            dao.getUnsyncedProducts(userId).forEach { product ->
                if (syncProductToCloudLocked(product).isSuccess) syncedCount++
            }
            dao.getUnsyncedTransactions(userId).forEach { tx ->
                if (syncTransactionToCloudLocked(tx).isSuccess) syncedCount++
            }
            dao.getUnsyncedAdCampaigns(userId).forEach { campaign ->
                if (syncCampaignToCloudLocked(campaign).isSuccess) syncedCount++
            }
            dao.getUnsyncedAnalyticsEvents(userId).forEach { evt ->
                if (syncAnalyticsEventToCloudLocked(evt).isSuccess) syncedCount++
            }
            dao.getUnsyncedSupportMessages(userId).forEach { msg ->
                if (syncSupportMessageToCloudLocked(msg).isSuccess) syncedCount++
            }

            val currentPrefs = prefs.preferencesFlow.first()
            if (currentPrefs.pendingSettingsSync) {
                val settingsRes = updateBusinessSettings(
                    userId = userId,
                    monthlyTargetIdr = currentPrefs.cachedMonthlyTargetIdr,
                    activePlan = currentPrefs.cachedActivePlan,
                    adTargetingEnabled = currentPrefs.cachedAdTargetingEnabled,
                    isOnline = true
                )
                if (settingsRes.isSuccess) syncedCount++
            }

            prefs.updateLastSyncTime(System.currentTimeMillis())
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auto-sync incomplete: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun syncLedgerEntryToCloud(entry: LocalLedgerEntryEntity): Result<Unit> =
        syncMutex.withLock { syncLedgerEntryToCloudLocked(entry) }

    private suspend fun syncLedgerEntryToCloudLocked(entry: LocalLedgerEntryEntity): Result<Unit> {
        val path = "users/${entry.userId}/ledger_entries/${entry.id}"
        return try {
            val uid = requireUid()
            check(uid == entry.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("ledger_entries").document(entry.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to entry.title.take(100),
                        "category" to entry.category.take(60),
                        "entryType" to entry.entryType,
                        "paymentMethod" to entry.paymentMethod,
                        "amountIdr" to entry.amountIdr,
                        "costIdr" to entry.costIdr,
                        "settled" to entry.settled,
                        "encryptedNote" to entry.encryptedNote.take(2048),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "settled" to entry.settled,
                        "paymentMethod" to entry.paymentMethod,
                        "encryptedNote" to entry.encryptedNote.take(2048),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markLedgerEntrySynced(entry.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncProductToCloud(p: LocalProductEntity): Result<Unit> =
        syncMutex.withLock { syncProductToCloudLocked(p) }

    private suspend fun syncProductToCloudLocked(p: LocalProductEntity): Result<Unit> {
        val path = "users/${p.userId}/products/${p.id}"
        return try {
            val uid = requireUid()
            check(uid == p.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("products").document(p.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to p.name.take(80),
                        "category" to p.category.take(60),
                        "sellPriceIdr" to p.sellPriceIdr,
                        "costPriceIdr" to p.costPriceIdr,
                        "stockCount" to p.stockCount,
                        "active" to p.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to p.name.take(80),
                        "category" to p.category.take(60),
                        "sellPriceIdr" to p.sellPriceIdr,
                        "costPriceIdr" to p.costPriceIdr,
                        "stockCount" to p.stockCount,
                        "active" to p.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markProductSynced(p.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncTransactionToCloud(tx: LocalTransactionEntity): Result<Unit> =
        syncMutex.withLock { syncTransactionToCloudLocked(tx) }

    private suspend fun syncTransactionToCloudLocked(tx: LocalTransactionEntity): Result<Unit> {
        val path = "users/${tx.userId}/transactions/${tx.id}"
        return try {
            val uid = requireUid()
            check(uid == tx.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(tx.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "customerName" to tx.customerName.take(80),
                        "type" to tx.type,
                        "planTier" to tx.planTier,
                        "paymentMethod" to tx.paymentMethod,
                        "amountIdr" to tx.amountIdr,
                        "status" to tx.status,
                        "encryptedNote" to tx.encryptedNote.take(2048),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (existing.getString("status") != "BERHASIL") {
                docRef.update(
                    mapOf(
                        "status" to tx.status,
                        "paymentMethod" to tx.paymentMethod,
                        "encryptedNote" to tx.encryptedNote.take(2048),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markTransactionSynced(tx.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncCampaignToCloud(c: LocalAdCampaignEntity): Result<Unit> =
        syncMutex.withLock { syncCampaignToCloudLocked(c) }

    private suspend fun syncCampaignToCloudLocked(c: LocalAdCampaignEntity): Result<Unit> {
        val path = "users/${c.userId}/ad_campaigns/${c.id}"
        return try {
            val uid = requireUid()
            check(uid == c.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("ad_campaigns").document(c.id)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to c.name.take(80),
                        "segment" to c.segment.take(60),
                        "impressions" to c.impressions,
                        "clicks" to c.clicks,
                        "conversions" to c.conversions,
                        "revenueIdr" to c.revenueIdr,
                        "active" to c.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to c.name.take(80),
                        "segment" to c.segment.take(60),
                        "impressions" to c.impressions,
                        "clicks" to c.clicks,
                        "conversions" to c.conversions,
                        "revenueIdr" to c.revenueIdr,
                        "active" to c.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markAdCampaignSynced(c.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncAnalyticsEventToCloud(evt: LocalAnalyticsEventEntity): Result<Unit> =
        syncMutex.withLock { syncAnalyticsEventToCloudLocked(evt) }

    private suspend fun syncAnalyticsEventToCloudLocked(evt: LocalAnalyticsEventEntity): Result<Unit> {
        if (dao.isAnalyticsEventSynced(evt.id) == true) return Result.success(Unit)
        val path = "users/${evt.userId}/analytics_events/${evt.id}"
        return try {
            val uid = requireUid()
            check(uid == evt.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("analytics_events").document(evt.id)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "eventName" to evt.eventName.take(64),
                        "funnelStage" to evt.funnelStage,
                        "screenName" to evt.screenName.take(64),
                        "durationMs" to evt.durationMs,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markAnalyticsEventSynced(evt.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncSupportMessageToCloud(msg: LocalSupportMessageEntity): Result<Unit> =
        syncMutex.withLock { syncSupportMessageToCloudLocked(msg) }

    private suspend fun syncSupportMessageToCloudLocked(msg: LocalSupportMessageEntity): Result<Unit> {
        if (dao.isSupportMessageSynced(msg.id) == true) return Result.success(Unit)
        val path = "users/${msg.userId}/support_messages/${msg.id}"
        return try {
            val uid = requireUid()
            check(uid == msg.userId) { "Refusing cross-user sync" }
            val docRef = db.collection("users").document(uid)
                .collection("support_messages").document(msg.id)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "sender" to msg.sender,
                        "channel" to msg.channel,
                        "encryptedBody" to msg.encryptedBody.take(4096),
                        "previewText" to msg.previewText.take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            dao.markSupportMessageSynced(msg.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
