package com.pdf.alldocument.office.pdfreaderapp.presentation.tools

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Portrait
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pdf.alldocument.office.pdfreaderapp.R
import kotlinx.coroutines.launch

// Tactile spring press animation
fun Modifier.tactileClick(onClick: () -> Unit): Modifier = composed {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactileScale"
    )
    this
        .scale(scale)
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    isPressed = true
                    tryAwaitRelease()
                    isPressed = false
                },
                onTap = { onClick() }
            )
        }
}

/**
 * Custom scrollbar drawn directly on content, giving immediate visual feedback
 * that the screen can be scrolled and displaying current scroll position.
 */
fun Modifier.drawVerticalScrollbar(
    state: ScrollState,
    color: Color = Color(0xFF94A3B8).copy(alpha = 0.55f),
    width: Dp = 4.dp
): Modifier = drawWithContent {
    drawContent()

    val totalHeight = state.maxValue + size.height
    if (totalHeight > size.height && state.maxValue > 0) {
        val scrollbarHeight = (size.height * (size.height / totalHeight)).coerceIn(36.dp.toPx(), size.height / 2)
        val scrollbarY = (state.value.toFloat() / state.maxValue.toFloat()) * (size.height - scrollbarHeight)

        drawRoundRect(
            color = color,
            topLeft = Offset(size.width - width.toPx() - 2.dp.toPx(), scrollbarY),
            size = Size(width.toPx(), scrollbarHeight),
            cornerRadius = CornerRadius(width.toPx() / 2, width.toPx() / 2)
        )
    }
}

/**
 * Horizontal quick jump category pills so users immediately see all sections
 * available on the tools screen and can tap any pill to jump right to it.
 */
@Composable
private fun ToolsCategoryTabs(
    activeCategory: String,
    onCategoryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = remember {
        listOf(
            "All" to "✨ All",
            "PDF Tools" to "📄 PDF Tools",
            "Sign" to "✍️ Sign PDF",
            "Convert" to "🔄 Convert",
            "Scan" to "📷 Scan",
            "AI" to "🤖 AI Reading"
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        categories.forEach { (key, label) ->
            val isSelected = activeCategory == key
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onCategoryClick(key) },
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0))
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else Color(0xFF475569),
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private data class SquircleToolItem(
    val title: String,
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color,
    val badge: String? = null,
    val onClick: () -> Unit
)

@Composable
private fun SectionHeader(
    title: String,
    countLabel: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            color = Color(0xFF0F172A)
        )
        if (countLabel != null) {
            Text(
                text = countLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
private fun SquircleToolGrid(
    items: List<SquircleToolItem>,
    columns: Int = 4
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                rowItems.forEach { tool ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .tactileClick(onClick = tool.onClick),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 3.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.TopEnd,
                                modifier = Modifier.width(62.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .align(Alignment.Center)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tool.containerColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.title,
                                        tint = tool.iconTint,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }

                                if (tool.badge != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-5).dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF10B981))
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    ) {
                                        Text(
                                            text = tool.badge,
                                            color = Color.White,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.2.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(7.dp))
                            Text(
                                text = tool.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1E293B),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsHomeScreen(
    onNavigateToMerge: () -> Unit,
    onNavigateToSign: (String, String) -> Unit,
    onNavigateToOrganize: (String, String) -> Unit,
    onNavigateToTextToPdf: () -> Unit = {},
    onNavigateToPdfToImage: () -> Unit = {},
    onNavigateToPdfToLongImage: () -> Unit = {},
    onNavigateToLockPdf: () -> Unit = {},
    onNavigateToUnlockPdf: () -> Unit = {},
    onNavigateToSplitPdf: () -> Unit = {},
    onNavigateToImageToPdf: () -> Unit = {},
    onNavigateToScanToPdf: () -> Unit = {},
    onNavigateToImageToText: () -> Unit = {},
    onNavigateToIdCardScanner: () -> Unit = {},
    onNavigateToIdPhotoMaker: () -> Unit = {},
    onNavigateToAiReading: () -> Unit = {},
    onNavigateToScanToExcel: () -> Unit = {},
    onNavigateToOfficeToPdf: () -> Unit = {},
    onNavigateToWordToPdf: () -> Unit = {},
    onNavigateToPdfToWord: () -> Unit = {},
    onNavigateToCompress: () -> Unit = {},
    onNavigateToEditPdf: () -> Unit = {},
    onNavigateToInvoiceMaker: () -> Unit = {},
    onNavigateToCvMaker: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val onSendFeedback: () -> Unit = remember(context) {
        {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@example.com")
                putExtra(Intent.EXTRA_SUBJECT, "App Feedback / Feature Request")
            }
            try {
                context.startActivity(Intent.createChooser(intent, "Send Feedback"))
            } catch (_: Exception) {
            }
        }
    }

    // Convert Tools (10 items - unified modern vector icons + matching pastel squircles)
    val convertItems = remember {
        listOf(
            SquircleToolItem("Image to PDF", Icons.Rounded.Image, Color(0xFFFFF1F2), Color(0xFFE11D48), onClick = onNavigateToImageToPdf),
            SquircleToolItem("Scan to PDF", Icons.Rounded.DocumentScanner, Color(0xFFECFEFF), Color(0xFF0891B2), onClick = onNavigateToScanToPdf),
            SquircleToolItem("Word to PDF", Icons.Rounded.Article, Color(0xFFEFF6FF), Color(0xFF2563EB), onClick = onNavigateToWordToPdf),
            SquircleToolItem("PDF to Word", Icons.Rounded.Description, Color(0xFFEEF2FF), Color(0xFF4F46E5), onClick = onNavigateToPdfToWord),
            SquircleToolItem("PDF to Image", Icons.Rounded.PhotoLibrary, Color(0xFFFFF1F2), Color(0xFFF43F5E), onClick = onNavigateToPdfToImage),
            SquircleToolItem("Image to Text", Icons.Rounded.TextFields, Color(0xFFFAF5FF), Color(0xFF9333EA), onClick = onNavigateToImageToText),
            SquircleToolItem("Excel to PDF", Icons.Rounded.TableChart, Color(0xFFF0FDF4), Color(0xFF16A34A), onClick = onNavigateToOfficeToPdf),
            SquircleToolItem("PPT to PDF", Icons.Rounded.Slideshow, Color(0xFFFFF7ED), Color(0xFFEA580C), onClick = onNavigateToOfficeToPdf),
            SquircleToolItem("Text to PDF", Icons.Rounded.Notes, Color(0xFFF5F3FF), Color(0xFF7C3AED), onClick = onNavigateToTextToPdf),
            SquircleToolItem("PDF to Long\nImage", Icons.Rounded.ViewStream, Color(0xFFFEF2F2), Color(0xFFDC2626), onClick = onNavigateToPdfToLongImage)
        )
    }

    // PDF Tools (10 items - unified modern vector icons + matching pastel squircles)
    val pdfTools = remember {
        listOf(
            SquircleToolItem("Invoice Maker", Icons.Rounded.ReceiptLong, Color(0xFFF0FDF4), Color(0xFF16A34A), onClick = onNavigateToInvoiceMaker),
            SquircleToolItem("CV Maker", Icons.Rounded.Badge, Color(0xFFF0F9FF), Color(0xFF0284C7), onClick = onNavigateToCvMaker),
            SquircleToolItem("Sign PDF", Icons.Rounded.Draw, Color(0xFFECFDF5), Color(0xFF059669), badge = "NEW", onClick = { onNavigateToSign("", "Sign PDF") }),
            SquircleToolItem("Merge PDF", Icons.Rounded.MergeType, Color(0xFFFFFBEB), Color(0xFFD97706), onClick = onNavigateToMerge),
            SquircleToolItem("Split PDF", Icons.Rounded.ContentCut, Color(0xFFFFF1F2), Color(0xFFE11D48), onClick = onNavigateToSplitPdf),
            SquircleToolItem("Edit PDF", Icons.Rounded.EditNote, Color(0xFFEEF2FF), Color(0xFF4F46E5), onClick = onNavigateToEditPdf),
            SquircleToolItem("Compress PDF", Icons.Rounded.Compress, Color(0xFFECFEFF), Color(0xFF0891B2), onClick = onNavigateToCompress),
            SquircleToolItem("Lock PDF", Icons.Rounded.Lock, Color(0xFFFFFBEB), Color(0xFFB45309), onClick = onNavigateToLockPdf),
            SquircleToolItem("Unlock PDF", Icons.Rounded.LockOpen, Color(0xFFF0FDF4), Color(0xFF15803D), onClick = onNavigateToUnlockPdf),
            SquircleToolItem("Change PDF\nPages Order", Icons.Rounded.SwapVert, Color(0xFFF5F3FF), Color(0xFF7C3AED), onClick = { onNavigateToOrganize("", "Change PDF Pages Order") })
        )
    }

    // Scan Tools (4 items - unified modern vector icons + matching pastel squircles)
    val scanTools = remember {
        listOf(
            SquircleToolItem("ID Card", Icons.Rounded.CreditCard, Color(0xFFECFEFF), Color(0xFF0E7490), onClick = onNavigateToIdCardScanner),
            SquircleToolItem("Scan to PDF", Icons.Rounded.QrCodeScanner, Color(0xFFFFF1F2), Color(0xFFBE123C), onClick = onNavigateToScanToPdf),
            SquircleToolItem("ID Photo Maker", Icons.Rounded.Portrait, Color(0xFFEFF6FF), Color(0xFF1D4ED8), onClick = onNavigateToIdPhotoMaker),
            SquircleToolItem("Scan to Excel", Icons.Rounded.GridOn, Color(0xFFF0FDF4), Color(0xFF15803D), onClick = onNavigateToScanToExcel)
        )
    }

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var aiY by remember { mutableFloatStateOf(0f) }
    var convertY by remember { mutableFloatStateOf(0f) }
    var pdfToolsY by remember { mutableFloatStateOf(0f) }
    var scanY by remember { mutableFloatStateOf(0f) }

    val activeCategory = remember(scrollState.value, convertY, pdfToolsY, scanY) {
        val currentScroll = scrollState.value + 120
        when {
            scanY > 0 && currentScroll >= scanY -> "Scan"
            pdfToolsY > 0 && currentScroll >= pdfToolsY -> "PDF Tools"
            convertY > 0 && currentScroll >= convertY -> "Convert"
            aiY > 0 && currentScroll >= aiY -> "AI"
            else -> "All"
        }
    }

    val onCategoryClick: (String) -> Unit = { category ->
        when (category) {
            "Sign" -> onNavigateToSign("", "Sign PDF")
            "All" -> coroutineScope.launch { scrollState.animateScrollTo(0) }
            "PDF Tools" -> coroutineScope.launch { scrollState.animateScrollTo((pdfToolsY.toInt() - 10).coerceAtLeast(0)) }
            "Convert" -> coroutineScope.launch { scrollState.animateScrollTo((convertY.toInt() - 10).coerceAtLeast(0)) }
            "Scan" -> coroutineScope.launch { scrollState.animateScrollTo((scanY.toInt() - 10).coerceAtLeast(0)) }
            "AI" -> coroutineScope.launch { scrollState.animateScrollTo(aiY.toInt().coerceAtLeast(0)) }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PDF Tools",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color(0xFF0F172A)
                        )

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                            modifier = Modifier.tactileClick { onNavigateToSign("", "Sign PDF") }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.signpdf),
                                    contentDescription = "Sign PDF",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Sign PDF",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                    }

                    // Horizontal quick-jump category pills
                    ToolsCategoryTabs(
                        activeCategory = activeCategory,
                        onCategoryClick = onCategoryClick
                    )

                    HorizontalDivider(
                        color = Color(0xFFF1F5F9),
                        thickness = 1.dp
                    )
                }
            }
        },
        containerColor = Color.White
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .drawVerticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // ================= 1. AI FEATURES (sleek compact horizontal banner) =================
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { aiY = it.positionInParent().y }
                        .tactileClick(onClick = onNavigateToAiReading),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color(0xFFC7D2FE))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFEEF2FF),
                                        Color(0xFFE0E7FF)
                                    )
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "AI Reading",
                                        tint = Color(0xFF4F46E5),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "AI Reading",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF4F46E5).copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "AI",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF4338CA),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Clarifying Your Content",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF475569)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF4F46E5),
                                modifier = Modifier.tactileClick(onClick = onNavigateToAiReading)
                            ) {
                                Text(
                                    text = "Use",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ================= 2. CONVERT =================
                SectionHeader(
                    title = "Convert",
                    countLabel = "${convertItems.size} tools",
                    modifier = Modifier.onGloballyPositioned { convertY = it.positionInParent().y }
                )

                SquircleToolGrid(items = convertItems, columns = 4)

                Spacer(modifier = Modifier.height(24.dp))

                // ================= 3. PDF TOOLS =================
                SectionHeader(
                    title = "PDF Tools",
                    countLabel = "${pdfTools.size} tools",
                    modifier = Modifier.onGloballyPositioned { pdfToolsY = it.positionInParent().y }
                )

                SquircleToolGrid(items = pdfTools, columns = 4)

                Spacer(modifier = Modifier.height(24.dp))

                // ================= 4. SCAN =================
                SectionHeader(
                    title = "Scan",
                    countLabel = "${scanTools.size} tools",
                    modifier = Modifier.onGloballyPositioned { scanY = it.positionInParent().y }
                )

                SquircleToolGrid(items = scanTools, columns = 4)

                Spacer(modifier = Modifier.height(24.dp))

                // ================= 5. FEEDBACK BANNER =================
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileClick(onClick = onSendFeedback),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Looking for something else?",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            modifier = Modifier.tactileClick(onClick = onSendFeedback)
                        ) {
                            Text(
                                text = "Tell us",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFFEF4444),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(72.dp))
            }

            // Floating "Back to top" button
            AnimatedVisibility(
                visible = scrollState.value > 350,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            ) {
                Surface(
                    onClick = {
                        coroutineScope.launch {
                            scrollState.animateScrollTo(0)
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.92f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Back to top",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Back to top",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
