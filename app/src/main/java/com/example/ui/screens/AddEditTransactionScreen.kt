package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Account
import com.example.data.model.AccountType
import com.example.data.model.CategoryDirectionScope
import com.example.data.model.LedgerCategory
import com.example.data.model.LedgerTag
import com.example.data.model.LedgerTransaction
import com.example.data.model.ProofKind
import com.example.data.model.TransactionType
import com.example.ui.components.AddEditAccountDialog
import com.example.ui.components.ProofPreviewDialog
import com.example.ui.components.ProofUploadCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLedgerColors
import com.example.util.EncodedProof
import com.example.util.Formatters

private val PaymentMethods = listOf("UPI", "Bank Transfer", "Cash", "Card", "Cheque")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    accounts: List<Account>,
    customCategories: List<LedgerCategory>,
    customTags: List<LedgerTag>,
    defaultInwardCategories: List<String>,
    defaultOutwardCategories: List<String>,
    defaultQuickTags: List<String>,
    existingTransaction: LedgerTransaction?,
    initialAccountId: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onOpenCategoryTagManager: () -> Unit,
    onCreateQuickTag: (String) -> Unit,
    onCreateInlineAccount: (name: String, type: AccountType, openingBalance: Double, currency: String, color: String, onCreated: (String?) -> Unit) -> Unit,
    onSaveNew: (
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
    ) -> Unit,
    onSaveEdit: (
        existing: LedgerTransaction,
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
        removeExistingPurchaseProof: Boolean
    ) -> Unit,
    onError: (String) -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived } }

    var selectedType by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.typeEnum ?: TransactionType.OUTWARD)
    }
    var selectedAccountId by remember(existingTransaction, activeAccounts, initialAccountId) {
        mutableStateOf(
            existingTransaction?.accountId
                ?: initialAccountId
                ?: activeAccounts.firstOrNull()?.id
                ?: accounts.firstOrNull()?.id
        )
    }
    var amountText by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.amount?.toString() ?: "")
    }
    var title by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.title ?: "")
    }
    var category by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.category ?: defaultOutwardCategories.first()
        )
    }
    var selectedTags by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.tags ?: emptyList())
    }
    var newTagInput by remember { mutableStateOf("") }
    var counterparty by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.counterparty ?: "")
    }
    var paymentMethod by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.paymentMethod ?: "UPI")
    }
    var notes by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.notes ?: "")
    }
    var transactionEpochMs by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.transactionEpochMs ?: System.currentTimeMillis())
    }

    var stagedPaymentProof by remember { mutableStateOf<EncodedProof?>(null) }
    var stagedPurchaseProof by remember { mutableStateOf<EncodedProof?>(null) }
    var removeExistingPayment by remember(existingTransaction) { mutableStateOf(false) }
    var removeExistingPurchase by remember(existingTransaction) { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var previewPair by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedAccount = accounts.firstOrNull { it.id == selectedAccountId }
        ?: activeAccounts.firstOrNull()
        ?: accounts.firstOrNull()

    val currencySymbol = selectedAccount?.currencySymbol ?: "₹"

    val categoryChoices = remember(
        selectedType,
        customCategories,
        defaultInwardCategories,
        defaultOutwardCategories
    ) {
        val defaults = if (selectedType == TransactionType.INWARD) defaultInwardCategories else defaultOutwardCategories
        val customForDirection = customCategories.filter {
            it.scopeEnum == CategoryDirectionScope.BOTH ||
                (selectedType == TransactionType.INWARD && it.scopeEnum == CategoryDirectionScope.INWARD) ||
                (selectedType == TransactionType.OUTWARD && it.scopeEnum == CategoryDirectionScope.OUTWARD)
        }.map { it.name }
        (customForDirection + defaults + listOf(category))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    val tagChoices = remember(customTags, defaultQuickTags, selectedTags) {
        (customTags.map { it.name } + defaultQuickTags + selectedTags)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (existingTransaction == null) "Record Transaction" else "Edit Transaction")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Inward vs Outward Segmented Toggle
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val isInward = selectedType == TransactionType.INWARD
                    Surface(
                        color = if (isInward) ledgerColors.inwardContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            if (isInward) ledgerColors.inward else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedType = TransactionType.INWARD
                                if (category in defaultOutwardCategories && category !in defaultInwardCategories) {
                                    category = defaultInwardCategories.first()
                                }
                            }
                            .testTag("type_inward_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = if (isInward) ledgerColors.inward else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Inward (+)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isInward) ledgerColors.onInwardContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val isOutward = selectedType == TransactionType.OUTWARD
                    Surface(
                        color = if (isOutward) ledgerColors.outwardContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            if (isOutward) ledgerColors.outward else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedType = TransactionType.OUTWARD
                                if (category in defaultInwardCategories && category !in defaultOutwardCategories) {
                                    category = defaultOutwardCategories.first()
                                }
                            }
                            .testTag("type_outward_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (isOutward) ledgerColors.outward else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Outward (-)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isOutward) ledgerColors.onOutwardContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        validationError = null
                    },
                    label = { Text("Amount") },
                    prefix = {
                        Text(
                            text = "$currencySymbol ",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_amount_input")
                )

                // Account Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeAccounts.forEach { acc ->
                            FilterChip(
                                selected = selectedAccount?.id == acc.id,
                                onClick = { selectedAccountId = acc.id },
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
                            onClick = { showAccountDialog = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("New Account") }
                        )
                    }
                }

                // Date Selector
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .testTag("transaction_date_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Transaction Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatDayHeader(transactionEpochMs),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(100)
                        validationError = null
                    },
                    label = { Text("Title / Particulars") },
                    placeholder = {
                        Text(
                            if (selectedType == TransactionType.INWARD) "e.g., Monthly Salary, Client Invoice #104"
                            else "e.g., Groceries, Office Rent, Dinner"
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_title_input")
                )

                // Category Chips + Manage Button
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenCategoryTagManager) {
                            Text("Manage Categories")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryChoices.forEach { cat ->
                            val customColor = customCategories.firstOrNull {
                                it.name.equals(cat, ignoreCase = true)
                            }?.colorHex
                            FilterChip(
                                selected = category.equals(cat, ignoreCase = true),
                                onClick = { category = cat },
                                leadingIcon = if (customColor != null) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(customColor))
                                        )
                                    }
                                } else null,
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                // Custom Tags Multi-Select + Quick Inline Tag Creator
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tags (${selectedTags.size}/10)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = onOpenCategoryTagManager) {
                            Text("Manage Tags")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagChoices.forEach { tagName ->
                            val isSelected = selectedTags.any { it.equals(tagName, ignoreCase = true) }
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTags = if (isSelected) {
                                        selectedTags.filterNot { it.equals(tagName, ignoreCase = true) }
                                    } else if (selectedTags.size < 10) {
                                        selectedTags + tagName
                                    } else {
                                        onError("Maximum 10 tags per transaction")
                                        selectedTags
                                    }
                                },
                                label = { Text("#$tagName") }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it.take(30) },
                            placeholder = { Text("Add custom tag (e.g., Project-A)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inline_new_tag_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = newTagInput.trim().removePrefix("#").take(30)
                                if (clean.isNotEmpty()) {
                                    if (selectedTags.size >= 10) {
                                        onError("Maximum 10 tags per transaction")
                                    } else if (selectedTags.none { it.equals(clean, ignoreCase = true) }) {
                                        selectedTags = selectedTags + clean
                                        onCreateQuickTag(clean)
                                    }
                                    newTagInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_inline_tag_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }

                // Counterparty & Payment Method
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it.take(80) },
                    label = {
                        Text(if (selectedType == TransactionType.INWARD) "Received From (Optional)" else "Paid To / Vendor (Optional)")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Payment Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethods.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = if (paymentMethod == method) "" else method },
                                label = { Text(method) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Notes / Reference ID (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                // SEPARATE PAYMENT & PURCHASE PROOFS SECTION
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Proof Attachments (Uploaded Separately)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Keep your payment confirmation (UPI/bank slip) separate from your purchase proof (vendor bill/invoice).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ProofUploadCard(
                        proofKind = ProofKind.PAYMENT,
                        subtitle = "UPI screenshot, bank transfer slip, card receipt",
                        attachedFileName = stagedPaymentProof?.fileName
                            ?: if (!removeExistingPayment) existingTransaction?.paymentProofName else null,
                        imageBase64 = stagedPaymentProof?.imageBase64,
                        hasExistingRemoteProof = (existingTransaction?.hasPaymentProof == true) && !removeExistingPayment,
                        isBusy = isBusy,
                        testTagPrefix = "payment_proof",
                        onProofEncoded = { encoded ->
                            stagedPaymentProof = encoded
                            removeExistingPayment = false
                        },
                        onRemoveProof = {
                            stagedPaymentProof = null
                            removeExistingPayment = true
                        },
                        onError = onError,
                        onPreviewClick = { bmp, name -> previewPair = bmp to name }
                    )

                    ProofUploadCard(
                        proofKind = ProofKind.PURCHASE,
                        subtitle = "Vendor invoice, tax bill, itemized purchase receipt",
                        attachedFileName = stagedPurchaseProof?.fileName
                            ?: if (!removeExistingPurchase) existingTransaction?.purchaseProofName else null,
                        imageBase64 = stagedPurchaseProof?.imageBase64,
                        hasExistingRemoteProof = (existingTransaction?.hasPurchaseProof == true) && !removeExistingPurchase,
                        isBusy = isBusy,
                        testTagPrefix = "purchase_proof",
                        onProofEncoded = { encoded ->
                            stagedPurchaseProof = encoded
                            removeExistingPurchase = false
                        },
                        onRemoveProof = {
                            stagedPurchaseProof = null
                            removeExistingPurchase = true
                        },
                        onError = onError,
                        onPreviewClick = { bmp, name -> previewPair = bmp to name }
                    )
                }

                if (validationError != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val parsedAmount = amountText.trim().toDoubleOrNull()
                        val cleanTitle = title.trim()
                        when {
                            selectedAccount == null -> validationError = "Please create or select an account first."
                            parsedAmount == null || parsedAmount <= 0.0 -> validationError = "Enter an amount greater than 0."
                            cleanTitle.isEmpty() -> validationError = "Enter a title or description."
                            else -> {
                                if (existingTransaction == null) {
                                    onSaveNew(
                                        selectedAccount,
                                        selectedType,
                                        parsedAmount,
                                        cleanTitle,
                                        category,
                                        selectedTags,
                                        notes.takeIf { it.isNotBlank() },
                                        paymentMethod.takeIf { it.isNotBlank() },
                                        counterparty.takeIf { it.isNotBlank() },
                                        transactionEpochMs,
                                        stagedPaymentProof,
                                        stagedPurchaseProof
                                    )
                                } else {
                                    onSaveEdit(
                                        existingTransaction,
                                        selectedAccount,
                                        selectedType,
                                        parsedAmount,
                                        cleanTitle,
                                        category,
                                        selectedTags,
                                        notes.takeIf { it.isNotBlank() },
                                        paymentMethod.takeIf { it.isNotBlank() },
                                        counterparty.takeIf { it.isNotBlank() },
                                        transactionEpochMs,
                                        stagedPaymentProof,
                                        stagedPurchaseProof,
                                        removeExistingPayment,
                                        removeExistingPurchase
                                    )
                                }
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_transaction_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Saving...")
                    } else {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (existingTransaction == null) "Save Entry" else "Update Entry")
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = transactionEpochMs)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            transactionEpochMs = picked + 12 * 3600_000L
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAccountDialog) {
        AddEditAccountDialog(
            existingAccount = null,
            onDismiss = { showAccountDialog = false },
            onSave = { name, type, balance, sym, hex ->
                showAccountDialog = false
                onCreateInlineAccount(name, type, balance, sym, hex) { newId ->
                    if (newId != null) selectedAccountId = newId
                }
            }
        )
    }

    previewPair?.let { (bmp, name) ->
        ProofPreviewDialog(
            bitmap = bmp,
            title = name,
            onDismiss = { previewPair = null }
        )
    }
}
