package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LedgerRepository
import com.example.data.model.Account
import com.example.data.model.AccountBalanceTrends
import com.example.data.model.AccountReportRow
import com.example.data.model.AccountTrendSeries
import com.example.data.model.AccountType
import com.example.data.model.AccountWithSummary
import com.example.data.model.CategoryDirectionScope
import com.example.data.model.CategoryReportRow
import com.example.data.model.DailyFlowBar
import com.example.data.model.DailyTransactionGroup
import com.example.data.model.LedgerCategory
import com.example.data.model.LedgerTag
import com.example.data.model.LedgerTransaction
import com.example.data.model.MonthlyReportSummary
import com.example.data.model.MonthlyTrendPoint
import com.example.data.model.ProofKind
import com.example.data.model.TagReportRow
import com.example.data.model.TransactionProof
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.util.EncodedProof
import com.example.util.Formatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DirectionFilter(val label: String) {
    ALL("All"),
    INWARD("Inward"),
    OUTWARD("Outward")
}

enum class DateRangeFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    THIS_WEEK("7 Days"),
    THIS_MONTH("This Month")
}

private val ChartCategoryPalette = listOf(
    "#0F4C5C",
    "#C83E2B",
    "#0D7A5F",
    "#D97706",
    "#2A6F97",
    "#7C3AED",
    "#BE185D",
    "#0E7490"
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val currentUserId: String
) : ViewModel() {

    val defaultInwardCategories = listOf(
        "Salary", "Client Payment", "Sales", "Refund", "Interest", "Capital", "Other"
    )
    val defaultOutwardCategories = listOf(
        "Food", "Rent", "Supplies", "Vendor Bill", "Utilities", "Travel", "Equipment", "Other"
    )
    val defaultQuickTags = listOf(
        "Reimbursable", "Tax-Deductible", "Recurring", "Urgent", "Business", "Personal"
    )

    val accountsState: StateFlow<UiState<List<Account>>> =
        repository.observeAccounts(currentUserId)
            .map<List<Account>, UiState<List<Account>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing accounts", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load accounts"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val categoriesState: StateFlow<UiState<List<LedgerCategory>>> =
        repository.observeCategories(currentUserId)
            .map<List<LedgerCategory>, UiState<List<LedgerCategory>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing categories", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load categories"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val tagsState: StateFlow<UiState<List<LedgerTag>>> =
        repository.observeTags(currentUserId)
            .map<List<LedgerTag>, UiState<List<LedgerTag>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing tags", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load tags"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load transactions"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    val selectedAccountId: StateFlow<String?> = _selectedAccountId.asStateFlow()

    private val _directionFilter = MutableStateFlow(DirectionFilter.ALL)
    val directionFilter: StateFlow<DirectionFilter> = _directionFilter.asStateFlow()

    private val _dateRangeFilter = MutableStateFlow(DateRangeFilter.ALL)
    val dateRangeFilter: StateFlow<DateRangeFilter> = _dateRangeFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _selectedTagFilter = MutableStateFlow<String?>(null)
    val selectedTagFilter: StateFlow<String?> = _selectedTagFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedReportYearMonth = MutableStateFlow(
        Formatters.yearMonthFromEpoch(System.currentTimeMillis())
    )
    val selectedReportYearMonth: StateFlow<String> = _selectedReportYearMonth.asStateFlow()

    private val _selectedReportAccountId = MutableStateFlow<String?>(null)
    val selectedReportAccountId: StateFlow<String?> = _selectedReportAccountId.asStateFlow()

    private val _selectedReportTagFilter = MutableStateFlow<String?>(null)
    val selectedReportTagFilter: StateFlow<String?> = _selectedReportTagFilter.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val customCategories: StateFlow<List<LedgerCategory>> = categoriesState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val customTags: StateFlow<List<LedgerTag>> = tagsState
        .map { (it as? UiState.Success)?.data ?: emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val allAvailableCategories: StateFlow<List<String>> = combine(
        customCategories,
        transactionsState
    ) { custom, txState ->
        val txCats = (txState as? UiState.Success)?.data?.map { it.category } ?: emptyList()
        (defaultOutwardCategories + defaultInwardCategories + custom.map { it.name } + txCats)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        (defaultOutwardCategories + defaultInwardCategories).distinct().sorted()
    )

    val allAvailableTags: StateFlow<List<String>> = combine(
        customTags,
        transactionsState
    ) { custom, txState ->
        val txTags = (txState as? UiState.Success)?.data?.flatMap { it.tags } ?: emptyList()
        (custom.map { it.name } + txTags + defaultQuickTags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        defaultQuickTags.sorted()
    )

    val accountsWithSummary: StateFlow<List<AccountWithSummary>> = combine(
        accountsState,
        transactionsState
    ) { accState, txState ->
        val accounts = (accState as? UiState.Success)?.data ?: emptyList()
        val transactions = (txState as? UiState.Success)?.data ?: emptyList()
        val txByAccount = transactions.groupBy { it.accountId }
        accounts.map { account ->
            val list = txByAccount[account.id].orEmpty()
            val inward = list.filter { it.typeEnum == TransactionType.INWARD }.sumOf { it.amount }
            val outward = list.filter { it.typeEnum == TransactionType.OUTWARD }.sumOf { it.amount }
            AccountWithSummary(
                account = account,
                totalInward = inward,
                totalOutward = outward,
                currentBalance = account.openingBalance + inward - outward,
                transactionCount = list.size
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    private val ledgerFiltersFlow = combine(
        _selectedAccountId,
        _directionFilter,
        _dateRangeFilter,
        _selectedCategoryFilter,
        _selectedTagFilter
    ) { accountId, direction, dateRange, category, tag ->
        LedgerFilterSpec(accountId, direction, dateRange, category, tag)
    }

    val filteredTransactions: StateFlow<List<LedgerTransaction>> = combine(
        transactionsState,
        ledgerFiltersFlow,
        _searchQuery
    ) { txState, filters, query ->
        val all = (txState as? UiState.Success)?.data ?: emptyList()
        val nowMs = System.currentTimeMillis()
        val todayKey = Formatters.dayKeyFromEpoch(nowMs)
        val currentMonth = Formatters.yearMonthFromEpoch(nowMs)
        val sevenDaysAgo = Formatters.startOfDayEpoch(nowMs) - 6L * 86_400_000L
        val trimmedQuery = query.trim().lowercase()

        all.filter { tx ->
            val matchesAccount = filters.accountId == null || tx.accountId == filters.accountId
            val matchesDirection = when (filters.direction) {
                DirectionFilter.ALL -> true
                DirectionFilter.INWARD -> tx.typeEnum == TransactionType.INWARD
                DirectionFilter.OUTWARD -> tx.typeEnum == TransactionType.OUTWARD
            }
            val matchesDate = when (filters.dateRange) {
                DateRangeFilter.ALL -> true
                DateRangeFilter.TODAY -> Formatters.dayKeyFromEpoch(tx.transactionEpochMs) == todayKey
                DateRangeFilter.THIS_WEEK -> tx.transactionEpochMs >= sevenDaysAgo
                DateRangeFilter.THIS_MONTH -> tx.yearMonth == currentMonth
            }
            val matchesCategory = filters.category == null ||
                tx.category.equals(filters.category, ignoreCase = true)
            val matchesTag = filters.tag == null ||
                tx.tags.any { it.equals(filters.tag, ignoreCase = true) }
            val matchesQuery = trimmedQuery.isEmpty() ||
                tx.title.lowercase().contains(trimmedQuery) ||
                tx.category.lowercase().contains(trimmedQuery) ||
                tx.accountName.lowercase().contains(trimmedQuery) ||
                tx.tags.any { it.lowercase().contains(trimmedQuery) } ||
                (tx.counterparty?.lowercase()?.contains(trimmedQuery) == true) ||
                (tx.notes?.lowercase()?.contains(trimmedQuery) == true)

            matchesAccount && matchesDirection && matchesDate && matchesCategory && matchesTag && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val dailyGroups: StateFlow<List<DailyTransactionGroup>> = filteredTransactions
        .map { list ->
            list.groupBy { Formatters.dayKeyFromEpoch(it.transactionEpochMs) }
                .entries
                .sortedByDescending { it.key }
                .map { (dayKey, dayList) ->
                    val sortedDayList = dayList.sortedByDescending { it.transactionEpochMs }
                    val repEpoch = sortedDayList.first().transactionEpochMs
                    val inward = sortedDayList
                        .filter { it.typeEnum == TransactionType.INWARD }
                        .sumOf { it.amount }
                    val outward = sortedDayList
                        .filter { it.typeEnum == TransactionType.OUTWARD }
                        .sumOf { it.amount }
                    DailyTransactionGroup(
                        dateKey = dayKey,
                        displayHeader = Formatters.formatDayHeader(repEpoch),
                        dayEpochMs = repEpoch,
                        transactions = sortedDayList,
                        inwardTotal = inward,
                        outwardTotal = outward
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val reportInputsFlow = combine(
        _selectedReportYearMonth,
        _selectedReportAccountId,
        _selectedReportTagFilter,
        customCategories
    ) { yearMonth, reportAccountId, reportTag, categories ->
        ReportInputSpec(yearMonth, reportAccountId, reportTag, categories)
    }

    val monthlyReport: StateFlow<MonthlyReportSummary> = combine(
        accountsState,
        transactionsState,
        reportInputsFlow
    ) { accState, txState, input ->
        val accounts = (accState as? UiState.Success)?.data ?: emptyList()
        val allTransactions = (txState as? UiState.Success)?.data ?: emptyList()
        val yearMonth = input.yearMonth
        val reportAccountId = input.accountId
        val reportTag = input.tag

        val scopedTransactions = allTransactions
            .filter { reportAccountId == null || it.accountId == reportAccountId }
            .filter { reportTag == null || it.tags.any { t -> t.equals(reportTag, ignoreCase = true) } }

        val monthTx = scopedTransactions
            .filter { it.yearMonth == yearMonth }
            .sortedByDescending { it.transactionEpochMs }

        val currencySymbol = accounts
            .firstOrNull { reportAccountId == null || it.id == reportAccountId }
            ?.currencySymbol ?: "₹"

        val inwardTx = monthTx.filter { it.typeEnum == TransactionType.INWARD }
        val outwardTx = monthTx.filter { it.typeEnum == TransactionType.OUTWARD }
        val totalInward = inwardTx.sumOf { it.amount }
        val totalOutward = outwardTx.sumOf { it.amount }

        val daysCount = Formatters.daysInYearMonth(yearMonth)
        val byDay = monthTx.groupBy { Formatters.dayOfMonthFromEpoch(it.transactionEpochMs) }
        val dailyBars = (1..daysCount).map { day ->
            val dayItems = byDay[day].orEmpty()
            DailyFlowBar(
                dayOfMonth = day,
                inward = dayItems.filter { it.typeEnum == TransactionType.INWARD }.sumOf { it.amount },
                outward = dayItems.filter { it.typeEnum == TransactionType.OUTWARD }.sumOf { it.amount }
            )
        }

        // 6-Month Income vs Expenses Trend
        val months6 = Formatters.recentYearMonths(yearMonth, 6)
        val byMonth = scopedTransactions.groupBy { it.yearMonth }
        val monthlyTrend6M = months6.map { ym ->
            val items = byMonth[ym].orEmpty()
            MonthlyTrendPoint(
                yearMonth = ym,
                shortLabel = Formatters.formatShortMonthLabel(ym),
                inward = items.filter { it.typeEnum == TransactionType.INWARD }.sumOf { it.amount },
                outward = items.filter { it.typeEnum == TransactionType.OUTWARD }.sumOf { it.amount }
            )
        }

        val customColorByName = input.categories.associate { it.name.lowercase() to it.colorHex }

        val outwardCats = outwardTx.groupBy { it.category.ifBlank { "Uncategorized" } }
            .entries
            .sortedByDescending { it.value.sumOf { tx -> tx.amount } }
            .mapIndexed { idx, (cat, list) ->
                val sum = list.sumOf { it.amount }
                val color = customColorByName[cat.lowercase()]
                    ?: ChartCategoryPalette[idx % ChartCategoryPalette.size]
                CategoryReportRow(
                    category = cat,
                    type = TransactionType.OUTWARD,
                    totalAmount = sum,
                    count = list.size,
                    shareFraction = if (totalOutward > 0.0) (sum / totalOutward).toFloat() else 0f,
                    colorHex = color
                )
            }

        val inwardCats = inwardTx.groupBy { it.category.ifBlank { "Uncategorized" } }
            .entries
            .sortedByDescending { it.value.sumOf { tx -> tx.amount } }
            .mapIndexed { idx, (cat, list) ->
                val sum = list.sumOf { it.amount }
                val color = customColorByName[cat.lowercase()]
                    ?: ChartCategoryPalette[(idx + 2) % ChartCategoryPalette.size]
                CategoryReportRow(
                    category = cat,
                    type = TransactionType.INWARD,
                    totalAmount = sum,
                    count = list.size,
                    shareFraction = if (totalInward > 0.0) (sum / totalInward).toFloat() else 0f,
                    colorHex = color
                )
            }

        // Tag Breakdown for selected month
        val tagAccumulator = linkedMapOf<String, Triple<Double, Double, Int>>()
        monthTx.forEach { tx ->
            tx.tags.forEach { tag ->
                val cur = tagAccumulator[tag] ?: Triple(0.0, 0.0, 0)
                val nextIn = cur.first + if (tx.typeEnum == TransactionType.INWARD) tx.amount else 0.0
                val nextOut = cur.second + if (tx.typeEnum == TransactionType.OUTWARD) tx.amount else 0.0
                tagAccumulator[tag] = Triple(nextIn, nextOut, cur.third + 1)
            }
        }
        val tagBreakdown = tagAccumulator.entries.map { (tag, stats) ->
            TagReportRow(
                tag = tag,
                inwardTotal = stats.first,
                outwardTotal = stats.second,
                count = stats.third
            )
        }.sortedByDescending { it.inwardTotal + it.outwardTotal }

        val accountMap = accounts.associateBy { it.id }
        val accountBreakdown = monthTx.groupBy { it.accountId }
            .entries
            .map { (accId, list) ->
                val acc = accountMap[accId]
                AccountReportRow(
                    accountId = accId,
                    accountName = acc?.name ?: list.firstOrNull()?.accountName ?: "Account",
                    currencySymbol = acc?.currencySymbol ?: currencySymbol,
                    colorHex = acc?.colorHex ?: "#0F4C5C",
                    inwardTotal = list.filter { it.typeEnum == TransactionType.INWARD }.sumOf { it.amount },
                    outwardTotal = list.filter { it.typeEnum == TransactionType.OUTWARD }.sumOf { it.amount },
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.inwardTotal + it.outwardTotal }

        // Multi-Account Balance Trends Over Time (1M daily & 6M monthly)
        val trendAccounts = accounts
            .filter { !it.archived }
            .filter { reportAccountId == null || it.id == reportAccountId }

        val accountTrends1M = computeDailyAccountBalanceTrends(
            accounts = trendAccounts,
            allTransactions = allTransactions,
            yearMonth = yearMonth,
            daysCount = daysCount
        )
        val accountTrends6M = computeSixMonthAccountBalanceTrends(
            accounts = trendAccounts,
            allTransactions = allTransactions,
            months = months6
        )

        MonthlyReportSummary(
            yearMonth = yearMonth,
            displayMonth = Formatters.formatMonthTitle(yearMonth),
            currencySymbol = currencySymbol,
            totalInward = totalInward,
            totalOutward = totalOutward,
            transactionCount = monthTx.size,
            inwardCount = inwardTx.size,
            outwardCount = outwardTx.size,
            paymentProofCount = monthTx.count { it.hasPaymentProof },
            purchaseProofCount = monthTx.count { it.hasPurchaseProof },
            bothProofsCount = monthTx.count { it.hasPaymentProof && it.hasPurchaseProof },
            dailyBars = dailyBars,
            monthlyTrend6M = monthlyTrend6M,
            outwardCategories = outwardCats,
            inwardCategories = inwardCats,
            tagBreakdown = tagBreakdown,
            accountBreakdown = accountBreakdown,
            accountTrends1M = accountTrends1M,
            accountTrends6M = accountTrends6M,
            transactions = monthTx
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyMonthlyReport(Formatters.yearMonthFromEpoch(System.currentTimeMillis()))
    )

    private fun computeDailyAccountBalanceTrends(
        accounts: List<Account>,
        allTransactions: List<LedgerTransaction>,
        yearMonth: String,
        daysCount: Int
    ): AccountBalanceTrends {
        val txByAccount = allTransactions.groupBy { it.accountId }
        val series = accounts.map { acc ->
            val accTx = txByAccount[acc.id].orEmpty()
            var running = acc.openingBalance + accTx
                .filter { it.yearMonth < yearMonth }
                .sumOf { if (it.typeEnum == TransactionType.INWARD) it.amount else -it.amount }
            val startBal = running
            val monthByDay = accTx
                .filter { it.yearMonth == yearMonth }
                .groupBy { Formatters.dayOfMonthFromEpoch(it.transactionEpochMs) }
            val points = (1..daysCount).map { day ->
                val dayDelta = monthByDay[day].orEmpty()
                    .sumOf { if (it.typeEnum == TransactionType.INWARD) it.amount else -it.amount }
                running += dayDelta
                running
            }
            AccountTrendSeries(
                accountId = acc.id,
                accountName = acc.name,
                colorHex = acc.colorHex,
                currencySymbol = acc.currencySymbol,
                points = points,
                startBalance = startBal,
                endBalance = points.lastOrNull() ?: startBal
            )
        }
        val labels = listOf("Day 1", "Day ${daysCount / 2}", "Day $daysCount")
        return AccountBalanceTrends(xLabels = labels, series = series)
    }

    private fun computeSixMonthAccountBalanceTrends(
        accounts: List<Account>,
        allTransactions: List<LedgerTransaction>,
        months: List<String>
    ): AccountBalanceTrends {
        val firstMonth = months.firstOrNull() ?: ""
        val txByAccount = allTransactions.groupBy { it.accountId }
        val series = accounts.map { acc ->
            val accTx = txByAccount[acc.id].orEmpty()
            var running = acc.openingBalance + accTx
                .filter { it.yearMonth < firstMonth }
                .sumOf { if (it.typeEnum == TransactionType.INWARD) it.amount else -it.amount }
            val startBal = running
            val byMonth = accTx.groupBy { it.yearMonth }
            val points = months.map { ym ->
                val monthDelta = byMonth[ym].orEmpty()
                    .sumOf { if (it.typeEnum == TransactionType.INWARD) it.amount else -it.amount }
                running += monthDelta
                running
            }
            AccountTrendSeries(
                accountId = acc.id,
                accountName = acc.name,
                colorHex = acc.colorHex,
                currencySymbol = acc.currencySymbol,
                points = points,
                startBalance = startBal,
                endBalance = points.lastOrNull() ?: startBal
            )
        }
        val labels = months.map { Formatters.formatShortMonthLabel(it) }
        return AccountBalanceTrends(xLabels = labels, series = series)
    }

    fun observeProofsForTransaction(transactionId: String): Flow<UiState<List<TransactionProof>>> =
        repository.observeProofsForTransaction(currentUserId, transactionId)
            .map<List<TransactionProof>, UiState<List<TransactionProof>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing proofs", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load proof attachments"))
            }

    fun selectAccountFilter(accountId: String?) {
        _selectedAccountId.value = accountId
    }

    fun setDirectionFilter(filter: DirectionFilter) {
        _directionFilter.value = filter
    }

    fun setDateRangeFilter(filter: DateRangeFilter) {
        _dateRangeFilter.value = filter
    }

    fun selectCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun selectTagFilter(tag: String?) {
        _selectedTagFilter.value = tag
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun shiftReportMonth(delta: Int) {
        _selectedReportYearMonth.value = Formatters.shiftYearMonth(_selectedReportYearMonth.value, delta)
    }

    fun selectReportAccountFilter(accountId: String?) {
        _selectedReportAccountId.value = accountId
    }

    fun selectReportTagFilter(tag: String?) {
        _selectedReportTagFilter.value = tag
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun saveCategory(
        editingCategoryId: String?,
        name: String,
        scope: CategoryDirectionScope,
        colorHex: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (editingCategoryId == null) {
                repository.createCategory(name, scope, colorHex).map { Unit }
            } else {
                repository.updateCategory(editingCategoryId, name, scope, colorHex)
            }
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = if (editingCategoryId == null) "Category '$name' added" else "Category '$name' updated"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save category"
                }
            )
        }
    }

    fun deleteCategory(category: LedgerCategory) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteCategory(category.id)
            _isBusy.value = false
            res.fold(
                onSuccess = { _snackbarMessage.value = "Category '${category.name}' deleted" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to delete category" }
            )
        }
    }

    fun saveTag(
        editingTagId: String?,
        name: String,
        colorHex: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = customTags.value.firstOrNull {
                it.name.equals(name.trim(), ignoreCase = true) && it.id != editingTagId
            }
            if (existing != null) {
                _isBusy.value = false
                _snackbarMessage.value = "Tag '${existing.name}' already exists"
                return@launch
            }
            val res = if (editingTagId == null) {
                repository.createTag(name, colorHex).map { Unit }
            } else {
                repository.updateTag(editingTagId, name, colorHex)
            }
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = if (editingTagId == null) "Tag '#$name' added" else "Tag '#$name' updated"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save tag"
                }
            )
        }
    }

    fun deleteTag(tag: LedgerTag) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteTag(tag.id)
            _isBusy.value = false
            res.fold(
                onSuccess = { _snackbarMessage.value = "Tag '#${tag.name}' deleted" },
                onFailure = { e -> _snackbarMessage.value = e.localizedMessage ?: "Failed to delete tag" }
            )
        }
    }

    fun createStarterAccounts() {
        viewModelScope.launch {
            _isBusy.value = true
            val res1 = repository.createAccount(
                name = "Primary Bank",
                accountType = AccountType.BANK,
                openingBalance = 0.0,
                currencySymbol = "₹",
                colorHex = "#0F4C5C"
            )
            val res2 = repository.createAccount(
                name = "Cash Wallet",
                accountType = AccountType.CASH,
                openingBalance = 0.0,
                currencySymbol = "₹",
                colorHex = "#0D7A5F"
            )
            _isBusy.value = false
            if (res1.isSuccess && res2.isSuccess) {
                _snackbarMessage.value = "Created Primary Bank & Cash Wallet accounts"
            } else {
                _snackbarMessage.value = res1.exceptionOrNull()?.localizedMessage
                    ?: res2.exceptionOrNull()?.localizedMessage
                    ?: "Failed to create starter accounts"
            }
        }
    }

    fun saveAccount(
        editingAccountId: String?,
        name: String,
        accountType: AccountType,
        openingBalance: Double,
        currencySymbol: String,
        colorHex: String,
        archived: Boolean = false,
        onComplete: (String?) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            if (editingAccountId == null) {
                val res = repository.createAccount(
                    name = name,
                    accountType = accountType,
                    openingBalance = openingBalance,
                    currencySymbol = currencySymbol,
                    colorHex = colorHex
                )
                _isBusy.value = false
                res.fold(
                    onSuccess = { newId ->
                        _snackbarMessage.value = "Account '$name' created"
                        onComplete(newId)
                    },
                    onFailure = { e ->
                        _snackbarMessage.value = e.localizedMessage ?: "Unable to create account"
                    }
                )
            } else {
                val res = repository.updateAccount(
                    accountId = editingAccountId,
                    name = name,
                    accountType = accountType,
                    openingBalance = openingBalance,
                    currencySymbol = currencySymbol,
                    colorHex = colorHex,
                    archived = archived
                )
                _isBusy.value = false
                res.fold(
                    onSuccess = {
                        _snackbarMessage.value = "Account '$name' updated"
                        onComplete(editingAccountId)
                    },
                    onFailure = { e ->
                        _snackbarMessage.value = e.localizedMessage ?: "Unable to update account"
                    }
                )
            }
        }
    }

    fun toggleArchiveAccount(account: Account) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateAccount(
                accountId = account.id,
                name = account.name,
                accountType = account.typeEnum,
                openingBalance = account.openingBalance,
                currencySymbol = account.currencySymbol,
                colorHex = account.colorHex,
                archived = !account.archived
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    if (_selectedAccountId.value == account.id && !account.archived) {
                        _selectedAccountId.value = null
                    }
                    _snackbarMessage.value = if (!account.archived) "Account archived" else "Account restored"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to update account"
                }
            )
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteAccount(account.id)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    if (_selectedAccountId.value == account.id) {
                        _selectedAccountId.value = null
                    }
                    _snackbarMessage.value = "Account deleted"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete account"
                }
            )
        }
    }

    fun createTransaction(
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
        purchaseProof: EncodedProof?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createTransactionWithProofs(
                account = account,
                type = type,
                amount = amount,
                title = title,
                category = category,
                tags = tags,
                notes = notes,
                paymentMethod = paymentMethod,
                counterparty = counterparty,
                transactionEpochMs = transactionEpochMs,
                paymentProof = paymentProof,
                purchaseProof = purchaseProof
            )
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = "${type.label} entry saved"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to save entry"
                }
            )
        }
    }

    fun updateTransactionDetails(
        transaction: LedgerTransaction,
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
        newPaymentProof: EncodedProof?,
        newPurchaseProof: EncodedProof?,
        removeExistingPaymentProof: Boolean,
        removeExistingPurchaseProof: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val detailsRes = repository.updateTransactionDetails(
                transactionId = transaction.id,
                account = account,
                type = type,
                amount = amount,
                title = title,
                category = category,
                tags = tags,
                notes = notes,
                paymentMethod = paymentMethod,
                counterparty = counterparty,
                transactionEpochMs = transactionEpochMs
            )
            if (detailsRes.isFailure) {
                _isBusy.value = false
                _snackbarMessage.value = detailsRes.exceptionOrNull()?.localizedMessage ?: "Failed to update entry"
                return@launch
            }

            if (newPaymentProof != null) {
                repository.uploadOrReplaceProof(transaction, ProofKind.PAYMENT, newPaymentProof)
            } else if (removeExistingPaymentProof && transaction.hasPaymentProof) {
                repository.removeProof(transaction, ProofKind.PAYMENT)
            }

            if (newPurchaseProof != null) {
                repository.uploadOrReplaceProof(transaction, ProofKind.PURCHASE, newPurchaseProof)
            } else if (removeExistingPurchaseProof && transaction.hasPurchaseProof) {
                repository.removeProof(transaction, ProofKind.PURCHASE)
            }

            _isBusy.value = false
            _snackbarMessage.value = "Entry updated"
            onSuccess()
        }
    }

    fun uploadProofForTransaction(
        transaction: LedgerTransaction,
        proofKind: ProofKind,
        encodedProof: EncodedProof
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.uploadOrReplaceProof(transaction, proofKind, encodedProof)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = "${proofKind.label} uploaded"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to upload ${proofKind.label}"
                }
            )
        }
    }

    fun removeProofFromTransaction(
        transaction: LedgerTransaction,
        proofKind: ProofKind
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.removeProof(transaction, proofKind)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = "${proofKind.label} removed"
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to remove ${proofKind.label}"
                }
            )
        }
    }

    fun deleteTransaction(transaction: LedgerTransaction, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteTransaction(transaction)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _snackbarMessage.value = "Transaction deleted"
                    onSuccess()
                },
                onFailure = { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to delete transaction"
                }
            )
        }
    }

    private data class LedgerFilterSpec(
        val accountId: String?,
        val direction: DirectionFilter,
        val dateRange: DateRangeFilter,
        val category: String?,
        val tag: String?
    )

    private data class ReportInputSpec(
        val yearMonth: String,
        val accountId: String?,
        val tag: String?,
        val categories: List<LedgerCategory>
    )

    private fun emptyMonthlyReport(yearMonth: String) = MonthlyReportSummary(
        yearMonth = yearMonth,
        displayMonth = Formatters.formatMonthTitle(yearMonth),
        currencySymbol = "₹",
        totalInward = 0.0,
        totalOutward = 0.0,
        transactionCount = 0,
        inwardCount = 0,
        outwardCount = 0,
        paymentProofCount = 0,
        purchaseProofCount = 0,
        bothProofsCount = 0,
        dailyBars = emptyList(),
        monthlyTrend6M = emptyList(),
        outwardCategories = emptyList(),
        inwardCategories = emptyList(),
        tagBreakdown = emptyList(),
        accountBreakdown = emptyList(),
        accountTrends1M = AccountBalanceTrends(emptyList(), emptyList()),
        accountTrends6M = AccountBalanceTrends(emptyList(), emptyList()),
        transactions = emptyList()
    )

    private companion object {
        const val TAG = "LedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
