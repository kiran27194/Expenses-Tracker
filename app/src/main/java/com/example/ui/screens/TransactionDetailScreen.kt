package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LedgerTransaction
import com.example.data.model.ProofKind
import com.example.data.model.TransactionProof
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.ui.LedgerViewModel
import com.example.ui.components.ProofPreviewDialog
import com.example.ui.components.ProofUploadCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    transaction: LedgerTransaction,
    currencySymbol: String,
    viewModel: LedgerViewModel,
    isBusy: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val proofsFlow = remember(transaction.id) {
        viewModel.observeProofsForTransaction(transaction.id)
    }
    val proofsState by proofsFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewPair by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }

    val isInward = transaction.typeEnum == TransactionType.INWARD
    val proofsList = (proofsState as? UiState.Success<List<TransactionProof>>)?.data ?: emptyList()
    val paymentProof = proofsList.firstOrNull { it.kindEnum == ProofKind.PAYMENT }
    val purchaseProof = proofsList.firstOrNull { it.kindEnum == ProofKind.PURCHASE }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_transaction_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit transaction")
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete transaction",
                            tint = MaterialTheme.colorScheme.error
                        )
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
                // Header Summary Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isInward) ledgerColors.inwardContainer else ledgerColors.outwardContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isInward) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = null,
                                    tint = if (isInward) ledgerColors.inward else ledgerColors.outward
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = if (isInward) ledgerColors.inwardContainer else ledgerColors.outwardContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isInward) "INWARD CREDIT" else "OUTWARD EXPENSE",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isInward) ledgerColors.onInwardContainer else ledgerColors.onOutwardContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = transaction.title,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        }

                        Text(
                            text = Formatters.formatAmount(
                                if (isInward) transaction.amount else -transaction.amount,
                                currencySymbol,
                                includeSign = true
                            ),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isInward) ledgerColors.inward else ledgerColors.outward
                        )

                        HorizontalDivider()

                        DetailRow("Account", transaction.accountName)
                        DetailRow("Category", transaction.category)
                        if (transaction.tags.isNotEmpty()) {
                            DetailRow("Tags", transaction.tags.joinToString(", ") { "#$it" })
                        }
                        DetailRow("Date", Formatters.formatDateTime(transaction.transactionEpochMs))
                        if (!transaction.paymentMethod.isNullOrBlank()) {
                            DetailRow("Payment Mode", transaction.paymentMethod)
                        }
                        if (!transaction.counterparty.isNullOrBlank()) {
                            DetailRow(
                                if (isInward) "Received From" else "Paid To",
                                transaction.counterparty
                            )
                        }
                        if (!transaction.notes.isNullOrBlank()) {
                            DetailRow("Notes", transaction.notes)
                        }
                    }
                }

                // Separate Proof Management Section
                Text(
                    text = "Payment & Purchase Proofs",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )

                when (val state = proofsState) {
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Loading attached proofs...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is UiState.Error -> {
                        ErrorBannerCard(message = state.message)
                    }
                    is UiState.Success -> Unit
                }

                ProofUploadCard(
                    proofKind = ProofKind.PAYMENT,
                    subtitle = "No payment proof uploaded yet",
                    attachedFileName = paymentProof?.fileName ?: transaction.paymentProofName,
                    imageBase64 = paymentProof?.imageBase64,
                    hasExistingRemoteProof = transaction.hasPaymentProof,
                    isBusy = isBusy,
                    testTagPrefix = "detail_payment_proof",
                    onProofEncoded = { encoded ->
                        viewModel.uploadProofForTransaction(transaction, ProofKind.PAYMENT, encoded)
                    },
                    onRemoveProof = {
                        viewModel.removeProofFromTransaction(transaction, ProofKind.PAYMENT)
                    },
                    onError = { viewModel.showMessage(it) },
                    onPreviewClick = { bmp, name -> previewPair = bmp to name }
                )

                ProofUploadCard(
                    proofKind = ProofKind.PURCHASE,
                    subtitle = "No purchase proof uploaded yet",
                    attachedFileName = purchaseProof?.fileName ?: transaction.purchaseProofName,
                    imageBase64 = purchaseProof?.imageBase64,
                    hasExistingRemoteProof = transaction.hasPurchaseProof,
                    isBusy = isBusy,
                    testTagPrefix = "detail_purchase_proof",
                    onProofEncoded = { encoded ->
                        viewModel.uploadProofForTransaction(transaction, ProofKind.PURCHASE, encoded)
                    },
                    onRemoveProof = {
                        viewModel.removeProofFromTransaction(transaction, ProofKind.PURCHASE)
                    },
                    onError = { viewModel.showMessage(it) },
                    onPreviewClick = { bmp, name -> previewPair = bmp to name }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This will permanently remove '${transaction.title}' and any attached payment or purchase proofs.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteTransaction(transaction, onDeleted)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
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

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}
