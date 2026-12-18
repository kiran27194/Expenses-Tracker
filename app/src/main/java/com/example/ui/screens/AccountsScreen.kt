package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.AccountWithSummary
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters

private fun iconForAccountType(type: AccountType): ImageVector = when (type) {
    AccountType.BANK -> Icons.Rounded.AccountBalance
    AccountType.CASH -> Icons.Rounded.Wallet
    AccountType.UPI_WALLET -> Icons.Rounded.QrCode2
    AccountType.CREDIT_CARD -> Icons.Rounded.CreditCard
    AccountType.SAVINGS -> Icons.Rounded.Savings
    AccountType.OTHER -> Icons.Rounded.AccountBalanceWallet
}

@Composable
fun AccountsScreen(
    accountsWithSummary: List<AccountWithSummary>,
    onAddAccountClick: () -> Unit,
    onCreateStarterAccounts: () -> Unit,
    onEditAccountClick: (Account) -> Unit,
    onToggleArchiveAccount: (Account) -> Unit,
    onDeleteAccount: (Account) -> Unit,
    onViewAccountLedger: (Account) -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    var accountPendingDelete by remember { mutableStateOf<Account?>(null) }

    val activeAccounts = remember(accountsWithSummary) {
        accountsWithSummary.filter { !it.account.archived }
    }
    val archivedAccounts = remember(accountsWithSummary) {
        accountsWithSummary.filter { it.account.archived }
    }
    val totalActiveBalance = activeAccounts.sumOf { it.currentBalance }
    val primaryCurrency = activeAccounts.firstOrNull()?.account?.currencySymbol ?: "₹"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Accounts (${activeAccounts.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatAmount(totalActiveBalance, primaryCurrency),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Button(
                        onClick = onAddAccountClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_account_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }
        }

        if (accountsWithSummary.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Maintain Separate Accounts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Keep personal cash, bank accounts, business cards, and UPI wallets completely separate with automatic balance tracking.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onCreateStarterAccounts, shape = RoundedCornerShape(14.dp)) {
                                Text("Quick-Add Bank & Cash")
                            }
                            OutlinedButton(onClick = onAddAccountClick, shape = RoundedCornerShape(14.dp)) {
                                Text("Create Custom")
                            }
                        }
                    }
                }
            }
        } else {
            items(activeAccounts, key = { it.account.id }) { summary ->
                AccountDetailCard(
                    summary = summary,
                    onViewLedger = { onViewAccountLedger(summary.account) },
                    onEdit = { onEditAccountClick(summary.account) },
                    onToggleArchive = { onToggleArchiveAccount(summary.account) },
                    onDelete = { accountPendingDelete = summary.account }
                )
            }

            if (archivedAccounts.isNotEmpty()) {
                item {
                    Text(
                        text = "Archived Accounts",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(archivedAccounts, key = { it.account.id }) { summary ->
                    AccountDetailCard(
                        summary = summary,
                        onViewLedger = { onViewAccountLedger(summary.account) },
                        onEdit = { onEditAccountClick(summary.account) },
                        onToggleArchive = { onToggleArchiveAccount(summary.account) },
                        onDelete = { accountPendingDelete = summary.account }
                    )
                }
            }
        }
    }

    accountPendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { accountPendingDelete = null },
            title = { Text("Delete '${acc.name}'?") },
            text = {
                Text("This removes the account record. Existing transactions linked to this account remain in your ledger unless deleted individually.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        accountPendingDelete = null
                        onDeleteAccount(acc)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AccountDetailCard(
    summary: AccountWithSummary,
    onViewLedger: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val acc = summary.account
    val badgeColor = parseHexColor(acc.colorHex)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${acc.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForAccountType(acc.typeEnum),
                        contentDescription = acc.typeEnum.label,
                        tint = badgeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = acc.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "${acc.typeEnum.label} • ${summary.transactionCount} entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatAmount(summary.currentBalance, acc.currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (summary.currentBalance >= 0) MaterialTheme.colorScheme.onSurface else ledgerColors.outward
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Opening", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = Formatters.formatCompactAmount(acc.openingBalance, acc.currencySymbol),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Inward", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "+${Formatters.formatCompactAmount(summary.totalInward, acc.currencySymbol)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = ledgerColors.inward
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Outward", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "-${Formatters.formatCompactAmount(summary.totalOutward, acc.currencySymbol)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = ledgerColors.outward
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onViewLedger,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Filter Ledger")
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit account")
                    }
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            imageVector = if (acc.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = if (acc.archived) "Restore account" else "Archive account"
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete account",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
