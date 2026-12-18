package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountWithSummary
import com.example.data.model.CategoryReportRow
import com.example.data.model.MonthlyReportSummary
import com.example.ui.components.AccountBalanceTrendLineChart
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartLegendDot
import com.example.ui.components.DailyCashflowBarChart
import com.example.ui.components.SixMonthIncomeExpenseChart
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLedgerColors
import com.example.util.Formatters
import com.example.util.ReportExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportsScreen(
    report: MonthlyReportSummary,
    accountsWithSummary: List<AccountWithSummary>,
    availableTags: List<String>,
    selectedReportAccountId: String?,
    selectedReportTag: String?,
    onShiftMonth: (Int) -> Unit,
    onSelectReportAccount: (String?) -> Unit,
    onSelectReportTag: (String?) -> Unit,
    onOpenCategoryTagManager: () -> Unit,
    onReportFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ledgerColors = LocalLedgerColors.current
    var isExporting by remember { mutableStateOf(false) }

    var cashflowChartMode by remember { mutableIntStateOf(0) } // 0 = 6M Trend, 1 = Daily
    var balanceTrendMode by remember { mutableIntStateOf(0) } // 0 = 6 Months, 1 = This Month
    var categoryChartMode by remember { mutableIntStateOf(0) } // 0 = Outward, 1 = Inward
    var showTagDropdown by remember { mutableStateOf(false) }

    val selectedAccountName = remember(accountsWithSummary, selectedReportAccountId) {
        if (selectedReportAccountId == null) "All Accounts"
        else accountsWithSummary.firstOrNull { it.account.id == selectedReportAccountId }?.account?.name ?: "Account"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Month Switcher Header
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier.testTag("prev_month_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = report.displayMonth,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        val tagLabel = if (selectedReportTag != null) " • #$selectedReportTag" else ""
                        Text(
                            text = "${report.transactionCount} entries • $selectedAccountName$tagLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier.testTag("next_month_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }
        }

        // Account & Tag Filter Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedReportAccountId == null,
                        onClick = { onSelectReportAccount(null) },
                        label = { Text("All Accounts") }
                    )
                    accountsWithSummary.forEach { summary ->
                        val acc = summary.account
                        FilterChip(
                            selected = selectedReportAccountId == acc.id,
                            onClick = { onSelectReportAccount(acc.id) },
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
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        FilterChip(
                            selected = selectedReportTag != null,
                            onClick = { showTagDropdown = true },
                            leadingIcon = {
                                Icon(Icons.Rounded.Tag, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            trailingIcon = {
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = {
                                Text(if (selectedReportTag != null) "#$selectedReportTag" else "Filter by Tag")
                            },
                            modifier = Modifier.testTag("report_tag_filter_chip")
                        )
                        DropdownMenu(
                            expanded = showTagDropdown,
                            onDismissRequest = { showTagDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Tags") },
                                onClick = {
                                    onSelectReportTag(null)
                                    showTagDropdown = false
                                }
                            )
                            availableTags.forEach { tag ->
                                DropdownMenuItem(
                                    text = { Text("#$tag") },
                                    onClick = {
                                        onSelectReportTag(tag)
                                        showTagDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onOpenCategoryTagManager,
                        modifier = Modifier.testTag("analytics_manage_labels_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Label,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Manage Labels")
                    }
                }
            }
        }

        // Monthly Net Summary + Export Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Monthly Net Cashflow",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatAmount(report.netFlow, report.currencySymbol, includeSign = true),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (report.netFlow >= 0) ledgerColors.inward else ledgerColors.outward
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = ledgerColors.inwardContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Inward (${report.inwardCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledgerColors.onInwardContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatAmount(report.totalInward, report.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ledgerColors.inward
                                )
                            }
                        }

                        Surface(
                            color = ledgerColors.outwardContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Outward (${report.outwardCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledgerColors.onOutwardContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = Formatters.formatAmount(report.totalOutward, report.currencySymbol),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ledgerColors.outward
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val filterDesc = if (selectedReportTag != null) "$selectedAccountName (#$selectedReportTag)" else selectedAccountName
                                    val res = ReportExporter.generateMonthlyPdfFile(
                                        context = context,
                                        report = report,
                                        accountFilterLabel = filterDesc
                                    )
                                    isExporting = false
                                    res.fold(
                                        onSuccess = { file ->
                                            ReportExporter.shareFile(
                                                context = context,
                                                file = file,
                                                mimeType = "application/pdf",
                                                chooserTitle = "Share ${report.displayMonth} PDF Report"
                                            )
                                        },
                                        onFailure = { e ->
                                            onReportFeedback(e.localizedMessage ?: "Failed to generate PDF")
                                        }
                                    )
                                }
                            },
                            enabled = !isExporting && report.transactionCount > 0,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF Report")
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val res = ReportExporter.generateMonthlyCsvFile(context, report)
                                    isExporting = false
                                    res.fold(
                                        onSuccess = { file ->
                                            ReportExporter.shareFile(
                                                context = context,
                                                file = file,
                                                mimeType = "text/csv",
                                                chooserTitle = "Share ${report.displayMonth} CSV"
                                            )
                                        },
                                        onFailure = { e ->
                                            onReportFeedback(e.localizedMessage ?: "Failed to generate CSV")
                                        }
                                    )
                                }
                            },
                            enabled = !isExporting && report.transactionCount > 0,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV Export")
                        }
                    }
                }
            }
        }

        // 1. Income vs Expenses Bar Chart (6-Month Trend / Daily Flow)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Income vs Expenses",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChartLegendDot(color = ledgerColors.inward, label = "Inward")
                            ChartLegendDot(color = ledgerColors.outward, label = "Outward")
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("6-Month Trend", "Daily Flow").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = cashflowChartMode == idx,
                                onClick = { cashflowChartMode = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                label = { Text(label) }
                            )
                        }
                    }

                    if (cashflowChartMode == 0) {
                        val hasAny = report.monthlyTrend6M.any { it.inward > 0.0 || it.outward > 0.0 }
                        if (!hasAny) {
                            Text(
                                text = "No transactions across the last 6 months for this filter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        } else {
                            SixMonthIncomeExpenseChart(
                                points = report.monthlyTrend6M,
                                currencySymbol = report.currencySymbol,
                                inwardColor = ledgerColors.inward,
                                outwardColor = ledgerColors.outward,
                                gridColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        if (report.transactionCount == 0) {
                            Text(
                                text = "No transactions recorded for ${report.displayMonth}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        } else {
                            DailyCashflowBarChart(
                                bars = report.dailyBars,
                                currencySymbol = report.currencySymbol,
                                inwardColor = ledgerColors.inward,
                                outwardColor = ledgerColors.outward,
                                gridColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 2. Account Balance Trends Over Time Line Chart
        item {
            val activeTrends = if (balanceTrendMode == 0) report.accountTrends6M else report.accountTrends1M
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShowChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Account Balance Trends",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("6 Months", "This Month").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = balanceTrendMode == idx,
                                onClick = { balanceTrendMode = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                label = { Text(label) }
                            )
                        }
                    }

                    if (activeTrends.series.isEmpty()) {
                        Text(
                            text = "Create or unarchive an account to view running balance trends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        AccountBalanceTrendLineChart(
                            trends = activeTrends,
                            currencySymbol = report.currencySymbol,
                            gridColor = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // 3. Category Breakdown Donut Chart + Ranked Rows
        item {
            val isOutward = categoryChartMode == 0
            val rows = if (isOutward) report.outwardCategories else report.inwardCategories
            val totalForMode = if (isOutward) report.totalOutward else report.totalInward

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DonutLarge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Category Breakdown",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Outward", "Inward").forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = categoryChartMode == idx,
                                onClick = { categoryChartMode = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                label = { Text(label) }
                            )
                        }
                    }

                    if (rows.isEmpty()) {
                        Text(
                            text = "No ${if (isOutward) "outward" else "inward"} entries for ${report.displayMonth}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CategoryDonutChart(
                                rows = rows,
                                totalAmount = totalForMode,
                                currencySymbol = report.currencySymbol,
                                centerLabel = if (isOutward) "Outward" else "Inward",
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }

                        CategoryBreakdownRows(
                            rows = rows,
                            currencySymbol = report.currencySymbol
                        )
                    }
                }
            }
        }

        // 4. Tag Breakdown Card
        if (report.tagBreakdown.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Breakdown by Tag",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        report.tagBreakdown.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${row.tag}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${row.count} tagged entries",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (row.inwardTotal > 0.0) {
                                        Text(
                                            text = "+${Formatters.formatCompactAmount(row.inwardTotal, report.currencySymbol)}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = ledgerColors.inward
                                        )
                                    }
                                    if (row.outwardTotal > 0.0) {
                                        Text(
                                            text = "-${Formatters.formatCompactAmount(row.outwardTotal, report.currencySymbol)}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = ledgerColors.outward
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Proof Compliance Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Proof Audit Readiness",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    val total = report.transactionCount.coerceAtLeast(1)
                    ProofProgressRow(
                        label = "Payment Proofs Attached",
                        count = report.paymentProofCount,
                        total = report.transactionCount,
                        progress = if (report.transactionCount == 0) 0f else report.paymentProofCount.toFloat() / total,
                        barColor = MaterialTheme.colorScheme.primary
                    )
                    ProofProgressRow(
                        label = "Purchase Proofs Attached",
                        count = report.purchaseProofCount,
                        total = report.transactionCount,
                        progress = if (report.transactionCount == 0) 0f else report.purchaseProofCount.toFloat() / total,
                        barColor = ledgerColors.inward
                    )
                    Text(
                        text = "${report.bothProofsCount} of ${report.transactionCount} entries have both payment & purchase proofs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6. Account Summary Card
        if (report.accountBreakdown.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Account Summary",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        report.accountBreakdown.forEachIndexed { index, row ->
                            if (index > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(row.colorHex))
                                    )
                                    Column {
                                        Text(
                                            text = row.accountName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${row.transactionCount} entries",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+${Formatters.formatCompactAmount(row.inwardTotal, row.currencySymbol)} / -${Formatters.formatCompactAmount(row.outwardTotal, row.currencySymbol)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatAmount(row.netFlow, row.currencySymbol, includeSign = true),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (row.netFlow >= 0) ledgerColors.inward else ledgerColors.outward
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownRows(
    rows: List<CategoryReportRow>,
    currencySymbol: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            val catColor = parseHexColor(row.colorHex)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(catColor)
                        )
                        Text(
                            text = "${row.category} (${row.count})",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${Formatters.formatAmount(row.totalAmount, currencySymbol)} (${(row.shareFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
                LinearProgressIndicator(
                    progress = { row.shareFraction.coerceIn(0f, 1f) },
                    color = catColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

@Composable
private fun ProofProgressRow(
    label: String,
    count: Int,
    total: Int,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "$count / $total",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
