package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.CategoryDirectionScope
import com.example.data.model.LedgerCategory
import com.example.data.model.LedgerTag
import com.example.data.model.LedgerTransaction
import com.example.data.model.ProofKind
import com.example.data.model.TransactionProof
import com.example.data.model.TransactionType
import com.example.util.EncodedProof
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun accountsCollection(uid: String) =
        db.collection("users").document(uid).collection("accounts")

    private fun categoriesCollection(uid: String) =
        db.collection("users").document(uid).collection("categories")

    private fun tagsCollection(uid: String) =
        db.collection("users").document(uid).collection("tags")

    private fun transactionsCollection(uid: String) =
        db.collection("users").document(uid).collection("transactions")

    private fun proofsCollection(uid: String) =
        db.collection("users").document(uid).collection("proofs")

    fun observeAccounts(userId: String): Flow<List<Account>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/accounts"
        emitAll(
            accountsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Account::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCategories(userId: String): Flow<List<LedgerCategory>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/categories"
        emitAll(
            categoriesCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTags(userId: String): Flow<List<LedgerTag>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/tags"
        emitAll(
            tagsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTag::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/transactions"
        emitAll(
            transactionsCollection(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.transactionEpochMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProofsForTransaction(userId: String, transactionId: String): Flow<List<TransactionProof>> = flow {
        if (userId.isBlank() || transactionId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/proofs"
        emitAll(
            proofsCollection(userId)
                .whereEqualTo("transactionId", transactionId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TransactionProof::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCategory(
        name: String,
        directionScope: CategoryDirectionScope,
        colorHex: String
    ): Result<String> {
        val cleanName = name.trim()
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0F4C5C"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            require(cleanName.length in 1..40) { "Category name must be between 1 and 40 characters." }
            val uid = requireUserId()
            val docRef = categoriesCollection(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "directionScope" to directionScope.name,
                    "colorHex" to cleanColor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCategory(
        categoryId: String,
        name: String,
        directionScope: CategoryDirectionScope,
        colorHex: String
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0F4C5C"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            require(categoryId.isNotBlank()) { "Category ID cannot be blank." }
            require(cleanName.length in 1..40) { "Category name must be between 1 and 40 characters." }
            val uid = requireUserId()
            val docRef = categoriesCollection(uid).document(categoryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "directionScope" to directionScope.name,
                    "colorHex" to cleanColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            require(categoryId.isNotBlank()) { "Category ID cannot be blank." }
            val uid = requireUserId()
            val docRef = categoriesCollection(uid).document(categoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createTag(
        name: String,
        colorHex: String
    ): Result<String> {
        val cleanName = name.trim()
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0D7A5F"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tags"
        return try {
            require(cleanName.length in 1..30) { "Tag name must be between 1 and 30 characters." }
            val uid = requireUserId()
            val docRef = tagsCollection(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "colorHex" to cleanColor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTag(
        tagId: String,
        name: String,
        colorHex: String
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0D7A5F"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tags/$tagId"
        return try {
            require(tagId.isNotBlank()) { "Tag ID cannot be blank." }
            require(cleanName.length in 1..30) { "Tag name must be between 1 and 30 characters." }
            val uid = requireUserId()
            val docRef = tagsCollection(uid).document(tagId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "colorHex" to cleanColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTag(tagId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tags/$tagId"
        return try {
            require(tagId.isNotBlank()) { "Tag ID cannot be blank." }
            val uid = requireUserId()
            val docRef = tagsCollection(uid).document(tagId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createAccount(
        name: String,
        accountType: AccountType,
        openingBalance: Double,
        currencySymbol: String,
        colorHex: String
    ): Result<String> {
        val cleanName = name.trim()
        val cleanCurrency = currencySymbol.trim().ifBlank { "₹" }.take(5)
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0F4C5C"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts"

        return try {
            require(cleanName.length in 1..50) { "Account name must be between 1 and 50 characters." }
            require(openingBalance in -1_000_000_000.0..1_000_000_000.0) { "Opening balance is out of bounds." }
            val uid = requireUserId()
            val docRef = accountsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "accountType" to accountType.name,
                "openingBalance" to openingBalance,
                "currencySymbol" to cleanCurrency,
                "colorHex" to cleanColor,
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAccount(
        accountId: String,
        name: String,
        accountType: AccountType,
        openingBalance: Double,
        currencySymbol: String,
        colorHex: String,
        archived: Boolean
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanCurrency = currencySymbol.trim().ifBlank { "₹" }.take(5)
        val cleanColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#0F4C5C"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts/$accountId"

        return try {
            require(accountId.isNotBlank()) { "Account ID cannot be blank." }
            require(cleanName.length in 1..50) { "Account name must be between 1 and 50 characters." }
            require(openingBalance in -1_000_000_000.0..1_000_000_000.0) { "Opening balance is out of bounds." }
            val uid = requireUserId()
            val docRef = accountsCollection(uid).document(accountId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "accountType" to accountType.name,
                    "openingBalance" to openingBalance,
                    "currencySymbol" to cleanCurrency,
                    "colorHex" to cleanColor,
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(accountId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/accounts/$accountId"
        return try {
            require(accountId.isNotBlank()) { "Account ID cannot be blank." }
            val uid = requireUserId()
            val docRef = accountsCollection(uid).document(accountId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createTransactionWithProofs(
        account: Account,
        type: TransactionType,
        amount: Double,
        title: String,
        category: String,
        tags: List<String>,
        notes: String?,
        paymentMethod: String?,
        counterparty: String?,
        transactionEpochMs: Long,
        paymentProof: EncodedProof?,
        purchaseProof: EncodedProof?
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim()
        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.map { it.take(30) }.distinct().take(10)
        val cleanAccountName = account.name.trim().take(50)
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
        val cleanMethod = paymentMethod?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
        val cleanCounterparty = counterparty?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
        val yearMonth = Formatters.yearMonthFromEpoch(transactionEpochMs)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"

        return try {
            require(account.id.isNotBlank()) { "Please select an account." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be greater than zero." }
            require(cleanTitle.length in 1..100) { "Title must be between 1 and 100 characters." }
            require(cleanCategory.length in 1..40) { "Category must be between 1 and 40 characters." }
            require(transactionEpochMs > 0L) { "Invalid transaction date." }

            val uid = requireUserId()
            val txRef = transactionsCollection(uid).document()
            docPath = txRef.path

            val batch = db.batch()

            var paymentProofId: String? = null
            var purchaseProofId: String? = null

            if (paymentProof != null) {
                require(paymentProof.imageBase64.length in 1..450_000) { "Payment proof image exceeds size limit." }
                val payRef = proofsCollection(uid).document()
                paymentProofId = payRef.id
                batch.set(
                    payRef,
                    mapOf(
                        "userId" to uid,
                        "transactionId" to txRef.id,
                        "proofKind" to ProofKind.PAYMENT.name,
                        "fileName" to paymentProof.fileName.take(120),
                        "mimeType" to paymentProof.mimeType.take(60),
                        "imageBase64" to paymentProof.imageBase64,
                        "byteSize" to paymentProof.byteSize,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (purchaseProof != null) {
                require(purchaseProof.imageBase64.length in 1..450_000) { "Purchase proof image exceeds size limit." }
                val purRef = proofsCollection(uid).document()
                purchaseProofId = purRef.id
                batch.set(
                    purRef,
                    mapOf(
                        "userId" to uid,
                        "transactionId" to txRef.id,
                        "proofKind" to ProofKind.PURCHASE.name,
                        "fileName" to purchaseProof.fileName.take(120),
                        "mimeType" to purchaseProof.mimeType.take(60),
                        "imageBase64" to purchaseProof.imageBase64,
                        "byteSize" to purchaseProof.byteSize,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val txPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "accountId" to account.id,
                "accountName" to cleanAccountName,
                "type" to type.name,
                "amount" to amount,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "tags" to cleanTags,
                "notes" to cleanNotes,
                "paymentMethod" to cleanMethod,
                "counterparty" to cleanCounterparty,
                "transactionEpochMs" to transactionEpochMs,
                "yearMonth" to yearMonth,
                "hasPaymentProof" to (paymentProof != null),
                "hasPurchaseProof" to (purchaseProof != null),
                "paymentProofId" to paymentProofId,
                "purchaseProofId" to purchaseProofId,
                "paymentProofName" to paymentProof?.fileName?.take(120),
                "purchaseProofName" to purchaseProof?.fileName?.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(txRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransactionDetails(
        transactionId: String,
        account: Account,
        type: TransactionType,
        amount: Double,
        title: String,
        category: String,
        tags: List<String>,
        notes: String?,
        paymentMethod: String?,
        counterparty: String?,
        transactionEpochMs: Long
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim()
        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.map { it.take(30) }.distinct().take(10)
        val cleanAccountName = account.name.trim().take(50)
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
        val cleanMethod = paymentMethod?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
        val cleanCounterparty = counterparty?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
        val yearMonth = Formatters.yearMonthFromEpoch(transactionEpochMs)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"

        return try {
            require(transactionId.isNotBlank()) { "Transaction ID cannot be blank." }
            require(account.id.isNotBlank()) { "Please select an account." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be greater than zero." }
            require(cleanTitle.length in 1..100) { "Title must be between 1 and 100 characters." }
            require(cleanCategory.length in 1..40) { "Category must be between 1 and 40 characters." }

            val uid = requireUserId()
            val txRef = transactionsCollection(uid).document(transactionId)
            docPath = txRef.path

            val updatePayload = mapOf<String, Any>(
                "accountId" to account.id,
                "accountName" to cleanAccountName,
                "type" to type.name,
                "amount" to amount,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "tags" to cleanTags,
                "notes" to (cleanNotes ?: FieldValue.delete()),
                "paymentMethod" to (cleanMethod ?: FieldValue.delete()),
                "counterparty" to (cleanCounterparty ?: FieldValue.delete()),
                "transactionEpochMs" to transactionEpochMs,
                "yearMonth" to yearMonth,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            txRef.update(updatePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadOrReplaceProof(
        transaction: LedgerTransaction,
        proofKind: ProofKind,
        encodedProof: EncodedProof
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/proofs"
        return try {
            require(transaction.id.isNotBlank()) { "Transaction ID cannot be blank." }
            require(encodedProof.imageBase64.length in 1..450_000) { "Proof image exceeds size limit." }
            val uid = requireUserId()
            val txRef = transactionsCollection(uid).document(transaction.id)

            val existingProofId = when (proofKind) {
                ProofKind.PAYMENT -> transaction.paymentProofId
                ProofKind.PURCHASE -> transaction.purchaseProofId
            }

            val batch = db.batch()
            val proofRef = if (!existingProofId.isNullOrBlank()) {
                proofsCollection(uid).document(existingProofId)
            } else {
                proofsCollection(uid).document()
            }
            docPath = proofRef.path

            if (!existingProofId.isNullOrBlank()) {
                batch.update(
                    proofRef,
                    mapOf(
                        "fileName" to encodedProof.fileName.take(120),
                        "mimeType" to encodedProof.mimeType.take(60),
                        "imageBase64" to encodedProof.imageBase64,
                        "byteSize" to encodedProof.byteSize,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    proofRef,
                    mapOf(
                        "userId" to uid,
                        "transactionId" to transaction.id,
                        "proofKind" to proofKind.name,
                        "fileName" to encodedProof.fileName.take(120),
                        "mimeType" to encodedProof.mimeType.take(60),
                        "imageBase64" to encodedProof.imageBase64,
                        "byteSize" to encodedProof.byteSize,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val txUpdate = when (proofKind) {
                ProofKind.PAYMENT -> mapOf(
                    "hasPaymentProof" to true,
                    "paymentProofId" to proofRef.id,
                    "paymentProofName" to encodedProof.fileName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ProofKind.PURCHASE -> mapOf(
                    "hasPurchaseProof" to true,
                    "purchaseProofId" to proofRef.id,
                    "purchaseProofName" to encodedProof.fileName.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            batch.update(txRef, txUpdate)
            batch.commit().await()
            Result.success(proofRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeProof(
        transaction: LedgerTransaction,
        proofKind: ProofKind
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/${transaction.id}"
        return try {
            require(transaction.id.isNotBlank()) { "Transaction ID cannot be blank." }
            val uid = requireUserId()
            val txRef = transactionsCollection(uid).document(transaction.id)
            docPath = txRef.path

            val proofId = when (proofKind) {
                ProofKind.PAYMENT -> transaction.paymentProofId
                ProofKind.PURCHASE -> transaction.purchaseProofId
            }

            val batch = db.batch()
            if (!proofId.isNullOrBlank()) {
                batch.delete(proofsCollection(uid).document(proofId))
            }

            val txUpdate = when (proofKind) {
                ProofKind.PAYMENT -> mapOf(
                    "hasPaymentProof" to false,
                    "paymentProofId" to FieldValue.delete(),
                    "paymentProofName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ProofKind.PURCHASE -> mapOf(
                    "hasPurchaseProof" to false,
                    "purchaseProofId" to FieldValue.delete(),
                    "purchaseProofName" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            batch.update(txRef, txUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transaction: LedgerTransaction): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/${transaction.id}"
        return try {
            require(transaction.id.isNotBlank()) { "Transaction ID cannot be blank." }
            val uid = requireUserId()
            val txRef = transactionsCollection(uid).document(transaction.id)
            docPath = txRef.path
            val batch = db.batch()
            batch.delete(txRef)
            transaction.paymentProofId?.takeIf { it.isNotBlank() }?.let { id ->
                batch.delete(proofsCollection(uid).document(id))
            }
            transaction.purchaseProofId?.takeIf { it.isNotBlank() }?.let { id ->
                batch.delete(proofsCollection(uid).document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
