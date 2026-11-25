package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.pdf.alldocument.office.pdfreaderapp.R
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProBadgePill
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProFeatureGateDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorScreen(
    documentId: Long,
    documentType: DocumentType,
    initialTemplateId: Int = 10001,
    isPro: Boolean = false,
    viewModel: DocumentEditorViewModel,
    onBack: () -> Unit,
    onOpenPreview: (Long) -> Unit,
    onOpenTemplates: (Long, Int) -> Unit,
    onOpenSignature: (Long) -> Unit = {},
    onOpenInvoiceInfo: () -> Unit = {},
    onOpenBusinessInfo: () -> Unit = {},
    onOpenAddClient: () -> Unit = {},
    onOpenAddItems: () -> Unit = {},
    onOpenTax: () -> Unit = {},
    onOpenPayments: () -> Unit = {},
    onOpenPaymentMethod: () -> Unit = {},
    onOpenTermsNotes: () -> Unit = {},
    onNavigateToPremium: () -> Unit = {}
) {
    LaunchedEffect(documentId, documentType, initialTemplateId) {
        val current = viewModel.uiState.value
        if (current.isLoading || current.documentId != documentId || current.type != documentType) {
            viewModel.load(documentId, documentType, initialTemplateId)
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showDiscountDialog by remember { mutableStateOf(false) }
    var showShippingDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var proGateFeature by remember { mutableStateOf<String?>(null) }

    proGateFeature?.let { featureName ->
        ProFeatureGateDialog(
            title = "$featureName is PRO",
            description = "Upgrade to Document Reader PRO to unlock $featureName, custom brand colors, and watermark-free exports.",
            onUpgradeToPro = onNavigateToPremium,
            onDismiss = { proGateFeature = null }
        )
    }

    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.addAttachment(uri.toString())
        }
    }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                title = {
                    Text(
                        text = "${if (state.documentId == 0L) "New" else "Edit"} ${state.type.label}",
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = CardBg) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = Border10, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !state.isSaving,
                            onClick = { viewModel.save { savedId -> onOpenPreview(savedId) } },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(120.dp)
                                .height(56.dp)
                        ) {
                            Text("Preview", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                        Button(
                            enabled = !state.isSaving,
                            onClick = { viewModel.save { savedId -> onOpenPreview(savedId) } },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                        ) {
                            Text(if (state.isSaving) "Saving..." else "Save", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBg)
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Invoice Info
            item {
                EditorCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenInvoiceInfo() }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.documentNumber, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Due on ${InvoiceCalculator.formatDate(state.dueDateMillis)}" + if (state.poNumber.isNotBlank()) "  â€¢  PO #${state.poNumber}" else "",
                                fontSize = 14.sp,
                                color = TextSecondary
                            )
                        }
                        Image(painterResource(R.drawable.ic_arrow_black4), contentDescription = null, modifier = Modifier.size(24.dp))
                    }
                }
            }

            // 2. Templates
            item {
                EditorCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .clickable {
                                viewModel.save { savedId -> onOpenTemplates(savedId, state.templateId) }
                            }
                            .padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(painterResource(R.drawable.ic_input_template), contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("Templates", fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 56.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, Border10, RoundedCornerShape(4.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter("file:///android_asset/template_res/tem_back_${state.templateId}.webp"),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text("#${state.templateId}", fontSize = 8.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                        Image(painterResource(R.drawable.ic_arrow_black4), contentDescription = null, modifier = Modifier.size(24.dp))
                    }
                }
            }

            // 3. Bill From & Bill To
            item {
                EditorCard {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBusinessInfo() }
                                .padding(horizontal = 15.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(painterResource(R.drawable.ic_input_from), contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bill From", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(state.businessName.ifBlank { "Add Business Info" }, fontSize = 14.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (state.businessEmail.isNotBlank()) {
                                    Text(state.businessEmail, fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Image(painterResource(R.drawable.ic_input_add_b), contentDescription = null, modifier = Modifier.size(24.dp))
                        }

                        HorizontalDivider(color = Border10, thickness = 0.5.dp, modifier = Modifier.padding(start = 65.dp, end = 15.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAddClient() }
                                .padding(horizontal = 15.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(painterResource(R.drawable.ic_input_bill_to), contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bill To", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(state.clientName.ifBlank { "Add Client" }, fontSize = 14.sp, color = if (state.clientName.isBlank()) TextSecondary else TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (state.clientEmail.isNotBlank()) {
                                    Text(state.clientEmail, fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Image(painterResource(R.drawable.ic_input_add_b), contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }

            // 4. Items & Subtotal
            item {
                EditorCard {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAddItems() }
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(painterResource(R.drawable.input_invoice_item_img), contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Items", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (state.lineItems.isEmpty()) "Add Items" else "${state.lineItems.size} item(s) added",
                                    fontSize = 14.sp,
                                    color = TextSecondary
                                )
                            }
                            Image(painterResource(R.drawable.ic_input_add_b), contentDescription = null, modifier = Modifier.size(24.dp))
                        }

                        if (state.lineItems.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x0A090E36))
                            ) {
                                state.lineItems.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.Medium, color = TextPrimary, fontSize = 15.sp)
                                            Text(
                                                "${item.quantity} x ${InvoiceCalculator.formatMoney(item.unitPrice, state.currencySymbol)}",
                                                fontSize = 13.sp,
                                                color = TextSecondary
                                            )
                                        }
                                        Text(
                                            InvoiceCalculator.formatMoney(item.quantity * item.unitPrice, state.currencySymbol),
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        IconButton(onClick = { viewModel.removeLineItem(item.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        TicketDashedDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtotal", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(
                                InvoiceCalculator.formatMoney(state.totals.subtotal, state.currencySymbol),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // 5. Adjustments (collapsible inner card matching Screenshot 8) & Total
            item {
                var adjustmentsExpanded by remember { mutableStateOf(true) }
                EditorCard {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable { adjustmentsExpanded = !adjustmentsExpanded }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(14.dp))
                            Text("Adjustment", fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                            Icon(
                                if (adjustmentsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = adjustmentsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x0A090E36))
                            ) {
                                EditorIconRow(
                                    iconRes = R.drawable.ic_input_discount,
                                    title = "Discount",
                                    value = "-${InvoiceCalculator.formatMoney(state.totals.discountAmount, state.currencySymbol)}",
                                    onClick = { showDiscountDialog = true }
                                )
                                HorizontalDivider(color = Border10, modifier = Modifier.padding(horizontal = 16.dp))
                                EditorIconRow(
                                    iconRes = R.drawable.ic_input_tax,
                                    title = state.taxLabel,
                                    value = InvoiceCalculator.formatMoney(state.totals.taxAmount, state.currencySymbol),
                                    onClick = { onOpenTax() }
                                )
                                HorizontalDivider(color = Border10, modifier = Modifier.padding(horizontal = 16.dp))
                                EditorIconRow(
                                    iconRes = R.drawable.ic_input_shipping,
                                    title = "Shipping",
                                    value = InvoiceCalculator.formatMoney(state.shippingAmount, state.currencySymbol),
                                    onClick = { showShippingDialog = true }
                                )
                            }
                        }

                        TicketDashedDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(
                                InvoiceCalculator.formatMoney(state.totals.total, state.currencySymbol),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // 6. Payments & Balance Due
            item {
                EditorCard {
                    Column {
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_paid,
                            title = "Payments",
                            value = InvoiceCalculator.formatMoney(state.totals.paidAmount, state.currencySymbol),
                            onClick = { onOpenPayments() }
                        )

                        TicketDashedDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Balance Due", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(
                                InvoiceCalculator.formatMoney(state.totals.balanceDue, state.currencySymbol),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary
                            )
                        }
                    }
                }
            }

            // 7. Currency, Payment Method, Signature, Terms/Notes
            item {
                EditorCard {
                    Column {
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_currency,
                            title = "Currency",
                            value = "${state.currencyCode} (${state.currencySymbol})",
                            onClick = { showCurrencyDialog = true }
                        )
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_payment,
                            title = "Payment Method",
                            value = state.paymentMethod,
                            onClick = { onOpenPaymentMethod() }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clickable {
                                    if (isPro) {
                                        viewModel.save { savedId -> onOpenSignature(savedId) }
                                    } else {
                                        proGateFeature = "Digital Signature"
                                    }
                                }
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(painterResource(R.drawable.ic_input_signature2), contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(14.dp))
                            Text("Signature", fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (!isPro) {
                                ProBadgePill(modifier = Modifier.padding(end = 6.dp))
                            }
                            state.signaturePath?.let { path ->
                                if (File(path).exists()) {
                                    Image(
                                        painter = rememberAsyncImagePainter(File(path)),
                                        contentDescription = null,
                                        modifier = Modifier.size(width = 72.dp, height = 36.dp)
                                    )
                                }
                            }
                            Image(painterResource(R.drawable.ic_arrow_black4), contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_note,
                            title = "Terms or Notes",
                            value = if (state.notes.isNotBlank() || state.terms.isNotBlank()) "Added" else "",
                            onClick = { onOpenTermsNotes() }
                        )
                    }
                }
            }

            // 8. Attachments
            item {
                EditorCard {
                    Column {
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_add_b,
                            title = "Attachments",
                            value = if (state.attachments.isNotEmpty()) "${state.attachments.size} file(s)" else "",
                            onClick = { attachmentPicker.launch("image/*") }
                        )
                        if (state.attachments.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.attachments) { uri ->
                                    Box(modifier = Modifier.size(64.dp)) {
                                        Image(
                                            painter = rememberAsyncImagePainter(uri),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeAttachment(uri) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. Mark As & Show Paid Stamp
            item {
                EditorCard {
                    Column {
                        EditorIconRow(
                            iconRes = R.drawable.ic_input_mark_as,
                            title = "Mark as",
                            value = state.status.label,
                            onClick = { showStatusDialog = true }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clickable {
                                    if (isPro) viewModel.togglePaidStamp(!state.showPaidStamp)
                                    else proGateFeature = "PAID Stamp"
                                }
                                .padding(start = 16.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(painterResource(R.drawable.more_ic_paid_input), contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(14.dp))
                            Text("Show Paid Stamp", fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                            if (!isPro) {
                                ProBadgePill(modifier = Modifier.padding(end = 8.dp))
                            }
                            Switch(
                                checked = state.showPaidStamp,
                                onCheckedChange = { enabled ->
                                    if (isPro) viewModel.togglePaidStamp(enabled)
                                    else proGateFeature = "PAID Stamp"
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = BrandPrimary)
                            )
                        }
                    }
                }
            }

            // 10. Delete Invoice (del_layout)
            if (state.documentId > 0L) {
                item {
                    EditorCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable { showDeleteDialog = true },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = OverdueText, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Delete ${state.type.label}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = OverdueText)
                        }
                    }
                }
            }
        }
    }

    // Dialogs (Discount, Shipping, Currency, Mark As, Delete â€” matching s2.* dialogs)
    if (showDiscountDialog) {
        var dType by remember { mutableStateOf(state.discountType) }
        var discount by remember { mutableStateOf(state.discountValue.toString()) }
        AlertDialog(
            onDismissRequest = { showDiscountDialog = false },
            title = { Text("Discount") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = dType == DiscountType.PERCENT, onClick = { dType = DiscountType.PERCENT }, label = { Text("Percent (%)") })
                        FilterChip(selected = dType == DiscountType.FIXED, onClick = { dType = DiscountType.FIXED }, label = { Text("Fixed (${state.currencySymbol})") })
                    }
                    OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount Value") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.updateDiscount(dType, discount.toDoubleOrNull() ?: 0.0); showDiscountDialog = false }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showDiscountDialog = false }) { Text("Cancel") } }
        )
    }

    if (showShippingDialog) {
        var shipping by remember { mutableStateOf(state.shippingAmount.toString()) }
        AlertDialog(
            onDismissRequest = { showShippingDialog = false },
            title = { Text("Shipping") },
            text = {
                OutlinedTextField(value = shipping, onValueChange = { shipping = it }, label = { Text("Shipping Fee (${state.currencySymbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            },
            confirmButton = {
                Button(onClick = { viewModel.updateShipping(shipping.toDoubleOrNull() ?: 0.0); showShippingDialog = false }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showShippingDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCurrencyDialog) {
        var query by remember { mutableStateOf("") }
        val filteredCurrencies = remember(state.currencies, query) {
            state.currencies.filter { query.isBlank() || it.code.contains(query, true) || it.name.contains(query, true) }
        }
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Select Currency") },
            text = {
                Column {
                    OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search currency...") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(filteredCurrencies) { cur ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateCurrency(cur.code, cur.symbol)
                                        showCurrencyDialog = false
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${cur.code} - ${cur.name}")
                                Text(cur.symbol, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCurrencyDialog = false }) { Text("Close") } }
        )
    }

    if (showStatusDialog) {
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text("Mark As") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InvoiceStatus.entries.forEach { st ->
                        OutlinedButton(
                            onClick = { viewModel.updateStatus(st); showStatusDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(st.label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStatusDialog = false }) { Text("Close") } }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${state.type.label}?") },
            text = { Text("Are you sure you want to delete ${state.documentNumber}?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = OverdueText),
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteCurrentDocument { onBack() }
                    }
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EditorCard(content: @Composable () -> Unit) {
    Surface(
        color = CardBg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
        content = content
    )
}

@Composable
private fun EditorIconRow(
    iconRes: Int,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, fontSize = 15.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(4.dp))
        }
        Image(painterResource(R.drawable.ic_arrow_black4), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun EditorVectorRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        if (value.isNotBlank()) {
            Text(value, fontSize = 15.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(4.dp))
        }
        Image(painterResource(R.drawable.ic_arrow_black4), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun TicketDashedDivider() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val r = size.height / 2f
        drawCircle(color = PageBg, radius = r, center = Offset(0f, r))
        drawCircle(color = PageBg, radius = r, center = Offset(size.width, r))
        drawLine(
            color = Color(0x22090E36),
            start = Offset(r + 6f, r),
            end = Offset(size.width - r - 6f, r),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    }
}

