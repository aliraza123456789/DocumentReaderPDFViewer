package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pdf.alldocument.office.pdfreaderapp.core.ads.RewardedAdHelper
import com.pdf.alldocument.office.pdfreaderapp.core.database.InvoiceDocumentEntity
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProFeatureGateDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceHomeScreen(
    isPro: Boolean = false,
    rewardedAdHelper: RewardedAdHelper? = null,
    viewModel: InvoiceHomeViewModel = hiltViewModel(),
    onCreateNew: () -> Unit,
    onCreateWithTemplate: (Int) -> Unit,
    onEdit: (Long, String) -> Unit,
    onPreview: (Long) -> Unit,
    onNavigateToPremium: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    var pendingLockedTemplate by remember { mutableStateOf<TemplateStyle?>(null) }
    var isLoadingRewardedAd by remember { mutableStateOf(false) }

    LaunchedEffect(pendingLockedTemplate) {
        if (pendingLockedTemplate != null && !isPro) {
            rewardedAdHelper?.loadAd(context)
        }
    }

    pendingLockedTemplate?.let { tpl ->
        ProFeatureGateDialog(
            title = "Premium Invoice Template",
            description = "Template #${tpl.id} is a PRO template. Upgrade to PRO to unlock all templates, or watch 1 short ad to use it for this invoice.",
            showWatchAdOption = rewardedAdHelper != null && activity != null,
            isLoadingAd = isLoadingRewardedAd,
            onUpgradeToPro = onNavigateToPremium,
            onWatchRewardedAd = {
                if (activity != null && rewardedAdHelper != null) {
                    isLoadingRewardedAd = true
                    rewardedAdHelper.showRewardedAd(
                        activity = activity,
                        onRewardEarned = {
                            isLoadingRewardedAd = false
                            pendingLockedTemplate = null
                            onCreateWithTemplate(tpl.id)
                        },
                        onAdUnavailable = {
                            isLoadingRewardedAd = false
                            Toast.makeText(context, "Ad not ready right now. Please try again.", Toast.LENGTH_SHORT).show()
                        },
                        onAdDismissedWithoutReward = {
                            isLoadingRewardedAd = false
                        }
                    )
                }
            },
            onDismiss = { pendingLockedTemplate = null }
        )
    }

    val overdueTotal = remember(state.documents) {
        state.documents.filter { it.status == InvoiceStatus.OVERDUE.name }.sumOf { it.balanceDue }
    }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                title = {
                    Text(
                        text = if (state.totalCountForType == 0) "Templates" else "Invoices",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNew,
                shape = CircleShape,
                containerColor = BrandPrimary,
                contentColor = Color.White,
                modifier = Modifier.size(58.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Invoice", modifier = Modifier.size(28.dp))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBg)
                .padding(padding)
        ) {
            if (state.totalCountForType == 0) {
                var selectedTemplateTab by remember { mutableIntStateOf(0) }
                val filteredTemplates = remember(state.templates, selectedTemplateTab) {
                    filterTemplatesByTab(state.templates, selectedTemplateTab)
                }

                Text(
                    text = "Choose a template to create your first Invoice",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                TemplateCategoryTabs(
                    selectedTab = selectedTemplateTab,
                    onSelectTab = { selectedTemplateTab = it }
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 90.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredTemplates, key = { it.id }) { tpl ->
                        MiniInvoiceTemplateCard(
                            tpl = tpl,
                            selected = false,
                            isPro = isPro,
                            onClick = {
                                if (isPro || !tpl.vip) {
                                    onCreateWithTemplate(tpl.id)
                                } else {
                                    pendingLockedTemplate = tpl
                                }
                            }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Overview", fontSize = 14.sp, color = TextSecondary)
                    Text("All Time", fontSize = 14.sp, color = TextSecondary)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OverviewCard(
                        title = "Total Unpaid",
                        amount = InvoiceCalculator.formatMoney(state.totalDue, state.currencySymbol),
                        modifier = Modifier.weight(1f)
                    )
                    OverviewCard(
                        title = "Total Overdue",
                        amount = InvoiceCalculator.formatMoney(overdueTotal, state.currencySymbol),
                        modifier = Modifier.weight(1f)
                    )
                    OverviewCard(
                        title = "Total Paid",
                        amount = InvoiceCalculator.formatMoney(state.totalPaid, state.currencySymbol),
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        StatusFilterTab(
                            label = "All",
                            selected = state.selectedStatus == null,
                            onClick = { viewModel.selectStatus(null) }
                        )
                    }
                    items(InvoiceStatus.entries) { status ->
                        StatusFilterTab(
                            label = status.label,
                            selected = state.selectedStatus == status,
                            onClick = { viewModel.selectStatus(status) }
                        )
                    }
                }

                if (state.documents.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No matching invoices", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Text("Try selecting a different status filter", color = TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.documents, key = { it.id }) { doc ->
                            InvoiceListItemCard(
                                doc = doc,
                                onPreview = { onPreview(doc.id) },
                                onEdit = { onEdit(doc.id, doc.type) },
                                onDelete = { viewModel.deleteDocument(doc) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewCard(title: String, amount: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 80.dp),
        color = OverviewCardBg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, fontSize = 13.sp, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Text(amount, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StatusFilterTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) CardBg else Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        border = if (selected) null else BorderStroke(1.dp, Color(0x14090E36))
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) TextPrimary else TextTertiary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun InvoiceListItemCard(
    doc: InvoiceDocumentEntity,
    onPreview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview),
        color = CardBg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = doc.clientName.ifBlank { "Unknown Client" },
                        fontSize = 18.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = InvoiceCalculator.formatMoney(doc.totalAmount, doc.currencySymbol),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${doc.documentNumber} | ${InvoiceCalculator.formatDate(doc.issueDateMillis)}",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(status = doc.status)
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = TextSecondary)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Preview / Export") }, onClick = { menuExpanded = false; onPreview() })
                    DropdownMenuItem(text = { Text("Edit") }, onClick = { menuExpanded = false; onEdit() })
                    DropdownMenuItem(text = { Text("Delete", color = OverdueText) }, onClick = { menuExpanded = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val (bg, border, text) = when (status) {
        InvoiceStatus.PAID.name -> Triple(PaidBg, PaidBorder, PaidText)
        InvoiceStatus.PARTIAL.name -> Triple(PartialBg, PartialBorder, PartialText)
        InvoiceStatus.OVERDUE.name -> Triple(OverdueBg, OverdueBorder, OverdueText)
        else -> Triple(UnpaidBg, UnpaidBorder, UnpaidText)
    }
    Surface(
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = status.lowercase().replaceFirstChar { it.uppercase() },
                fontSize = 12.sp,
                color = text
            )
        }
    }
}

