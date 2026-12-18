package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.firebase.LedgerRepository
import com.example.data.model.Account
import com.example.data.model.UiState
import com.example.ui.components.AddEditAccountDialog
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AddEditTransactionScreen
import com.example.ui.screens.CategoryTagManagementScreen
import com.example.ui.screens.LedgerHomeScreen
import com.example.ui.screens.MonthlyReportsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val LEDGER = "ledger"
    const val REPORTS = "reports"
    const val ACCOUNTS = "accounts"
    const val CATEGORIES_TAGS = "categories_tags"
    const val ADD_EDIT_TX = "add_edit_tx?txId={txId}"
    const val TX_DETAIL = "tx_detail/{txId}"

    fun addEditTx(txId: String? = null): String =
        if (txId.isNullOrBlank()) "add_edit_tx" else "add_edit_tx?txId=$txId"

    fun txDetail(txId: String): String = "tx_detail/$txId"
}

private enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LEDGER(Routes.LEDGER, "Ledger", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    REPORTS(Routes.REPORTS, "Analytics", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    ACCOUNTS(Routes.ACCOUNTS, "Accounts", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedLedgerShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: user.email ?: "Account"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedLedgerShell(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: LedgerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LedgerViewModel(LedgerRepository(db), currentUserId)
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.LEDGER

    val accountsState by viewModel.accountsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val accountsWithSummary by viewModel.accountsWithSummary.collectAsStateWithLifecycle()
    val dailyGroups by viewModel.dailyGroups.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategories.collectAsStateWithLifecycle()
    val customTags by viewModel.customTags.collectAsStateWithLifecycle()
    val allAvailableCategories by viewModel.allAvailableCategories.collectAsStateWithLifecycle()
    val allAvailableTags by viewModel.allAvailableTags.collectAsStateWithLifecycle()
    val selectedAccountId by viewModel.selectedAccountId.collectAsStateWithLifecycle()
    val directionFilter by viewModel.directionFilter.collectAsStateWithLifecycle()
    val dateRangeFilter by viewModel.dateRangeFilter.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val selectedTagFilter by viewModel.selectedTagFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val reportSummary by viewModel.monthlyReport.collectAsStateWithLifecycle()
    val selectedReportAccountId by viewModel.selectedReportAccountId.collectAsStateWithLifecycle()
    val selectedReportTagFilter by viewModel.selectedReportTagFilter.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isTopLevelRoute = currentRoute in TopTab.entries.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isTopLevelRoute) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Column {
                                Text(
                                    text = when (currentRoute) {
                                        Routes.REPORTS -> "Analytics & Reports"
                                        Routes.ACCOUNTS -> "Accounts"
                                        else -> "LedgerFlow"
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = userDisplayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { navController.navigate(Routes.CATEGORIES_TAGS) },
                                modifier = Modifier.testTag("open_category_tag_manager_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Label,
                                    contentDescription = "Manage categories and tags"
                                )
                            }
                            IconButton(
                                onClick = { showSignOutDialog = true },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out"
                                )
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == Routes.LEDGER || currentRoute == Routes.ACCOUNTS) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            if (currentRoute == Routes.ACCOUNTS) {
                                editingAccount = null
                                showAccountDialog = true
                            } else {
                                navController.navigate(Routes.addEditTx())
                            }
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = {
                            Text(if (currentRoute == Routes.ACCOUNTS) "New Account" else "Add Entry")
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("primary_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        TopTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.LEDGER
                    ) {
                        composable(Routes.LEDGER) {
                            LedgerHomeScreen(
                                accountsState = accountsState,
                                transactionsState = transactionsState,
                                accountsWithSummary = accountsWithSummary,
                                dailyGroups = dailyGroups,
                                availableCategories = allAvailableCategories,
                                availableTags = allAvailableTags,
                                selectedAccountId = selectedAccountId,
                                directionFilter = directionFilter,
                                dateRangeFilter = dateRangeFilter,
                                selectedCategoryFilter = selectedCategoryFilter,
                                selectedTagFilter = selectedTagFilter,
                                searchQuery = searchQuery,
                                isBusy = isBusy,
                                onSelectAccountFilter = viewModel::selectAccountFilter,
                                onSetDirectionFilter = viewModel::setDirectionFilter,
                                onSetDateRangeFilter = viewModel::setDateRangeFilter,
                                onSelectCategoryFilter = viewModel::selectCategoryFilter,
                                onSelectTagFilter = viewModel::selectTagFilter,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onCreateStarterAccounts = viewModel::createStarterAccounts,
                                onOpenNewAccountDialog = {
                                    editingAccount = null
                                    showAccountDialog = true
                                },
                                onOpenCategoryTagManager = {
                                    navController.navigate(Routes.CATEGORIES_TAGS)
                                },
                                onAddTransactionClick = {
                                    navController.navigate(Routes.addEditTx())
                                },
                                onTransactionClick = { tx ->
                                    navController.navigate(Routes.txDetail(tx.id))
                                }
                            )
                        }

                        composable(Routes.REPORTS) {
                            MonthlyReportsScreen(
                                report = reportSummary,
                                accountsWithSummary = accountsWithSummary,
                                availableTags = allAvailableTags,
                                selectedReportAccountId = selectedReportAccountId,
                                selectedReportTag = selectedReportTagFilter,
                                onShiftMonth = viewModel::shiftReportMonth,
                                onSelectReportAccount = viewModel::selectReportAccountFilter,
                                onSelectReportTag = viewModel::selectReportTagFilter,
                                onOpenCategoryTagManager = {
                                    navController.navigate(Routes.CATEGORIES_TAGS)
                                },
                                onReportFeedback = viewModel::showMessage
                            )
                        }

                        composable(Routes.ACCOUNTS) {
                            AccountsScreen(
                                accountsWithSummary = accountsWithSummary,
                                onAddAccountClick = {
                                    editingAccount = null
                                    showAccountDialog = true
                                },
                                onCreateStarterAccounts = viewModel::createStarterAccounts,
                                onEditAccountClick = { acc ->
                                    editingAccount = acc
                                    showAccountDialog = true
                                },
                                onToggleArchiveAccount = viewModel::toggleArchiveAccount,
                                onDeleteAccount = viewModel::deleteAccount,
                                onViewAccountLedger = { acc ->
                                    viewModel.selectAccountFilter(acc.id)
                                    navController.navigate(Routes.LEDGER) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable(Routes.CATEGORIES_TAGS) {
                            CategoryTagManagementScreen(
                                customCategories = customCategories,
                                customTags = customTags,
                                defaultInwardCategories = viewModel.defaultInwardCategories,
                                defaultOutwardCategories = viewModel.defaultOutwardCategories,
                                defaultTags = viewModel.defaultQuickTags,
                                onBack = { navController.popBackStack() },
                                onSaveCategory = viewModel::saveCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onSaveTag = viewModel::saveTag,
                                onDeleteTag = viewModel::deleteTag
                            )
                        }

                        composable(
                            route = Routes.ADD_EDIT_TX,
                            arguments = listOf(
                                navArgument("txId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val txId = entry.arguments?.getString("txId")
                            val accounts = (accountsState as? UiState.Success)?.data ?: emptyList()
                            val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
                            val existingTx = txId?.let { id -> transactions.firstOrNull { it.id == id } }

                            AddEditTransactionScreen(
                                accounts = accounts,
                                customCategories = customCategories,
                                customTags = customTags,
                                defaultInwardCategories = viewModel.defaultInwardCategories,
                                defaultOutwardCategories = viewModel.defaultOutwardCategories,
                                defaultQuickTags = viewModel.defaultQuickTags,
                                existingTransaction = existingTx,
                                initialAccountId = selectedAccountId,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onOpenCategoryTagManager = {
                                    navController.navigate(Routes.CATEGORIES_TAGS)
                                },
                                onCreateQuickTag = { tagName ->
                                    viewModel.saveTag(
                                        editingTagId = null,
                                        name = tagName,
                                        colorHex = "#0D7A5F"
                                    )
                                },
                                onCreateInlineAccount = { name, type, balance, sym, hex, onCreated ->
                                    viewModel.saveAccount(
                                        editingAccountId = null,
                                        name = name,
                                        accountType = type,
                                        openingBalance = balance,
                                        currencySymbol = sym,
                                        colorHex = hex,
                                        onComplete = onCreated
                                    )
                                },
                                onSaveNew = { acc, type, amt, title, cat, tags, notes, method, party, epoch, payProof, purProof ->
                                    viewModel.createTransaction(
                                        account = acc,
                                        type = type,
                                        amount = amt,
                                        title = title,
                                        category = cat,
                                        tags = tags,
                                        notes = notes,
                                        paymentMethod = method,
                                        counterparty = party,
                                        transactionEpochMs = epoch,
                                        paymentProof = payProof,
                                        purchaseProof = purProof,
                                        onSuccess = { navController.popBackStack() }
                                    )
                                },
                                onSaveEdit = { existing, acc, type, amt, title, cat, tags, notes, method, party, epoch, newPay, newPur, remPay, remPur ->
                                    viewModel.updateTransactionDetails(
                                        transaction = existing,
                                        account = acc,
                                        type = type,
                                        amount = amt,
                                        title = title,
                                        category = cat,
                                        tags = tags,
                                        notes = notes,
                                        paymentMethod = method,
                                        counterparty = party,
                                        transactionEpochMs = epoch,
                                        newPaymentProof = newPay,
                                        newPurchaseProof = newPur,
                                        removeExistingPaymentProof = remPay,
                                        removeExistingPurchaseProof = remPur,
                                        onSuccess = { navController.popBackStack() }
                                    )
                                },
                                onError = viewModel::showMessage
                            )
                        }

                        composable(
                            route = Routes.TX_DETAIL,
                            arguments = listOf(navArgument("txId") { type = NavType.StringType })
                        ) { entry ->
                            val txId = entry.arguments?.getString("txId") ?: ""
                            val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
                            val tx = transactions.firstOrNull { it.id == txId }
                            if (tx == null) {
                                LaunchedEffect(txId) {
                                    navController.popBackStack()
                                }
                            } else {
                                val accCurrency = accountsWithSummary
                                    .firstOrNull { it.account.id == tx.accountId }
                                    ?.account?.currencySymbol ?: "₹"
                                TransactionDetailScreen(
                                    transaction = tx,
                                    currencySymbol = accCurrency,
                                    viewModel = viewModel,
                                    isBusy = isBusy,
                                    onBack = { navController.popBackStack() },
                                    onEdit = { navController.navigate(Routes.addEditTx(tx.id)) },
                                    onDeleted = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AddEditAccountDialog(
            existingAccount = editingAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { name, type, balance, sym, hex ->
                val editTarget = editingAccount
                showAccountDialog = false
                viewModel.saveAccount(
                    editingAccountId = editTarget?.id,
                    name = name,
                    accountType = type,
                    openingBalance = balance,
                    currencySymbol = sym,
                    colorHex = hex,
                    archived = editTarget?.archived ?: false
                )
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out of LedgerFlow?") },
            text = { Text("Your accounts, transactions, and proof images remain safely stored in your cloud account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        signOut(credentialManager, scope)
                    }
                ) {
                    Text("Sign out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
