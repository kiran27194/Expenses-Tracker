package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Account
import com.example.data.model.AccountWithSummary
import com.example.data.model.DailyTransactionGroup
import com.example.data.model.LedgerTransaction
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.ui.DateRangeFilter
import com.example.ui.DirectionFilter
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters

@Composable
fun LedgerHomeScreen(
    accountsState: UiState<List<Account>>,
    transactionsState: UiState<List<LedgerTransaction>>,
    accountsWithSummary: List<AccountWithSummary>,
    dailyGroups: List<DailyTransactionGroup>,
    availableCategories: List<String>,
    availableTags: List<String>,
    selectedAccountId: String?,
    directionFilter: DirectionFilter,
    dateRangeFilter: DateRangeFilter,
    selectedCategoryFilter: String?,
    selectedTagFilter: String?,
    searchQuery: String,
    isBusy: Boolean,
    onSelectAccountFilter: (String?) -> Unit,
    onSetDirectionFilter: (DirectionFilter) -> Unit,
    onSetDateRangeFilter: (DateRangeFilter) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onSelectTagFilter: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCreateStarterAccounts: () -> Unit,
    onOpenNewAccountDialog: () -> Unit,
    onOpenCategoryTagManager: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    var showSearch by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }

    val activeAccounts = remember(accountsWithSummary) {
        accountsWithSummary.filter { !it.account.archived }
    }

    val selectedAccountSummary = remember(accountsWithSummary, selectedAccountId) {
        if (selectedAccountId == null) null
        else accountsWithSummary.firstOrNull { it.account.id == selectedAccountId }
    }

    val summaryCurrency = selectedAccountSummary?.account?.currencySymbol
        ?: activeAccounts.firstOrNull()?.account?.currencySymbol
        ?: "₹"

    val totalInward = selectedAccountSummary?.totalInward
        ?: accountsWithSummary.sumOf { it.totalInward }
    val totalOutward = selectedAccountSummary?.totalOutward
        ?: accountsWithSummary.sumOf { it.totalOutward }
    val totalBalance = selectedAccountSummary?.currentBalance
        ?: accountsWithSummary.sumOf { it.currentBalance }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Cashflow & Balance Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0F4C5C),
                                    Color(0xFF176073),
                                    Color(0xFF0B3744)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = selectedAccountSummary?.account?.name ?: "All Accounts Balance",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = Formatters.formatAmount(totalBalance, summaryCurrency),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    showSearch = !showSearch
                                    if (!showSearch) onSearchQueryChange("")
                                },
                                modifier = Modifier.testTag("toggle_search_button")
                            ) {
                                Icon(
                                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Search transactions",
                                    tint = Color.White
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF5CE0BA).copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = null,
                                            tint = Color(0xFF5CE0BA),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Inward",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = Formatters.formatAmount(totalInward, summaryCurrency),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color(0xFF7DF0CD),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF8A7A).copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = Color(0xFFFFA094),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Outward",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = Formatters.formatAmount(totalOutward, summaryCurrency),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color(0xFFFFB4AA),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collapsible Search Bar
        item {
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search title, category, #tag, vendor, or account...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_transactions_input")
                )
            }
        }

        // Account Switcher Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedAccountId == null,
                    onClick = { onSelectAccountFilter(null) },
                    label = { Text("All Accounts") },
                    modifier = Modifier.testTag("filter_all_accounts")
                )
                activeAccounts.forEach { summary ->
                    val acc = summary.account
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { onSelectAccountFilter(acc.id) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(acc.colorHex))
                            )
                        },
                        label = { Text(acc.name) }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onOpenNewAccountDialog,
                    leadingIcon = {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Account") },
                    modifier = Modifier.testTag("quick_add_account_chip")
                )
            }
        }

        // Direction, Category, Tag & Date Range Filter Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DirectionFilter.entries.forEach { dir ->
                    FilterChip(
                        selected = directionFilter == dir,
                        onClick = { onSetDirectionFilter(dir) },
                        label = { Text(dir.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = when (dir) {
                                DirectionFilter.INWARD -> ledgerColors.inwardContainer
                                DirectionFilter.OUTWARD -> ledgerColors.outwardContainer
                                DirectionFilter.ALL -> MaterialTheme.colorScheme.primaryContainer
                            },
                            selectedLabelColor = when (dir) {
                                DirectionFilter.INWARD -> ledgerColors.onInwardContainer
                                DirectionFilter.OUTWARD -> ledgerColors.onOutwardContainer
                                DirectionFilter.ALL -> MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    )
                }

                // Category Filter Dropdown Chip
                Box {
                    FilterChip(
                        selected = selectedCategoryFilter != null,
                        onClick = { showCategoryMenu = true },
                        leadingIcon = {
                            Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(selectedCategoryFilter ?: "Category") },
                        modifier = Modifier.testTag("filter_category_chip")
                    )
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Categories") },
                            onClick = {
                                showCategoryMenu = false
                                onSelectCategoryFilter(null)
                            }
                        )
                        availableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    showCategoryMenu = false
                                    onSelectCategoryFilter(cat)
                                }
                            )
                        }
                    }
                }

                // Tag Filter Dropdown Chip
                Box {
                    FilterChip(
                        selected = selectedTagFilter != null,
                        onClick = { showTagMenu = true },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(selectedTagFilter?.let { "#$it" } ?: "Tag") },
                        modifier = Modifier.testTag("filter_tag_chip")
                    )
                    DropdownMenu(
                        expanded = showTagMenu,
                        onDismissRequest = { showTagMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Tags") },
                            onClick = {
                                showTagMenu = false
                                onSelectTagFilter(null)
                            }
                        )
                        availableTags.forEach { tag ->
                            DropdownMenuItem(
                                text = { Text("#$tag") },
                                onClick = {
                                    showTagMenu = false
                                    onSelectTagFilter(tag)
                                }
                            )
                        }
                    }
                }

                DateRangeFilter.entries.forEach { range ->
                    FilterChip(
                        selected = dateRangeFilter == range,
                        onClick = { onSetDateRangeFilter(range) },
                        label = { Text(range.label) }
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = onOpenCategoryTagManager,
                    label = { Text("Manage Labels") }
                )
            }
        }

        // Handle Loading / Error / Empty States
        when {
            accountsState is UiState.Loading || transactionsState is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            accountsState is UiState.Error -> {
                item {
                    ErrorBannerCard(message = accountsState.message)
                }
            }

            transactionsState is UiState.Error -> {
                item {
                    ErrorBannerCard(message = transactionsState.message)
                }
            }

            accountsWithSummary.isEmpty() -> {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ledger_hero),
                                contentDescription = "Setup accounts",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = "Set up your accounts to start tracking",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Create separate accounts like Primary Bank, Cash Wallet, or Business Card to organize daily inward and outward cashflow.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onCreateStarterAccounts,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("create_starter_accounts_button")
                                ) {
                                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Quick-Add Bank & Cash")
                                }
                                OutlinedButton(
                                    onClick = onOpenNewAccountDialog,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Custom Account")
                                }
                            }
                        }
                    }
                }
            }

            dailyGroups.isEmpty() -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_ledger_hero),
                                contentDescription = "No daily transactions yet",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = "No matching entries yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Record your first inward receipt or outward expense, organize with categories & tags, and attach payment & purchase proofs separately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onAddTransactionClick,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_add_entry_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add First Entry")
                            }
                        }
                    }
                }
            }

            else -> {
                dailyGroups.forEach { group ->
                    item(key = "header_${group.dateKey}") {
                        DailyGroupHeader(group = group, currencySymbol = summaryCurrency)
                    }
                    items(
                        items = group.transactions,
                        key = { it.id }
                    ) { tx ->
                        val accCurrency = accountsWithSummary
                            .firstOrNull { it.account.id == tx.accountId }
                            ?.account?.currencySymbol ?: summaryCurrency
                        val accColor = accountsWithSummary
                            .firstOrNull { it.account.id == tx.accountId }
                            ?.account?.colorHex ?: "#0F4C5C"
                        TransactionRowCard(
                            transaction = tx,
                            currencySymbol = accCurrency,
                            accountColorHex = accColor,
                            onClick = { onTransactionClick(tx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyGroupHeader(
    group: DailyTransactionGroup,
    currencySymbol: String
) {
    val ledgerColors = LocalLedgerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = group.displayHeader,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (group.inwardTotal > 0) {
                Text(
                    text = "+${Formatters.formatCompactAmount(group.inwardTotal, currencySymbol)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = ledgerColors.inward
                )
            }
            if (group.outwardTotal > 0) {
                Text(
                    text = "-${Formatters.formatCompactAmount(group.outwardTotal, currencySymbol)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = ledgerColors.outward
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransactionRowCard(
    transaction: LedgerTransaction,
    currencySymbol: String,
    accountColorHex: String,
    onClick: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val isInward = transaction.typeEnum == TransactionType.INWARD

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("transaction_card_${transaction.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isInward) ledgerColors.inwardContainer else ledgerColors.outwardContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isInward) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                        contentDescription = transaction.typeEnum.label,
                        tint = if (isInward) ledgerColors.inward else ledgerColors.outward,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(accountColorHex))
                        )
                        Text(
                            text = transaction.accountName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• ${transaction.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!transaction.counterparty.isNullOrBlank()) {
                        Text(
                            text = transaction.counterparty,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = Formatters.formatAmount(
                        if (isInward) transaction.amount else -transaction.amount,
                        currencySymbol,
                        includeSign = true
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isInward) ledgerColors.inward else ledgerColors.outward
                )
            }

            if (transaction.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    transaction.tags.forEach { tag ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Separate Payment Proof & Purchase Proof Badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProofStatusPill(
                    label = "Payment Proof",
                    attached = transaction.hasPaymentProof,
                    modifier = Modifier.weight(1f)
                )
                ProofStatusPill(
                    label = "Purchase Proof",
                    attached = transaction.hasPurchaseProof,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ProofStatusPill(
    label: String,
    attached: Boolean,
    modifier: Modifier = Modifier
) {
    val ledgerColors = LocalLedgerColors.current
    Surface(
        color = if (attached) ledgerColors.inwardContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (attached) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (attached) ledgerColors.inward else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (attached) "$label ✓" else "$label: None",
                style = MaterialTheme.typography.labelSmall,
                color = if (attached) ledgerColors.onInwardContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ErrorBannerCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp)
        )
    }
}
