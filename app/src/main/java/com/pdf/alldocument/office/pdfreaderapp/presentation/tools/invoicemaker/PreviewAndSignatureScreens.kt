package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.pdf.alldocument.office.pdfreaderapp.R
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProBadgePill
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProFeatureGateDialog
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewScreen(
    documentId: Long,
    isPro: Boolean = false,
    viewModel: PreviewViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onEdit: (Long, String) -> Unit,
    onChangeTemplate: (Long, Int) -> Unit,
    onAddSignature: (Long) -> Unit,
    onNavigateToPremium: () -> Unit = {}
) {
    LaunchedEffect(documentId) { viewModel.load(documentId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val doc = state.document
    var zoomed by remember { mutableStateOf(false) }
    var moreExpanded by remember { mutableStateOf(false) }
    var proGateFeature by remember { mutableStateOf<String?>(null) }

    proGateFeature?.let { featureName ->
        ProFeatureGateDialog(
            title = "$featureName is PRO",
            description = "Upgrade to Document Reader PRO to unlock $featureName, custom brand colors, and watermark-free exports.",
            onUpgradeToPro = onNavigateToPremium,
            onDismiss = { proGateFeature = null }
        )
    }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                title = {
                    Text(
                        text = doc?.documentNumber ?: "Preview",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                actions = {
                    Image(
                        painter = painterResource(R.drawable.icon_pro_king),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(24.dp)
                            .clickable { if (doc != null) onChangeTemplate(doc.id, doc.templateId) }
                    )
                }
            )
        },
        bottomBar = {
            if (doc != null) {
                // Exact replica of InvoiceResultActivity3 bottom sheet
                Surface(color = CardBg, shadowElevation = 6.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Due on ${InvoiceCalculator.formatDate(doc.dueDateMillis)}",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                            ResultStatusPill(
                                status = doc.status,
                                onClick = { viewModel.togglePaidStamp() }
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = InvoiceCalculator.formatMoney(doc.totalAmount, doc.currencySymbol),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = doc.clientName.ifBlank { "Unknown Client" },
                                fontSize = 14.sp,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Surface(
                                color = PageBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Ready to send",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    val pdf = InvoicePdfGenerator.generatePdf(context, doc, state.template)
                                    InvoicePdfGenerator.sharePdf(context, pdf)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Send ${doc.type.lowercase().replaceFirstChar { it.uppercase() }}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(14.dp))
                        // 5 Circular 44dp Action Buttons: Download, Share, Edit, Customize, More
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ResultActionCircle(R.drawable.result_action_download, "Download") {
                                scope.launch {
                                    val pdf = InvoicePdfGenerator.generatePdf(context, doc, state.template)
                                    Toast.makeText(context, "Saved: ${pdf.name}", Toast.LENGTH_SHORT).show()
                                }
                            }
                            ResultActionCircle(R.drawable.result_action_share, "Share") {
                                scope.launch {
                                    val pdf = InvoicePdfGenerator.generatePdf(context, doc, state.template)
                                    InvoicePdfGenerator.sharePdf(context, pdf)
                                }
                            }
                            ResultActionCircle(R.drawable.result_action_edit, "Edit") {
                                onEdit(doc.id, doc.type)
                            }
                            ResultActionCircle(R.drawable.result_action_customize, "Customize") {
                                onChangeTemplate(doc.id, doc.templateId)
                            }
                            Box {
                                ResultActionCircle(R.drawable.result_action_more, "More") {
                                    moreExpanded = true
                                }
                                DropdownMenu(expanded = moreExpanded, onDismissRequest = { moreExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Print PDF") },
                                        onClick = {
                                            moreExpanded = false
                                            scope.launch {
                                                val pdf = InvoicePdfGenerator.generatePdf(context, doc, state.template)
                                                InvoicePdfGenerator.printPdf(context, pdf, doc.documentNumber)
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(if (doc.showPaidStamp) "Hide Paid Stamp" else "Show Paid Stamp")
                                                if (!isPro) {
                                                    Spacer(Modifier.width(8.dp))
                                                    ProBadgePill()
                                                }
                                            }
                                        },
                                        onClick = {
                                            moreExpanded = false
                                            if (isPro) viewModel.togglePaidStamp()
                                            else proGateFeature = "PAID Stamp"
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Add / Edit Signature")
                                                if (!isPro) {
                                                    Spacer(Modifier.width(8.dp))
                                                    ProBadgePill()
                                                }
                                            }
                                        },
                                        onClick = {
                                            moreExpanded = false
                                            if (isPro) onAddSignature(doc.id)
                                            else proGateFeature = "Digital Signature"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (doc != null) {
            val tpl = state.template
            val themeColor = remember(doc.customThemeColor, tpl.themeColor) {
                parseColorSafe(doc.customThemeColor ?: tpl.themeColor, Color(0xFF59C2BC))
            }
            val topTextColor = remember(tpl.top.textColor) { parseColorSafe(tpl.top.textColor, Color(0xFF2C2D2F)) }
            val topTitleColor = remember(tpl.top.titleTextColor, tpl.top.titleThemeColor, themeColor) {
                if (tpl.top.titleThemeColor) themeColor else parseColorSafe(tpl.top.titleTextColor, themeColor)
            }
            val itemTextColor = remember(tpl.item.textColor) { parseColorSafe(tpl.item.textColor, Color(0xFF2C2D2F)) }
            val itemTitleColor = remember(tpl.item.titleTextColor) { parseColorSafe(tpl.item.titleTextColor, Color.White) }
            val zebraColor = remember(tpl.item.chartHightLightColor) { parseColorSafe(tpl.item.chartHightLightColor, themeColor.copy(alpha = 0.08f)) }
            val divColor = remember(tpl.dividerColor) { parseColorSafe(tpl.dividerColor, Color(0x33000000)) }

            val bgName = tpl.backgroundRes?.takeIf { it.isNotBlank() }
            val headName = tpl.top.headBgRes?.split(",")?.firstOrNull()?.takeIf { it.isNotBlank() && !it.startsWith("#") }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PageBg)
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (zoomed) 6.dp else 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(210f / 297f),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(2.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (bgName != null) {
                                Image(
                                    painter = rememberAsyncImagePainter("file:///android_asset/template_res/$bgName.webp"),
                                    contentDescription = null,
                                    contentScale = if (tpl.backAlign == 4) ContentScale.Crop else ContentScale.FillWidth,
                                    alignment = when (tpl.backAlign) {
                                        1 -> Alignment.TopStart
                                        3 -> Alignment.BottomEnd
                                        else -> Alignment.Center
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                // Header Area
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (headName != null) {
                                        Image(
                                            painter = rememberAsyncImagePainter("file:///android_asset/template_res/$headName.webp"),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    } else if (tpl.style == 2 || tpl.style == 6 || tpl.style == 7) {
                                        Box(modifier = Modifier.matchParentSize().background(themeColor))
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        if (tpl.style == 2 || tpl.style == 6 || tpl.style == 7) {
                                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                                doc.businessLogoPath?.let { logo ->
                                                    Image(
                                                        painter = rememberAsyncImagePainter(logo),
                                                        contentDescription = "Logo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .padding(end = 8.dp)
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                    )
                                                }
                                                Column {
                                                    Text(doc.businessName.ifBlank { "My Business" }, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    if (doc.businessEmail.isNotBlank()) Text(doc.businessEmail, color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
                                                    if (doc.businessPhone.isNotBlank()) Text(doc.businessPhone, color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
                                                    if (doc.businessAddress.isNotBlank()) Text(doc.businessAddress, color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
                                                    if (doc.businessWebsite.isNotBlank()) Text(doc.businessWebsite, color = Color.White.copy(alpha = 0.85f), fontSize = 7.5.sp)
                                                    val bizTax = listOf(doc.businessTaxName, doc.businessTaxNumber).filter { it.isNotBlank() }.joinToString(": ")
                                                    if (bizTax.isNotBlank()) Text(bizTax, color = Color.White.copy(alpha = 0.85f), fontSize = 7.5.sp)
                                                    if (doc.businessLicenseNumber.isNotBlank()) Text("Lic: ${doc.businessLicenseNumber}", color = Color.White.copy(alpha = 0.85f), fontSize = 7.5.sp)
                                                }
                                            }
                                            Text(doc.documentTitle.ifBlank { doc.type.uppercase() }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                                        } else {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(doc.documentTitle.ifBlank { doc.type.uppercase() }, color = topTitleColor, fontSize = 20.sp, fontWeight = FontWeight.Black)
                                                Spacer(Modifier.height(4.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    doc.businessLogoPath?.let { logo ->
                                                        Image(
                                                            painter = rememberAsyncImagePainter(logo),
                                                            contentDescription = "Logo",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .padding(end = 6.dp)
                                                                .size(28.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                        )
                                                    }
                                                    Column {
                                                        Text(doc.businessName.ifBlank { "My Business" }, color = topTextColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                        if (doc.businessEmail.isNotBlank()) Text(doc.businessEmail, color = topTextColor.copy(alpha = 0.8f), fontSize = 8.sp)
                                                        if (doc.businessPhone.isNotBlank()) Text(doc.businessPhone, color = topTextColor.copy(alpha = 0.8f), fontSize = 8.sp)
                                                        if (doc.businessAddress.isNotBlank()) Text(doc.businessAddress, color = topTextColor.copy(alpha = 0.8f), fontSize = 8.sp)
                                                        if (doc.businessWebsite.isNotBlank()) Text(doc.businessWebsite, color = topTextColor.copy(alpha = 0.8f), fontSize = 7.5.sp)
                                                        val bizTax = listOf(doc.businessTaxName, doc.businessTaxNumber).filter { it.isNotBlank() }.joinToString(": ")
                                                        if (bizTax.isNotBlank()) Text(bizTax, color = topTextColor.copy(alpha = 0.8f), fontSize = 7.5.sp)
                                                        if (doc.businessLicenseNumber.isNotBlank()) Text("Lic: ${doc.businessLicenseNumber}", color = topTextColor.copy(alpha = 0.8f), fontSize = 7.5.sp)
                                                    }
                                                }
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("${doc.type.uppercase()} #  ${doc.documentNumber}", color = topTextColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text("DATE  ${InvoiceCalculator.formatDate(doc.issueDateMillis)}", color = topTextColor, fontSize = 8.sp)
                                                Text("DUE DATE  ${InvoiceCalculator.formatDate(doc.dueDateMillis)}", color = topTextColor, fontSize = 8.sp)
                                                if (doc.poNumber.isNotBlank()) {
                                                    Text("P.O. #  ${doc.poNumber}", color = topTextColor, fontSize = 8.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    // BILL TO + Invoice Meta (when style 2/6/7)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("BILL TO", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                            Text(doc.clientName.ifBlank { "Unknown Client" }, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                            if (doc.clientEmail.isNotBlank()) Text(doc.clientEmail, fontSize = 8.sp, color = Color.DarkGray)
                                            if (doc.clientPhone.isNotBlank()) Text(doc.clientPhone, fontSize = 8.sp, color = Color.DarkGray)
                                            if (doc.clientAddress.isNotBlank()) Text(doc.clientAddress, fontSize = 8.sp, color = Color.DarkGray)
                                            val clientTax = listOf(doc.clientTaxName, doc.clientTaxNumber).filter { it.isNotBlank() }.joinToString(": ")
                                            if (clientTax.isNotBlank()) Text(clientTax, fontSize = 7.5.sp, color = Color.DarkGray)
                                            if (doc.clientLicenseNumber.isNotBlank()) Text("Lic: ${doc.clientLicenseNumber}", fontSize = 7.5.sp, color = Color.DarkGray)
                                            if (doc.clientShippingAddress.isNotBlank()) {
                                                Spacer(Modifier.height(3.dp))
                                                Text("SHIP TO", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                                Text(doc.clientShippingAddress, fontSize = 7.5.sp, color = Color.DarkGray)
                                            }
                                        }
                                        if (tpl.style == 2 || tpl.style == 6 || tpl.style == 7) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("${doc.type.uppercase()} #  ${doc.documentNumber}", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                                Text("DATE  ${InvoiceCalculator.formatDate(doc.issueDateMillis)}", fontSize = 8.sp, color = Color.DarkGray)
                                                Text("DUE DATE  ${InvoiceCalculator.formatDate(doc.dueDateMillis)}", fontSize = 8.sp, color = Color.DarkGray)
                                                if (doc.poNumber.isNotBlank()) {
                                                    Text("P.O. #  ${doc.poNumber}", fontSize = 8.sp, color = Color.DarkGray)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    // 5-Column Table matching original screenshot: Description | QTY | Price | Tax | Amount
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(themeColor)
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Description", color = itemTitleColor, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2.2f))
                                        Text("QTY", color = itemTitleColor, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                        Text("Price", color = itemTitleColor, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                                        Text("Tax", color = itemTitleColor, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                        Text("Amount", color = itemTitleColor, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
                                    }

                                    state.items.forEachIndexed { idx, item ->
                                        val lineTotal = item.quantity * item.unitPrice * (1.0 - item.discountPercent / 100.0)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (idx % 2 == 1) zebraColor else Color.Transparent)
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(2.2f)) {
                                                Text(item.name, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = itemTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                val subDesc = buildString {
                                                    if (item.description.isNotBlank()) append(item.description)
                                                    if (item.discountPercent > 0.0) {
                                                        if (isNotEmpty()) append(" â€¢ ")
                                                        append("Disc ${item.discountPercent.toString().removeSuffix(".0")}%")
                                                    }
                                                }
                                                if (subDesc.isNotBlank()) {
                                                    Text(subDesc, fontSize = 6.5.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            val qtyText = item.quantity.toString().removeSuffix(".0") + if (item.unit.isNotBlank()) " ${item.unit}" else ""
                                            Text(qtyText, fontSize = 7.5.sp, color = itemTextColor, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                            Text(InvoiceCalculator.formatMoney(item.unitPrice, doc.currencySymbol), fontSize = 7.5.sp, color = itemTextColor, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                                            Text("${item.taxRate.toString().removeSuffix(".0")}%", fontSize = 7.5.sp, color = itemTextColor, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                                            Text(InvoiceCalculator.formatMoney(lineTotal, doc.currencySymbol), fontSize = 7.5.sp, fontWeight = FontWeight.Medium, color = itemTextColor, textAlign = TextAlign.End, modifier = Modifier.weight(1.0f))
                                        }
                                        HorizontalDivider(color = divColor, thickness = 0.5.dp)
                                    }

                                    Spacer(Modifier.height(10.dp))

                                    // Right-aligned Totals + BALANCE DUE block
                                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                                        A4SummaryRow("Subtotal", InvoiceCalculator.formatMoney(doc.subtotal, doc.currencySymbol), itemTextColor)
                                        if (doc.discountAmount > 0) {
                                            A4SummaryRow("Discount", "-${InvoiceCalculator.formatMoney(doc.discountAmount, doc.currencySymbol)}", itemTextColor)
                                        }
                                        if (doc.taxAmount > 0) {
                                            A4SummaryRow(doc.taxLabel, InvoiceCalculator.formatMoney(doc.taxAmount, doc.currencySymbol), itemTextColor)
                                        }
                                        if (doc.shippingAmount > 0) {
                                            A4SummaryRow("Shipping", InvoiceCalculator.formatMoney(doc.shippingAmount, doc.currencySymbol), itemTextColor)
                                        }
                                        A4SummaryRow("Total", InvoiceCalculator.formatMoney(doc.totalAmount, doc.currencySymbol), itemTextColor, bold = true)
                                        if (doc.paidAmount > 0) {
                                            A4SummaryRow("Paid", InvoiceCalculator.formatMoney(doc.paidAmount, doc.currencySymbol), itemTextColor)
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .background(if (tpl.item.itemBottomBlock) themeColor else Color.Transparent)
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("BALANCE DUE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (tpl.item.itemBottomBlock) itemTitleColor else itemTextColor)
                                            Text(InvoiceCalculator.formatMoney(doc.balanceDue, doc.currencySymbol), fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (tpl.item.itemBottomBlock) itemTitleColor else itemTextColor)
                                        }
                                    }

                                    Spacer(Modifier.weight(1f))

                                    // Bottom: Payment Method, Terms/Notes & Signature
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (doc.paymentMethod.isNotBlank()) {
                                                Text("Payment Method", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = itemTextColor)
                                                Text(doc.paymentMethod, fontSize = 7.sp, color = Color.DarkGray, maxLines = 2)
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            if (doc.terms.isNotBlank() || doc.notes.isNotBlank()) {
                                                Text("Terms or Notes", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = itemTextColor)
                                                if (doc.terms.isNotBlank()) Text(doc.terms, fontSize = 7.sp, color = Color.DarkGray, maxLines = 2)
                                                if (doc.notes.isNotBlank()) Text(doc.notes, fontSize = 7.sp, color = Color.DarkGray, maxLines = 2)
                                            }
                                        }
                                        doc.signaturePath?.let { sigPath ->
                                            if (File(sigPath).exists()) {
                                                Image(
                                                    painter = rememberAsyncImagePainter(File(sigPath)),
                                                    contentDescription = "Signature",
                                                    modifier = Modifier
                                                        .width(72.dp)
                                                        .height(34.dp),
                                                    contentScale = ContentScale.Fit
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (doc.showPaidStamp) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .rotate(-22f),
                                    color = Color.Transparent,
                                    border = BorderStroke(2.5.dp, Color(0xC866BF3F)),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        "Paid",
                                        color = Color(0xC866BF3F),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 22.sp,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating 30dp Zoom Button matching activity_preview.xml
                Surface(
                    onClick = { zoomed = !zoomed },
                    shape = CircleShape,
                    color = CardBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 16.dp, end = 16.dp)
                        .size(30.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.preview_action_zoom),
                        contentDescription = "Zoom",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun A4SummaryRow(label: String, value: String, color: Color, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth(0.55f)
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 7.5.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color)
        Text(value, fontSize = 7.5.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = color)
    }
}

@Composable
private fun ResultActionCircle(iconRes: Int, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Surface(
            color = PageBg,
            shape = CircleShape,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = TextPrimary)
    }
}

@Composable
private fun ResultStatusPill(status: String, onClick: () -> Unit) {
    val (bg, border, text) = when (status) {
        InvoiceStatus.PAID.name -> Triple(PaidBg, PaidBorder, PaidText)
        InvoiceStatus.PARTIAL.name -> Triple(PartialBg, PartialBorder, PartialText)
        InvoiceStatus.OVERDUE.name -> Triple(OverdueBg, OverdueBorder, OverdueText)
        else -> Triple(UnpaidBg, UnpaidBorder, UnpaidText)
    }
    Surface(
        onClick = onClick,
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.height(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 6.dp)
        ) {
            Text(
                text = status.lowercase().replaceFirstChar { it.uppercase() },
                fontSize = 12.sp,
                color = text
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = text, modifier = Modifier.size(16.dp))
        }
    }
}

private fun parseColorSafe(hex: String?, fallback: Color): Color {
    return try {
        if (hex.isNullOrBlank()) fallback else Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureScreen(
    onSaved: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    val currentStroke = remember { mutableStateListOf<Offset>() }
    val canvasSize = remember { androidx.compose.runtime.mutableStateOf(IntSize(600, 300)) }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                title = { Text("Draw Signature", color = TextPrimary, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .border(1.dp, Border10, RoundedCornerShape(12.dp))
                    .onSizeChanged { canvasSize.value = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset -> currentStroke.add(offset) },
                            onDrag = { change, _ ->
                                change.consume()
                                currentStroke.add(change.position)
                            },
                            onDragEnd = {
                                if (currentStroke.isNotEmpty()) {
                                    strokes.add(currentStroke.toList())
                                    currentStroke.clear()
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    fun drawPoints(pts: List<Offset>) {
                        if (pts.size < 2) return
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            pts.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, Color.Black, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    strokes.forEach { drawPoints(it) }
                    drawPoints(currentStroke)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { strokes.clear(); currentStroke.clear() },
                    modifier = Modifier.weight(1f)
                ) { Text("Clear") }

                Button(
                    onClick = {
                        val w = canvasSize.value.width.coerceAtLeast(300)
                        val h = canvasSize.value.height.coerceAtLeast(150)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = AndroidCanvas(bmp)
                        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.BLACK
                            style = AndroidPaint.Style.STROKE
                            strokeWidth = 6f
                            strokeCap = AndroidPaint.Cap.ROUND
                            strokeJoin = AndroidPaint.Join.ROUND
                        }
                        strokes.forEach { pts ->
                            if (pts.size >= 2) {
                                val p = AndroidPath().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                canvas.drawPath(p, paint)
                            }
                        }
                        val outFile = File(context.filesDir, "sig_${System.currentTimeMillis()}.png")
                        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        onSaved(outFile.absolutePath)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary),
                    modifier = Modifier.weight(1f)
                ) { Text("Save Signature") }
            }
        }
    }
}

