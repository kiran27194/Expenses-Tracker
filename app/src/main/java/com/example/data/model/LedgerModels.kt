package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountType(val label: String) {
    BANK("Bank"),
    CASH("Cash"),
    UPI_WALLET("UPI / Wallet"),
    CREDIT_CARD("Credit Card"),
    SAVINGS("Savings"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class TransactionType(val label: String) {
    INWARD("Inward"),
    OUTWARD("Outward");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: OUTWARD
    }
}

enum class ProofKind(val label: String) {
    PAYMENT("Payment Proof"),
    PURCHASE("Purchase Proof");

    companion object {
        fun fromRaw(raw: String?): ProofKind =
            entries.firstOrNull { it.name == raw } ?: PAYMENT
    }
}

enum class CategoryDirectionScope(val label: String) {
    INWARD("Inward"),
    OUTWARD("Outward"),
    BOTH("Both");

    companion object {
        fun fromRaw(raw: String?): CategoryDirectionScope =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

@Keep
@IgnoreExtraProperties
data class Account(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accountType: String = AccountType.BANK.name,
    val openingBalance: Double = 0.0,
    val currencySymbol: String = "₹",
    val colorHex: String = "#0F4C5C",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AccountType
        get() = AccountType.fromRaw(accountType)
}

@Keep
@IgnoreExtraProperties
data class LedgerCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val directionScope: String = CategoryDirectionScope.BOTH.name,
    val colorHex: String = "#0F4C5C",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val scopeEnum: CategoryDirectionScope
        get() = CategoryDirectionScope.fromRaw(directionScope)
}

@Keep
@IgnoreExtraProperties
data class LedgerTag(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#0D7A5F",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val accountName: String = "",
    val type: String = TransactionType.OUTWARD.name,
    val amount: Double = 0.0,
    val title: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    val notes: String? = null,
    val paymentMethod: String? = null,
    val counterparty: String? = null,
    val transactionEpochMs: Long = 0L,
    val yearMonth: String = "",
    val hasPaymentProof: Boolean = false,
    val hasPurchaseProof: Boolean = false,
    val paymentProofId: String? = null,
    val purchaseProofId: String? = null,
    val paymentProofName: String? = null,
    val purchaseProofName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: TransactionType
        get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class TransactionProof(
    @DocumentId val id: String = "",
    val userId: String = "",
    val transactionId: String = "",
    val proofKind: String = ProofKind.PAYMENT.name,
    val fileName: String = "",
    val mimeType: String = "image/jpeg",
    val imageBase64: String = "",
    val byteSize: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val kindEnum: ProofKind
        get() = ProofKind.fromRaw(proofKind)
}

data class AccountWithSummary(
    val account: Account,
    val totalInward: Double,
    val totalOutward: Double,
    val currentBalance: Double,
    val transactionCount: Int
)

data class DailyTransactionGroup(
    val dateKey: String,
    val displayHeader: String,
    val dayEpochMs: Long,
    val transactions: List<LedgerTransaction>,
    val inwardTotal: Double,
    val outwardTotal: Double
) {
    val netTotal: Double get() = inwardTotal - outwardTotal
}

data class DailyFlowBar(
    val dayOfMonth: Int,
    val inward: Double,
    val outward: Double
)

data class MonthlyTrendPoint(
    val yearMonth: String,
    val shortLabel: String,
    val inward: Double,
    val outward: Double
)

data class CategoryReportRow(
    val category: String,
    val type: TransactionType,
    val totalAmount: Double,
    val count: Int,
    val shareFraction: Float,
    val colorHex: String
)

data class TagReportRow(
    val tag: String,
    val inwardTotal: Double,
    val outwardTotal: Double,
    val count: Int
)

data class AccountReportRow(
    val accountId: String,
    val accountName: String,
    val currencySymbol: String,
    val colorHex: String,
    val inwardTotal: Double,
    val outwardTotal: Double,
    val transactionCount: Int
) {
    val netFlow: Double get() = inwardTotal - outwardTotal
}

data class AccountTrendSeries(
    val accountId: String,
    val accountName: String,
    val colorHex: String,
    val currencySymbol: String,
    val points: List<Double>,
    val startBalance: Double,
    val endBalance: Double
)

data class AccountBalanceTrends(
    val xLabels: List<String>,
    val series: List<AccountTrendSeries>
)

data class MonthlyReportSummary(
    val yearMonth: String,
    val displayMonth: String,
    val currencySymbol: String,
    val totalInward: Double,
    val totalOutward: Double,
    val transactionCount: Int,
    val inwardCount: Int,
    val outwardCount: Int,
    val paymentProofCount: Int,
    val purchaseProofCount: Int,
    val bothProofsCount: Int,
    val dailyBars: List<DailyFlowBar>,
    val monthlyTrend6M: List<MonthlyTrendPoint>,
    val outwardCategories: List<CategoryReportRow>,
    val inwardCategories: List<CategoryReportRow>,
    val tagBreakdown: List<TagReportRow>,
    val accountBreakdown: List<AccountReportRow>,
    val accountTrends1M: AccountBalanceTrends,
    val accountTrends6M: AccountBalanceTrends,
    val transactions: List<LedgerTransaction>
) {
    val netFlow: Double get() = totalInward - totalOutward
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
