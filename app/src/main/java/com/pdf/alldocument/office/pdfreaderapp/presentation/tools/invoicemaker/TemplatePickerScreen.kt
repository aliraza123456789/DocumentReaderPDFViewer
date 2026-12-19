package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.invoicemaker

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.pdf.alldocument.office.pdfreaderapp.core.ads.RewardedAdHelper
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProBadgePill
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProFeatureGateDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePickerScreen(
    currentTemplateId: Int,
    isPro: Boolean = false,
    currentCustomColor: String? = null,
    rewardedAdHelper: RewardedAdHelper? = null,
    viewModel: TemplatePickerViewModel = hiltViewModel(),
    onSelectTemplate: (TemplateStyle) -> Unit,
    onSelectCustomColor: (String?) -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    onBack: () -> Unit
) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val filtered = remember(templates, selectedTab) { filterTemplatesByTab(templates, selectedTab) }
    var showColorProDialog by remember { mutableStateOf(false) }
    var pendingLockedTemplate by remember { mutableStateOf<TemplateStyle?>(null) }
    var isLoadingRewardedAd by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(pendingLockedTemplate) {
        if (pendingLockedTemplate != null && !isPro) {
            rewardedAdHelper?.loadAd(context)
        }
    }

    pendingLockedTemplate?.let { tpl ->
        ProFeatureGateDialog(
            title = "Premium Invoice Template",
            description = "Template #${tpl.id} is a PRO template. Upgrade to PRO to unlock all templates, or watch 1 short ad to unlock it for this invoice.",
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
                            onSelectTemplate(tpl)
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

    if (showColorProDialog) {
        ProFeatureGateDialog(
            title = "Custom Brand Color is PRO",
            description = "Upgrade to Document Reader PRO to customize your invoice brand colors, add your digital signature, and use the PAID stamp.",
            onUpgradeToPro = onNavigateToPremium,
            onDismiss = { showColorProDialog = false }
        )
    }

    val brandSwatches = remember {
        listOf(
            null to "Default",
            "#6244E8" to "Purple",
            "#1565C0" to "Blue",
            "#0F766E" to "Teal",
            "#2E7D32" to "Green",
            "#D97706" to "Amber",
            "#BE123C" to "Crimson",
            "#1E293B" to "Slate"
        )
    }

    Scaffold(
        containerColor = PageBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PageBg),
                title = { Text("Templates", color = TextPrimary, fontWeight = FontWeight.Bold) },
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
                .background(PageBg)
                .padding(padding)
        ) {
            TemplateCategoryTabs(selectedTab = selectedTab, onSelectTab = { selectedTab = it })

            // Custom Brand Color (PRO Feature)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Custom Brand Color",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                if (!isPro) {
                    ProBadgePill()
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(brandSwatches) { _, (hex, _) ->
                    val swatchColor = if (hex == null) Color(0xFF94A3B8) else parseColor(hex, BrandPrimary)
                    val isSelected = currentCustomColor == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) TextPrimary else Color(0x22000000),
                                shape = CircleShape
                            )
                            .clickable {
                                if (hex == null || isPro) {
                                    onSelectCustomColor(hex)
                                } else {
                                    showColorProDialog = true
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (hex != null && !isPro) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "PRO",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { tpl ->
                    MiniInvoiceTemplateCard(
                        tpl = tpl,
                        selected = tpl.id == currentTemplateId,
                        isPro = isPro,
                        onClick = {
                            if (isPro || !tpl.vip) {
                                onSelectTemplate(tpl)
                            } else {
                                pendingLockedTemplate = tpl
                            }
                        }
                    )
                }
            }
        }
    }
}

fun filterTemplatesByTab(templates: List<TemplateStyle>, tabIndex: Int): List<TemplateStyle> {
    return when (tabIndex) {
        1 -> templates.filter { it.style == 1 }
        2 -> templates.filter { it.style == 2 }
        3 -> templates.filter { it.style >= 3 }
        else -> templates
    }
}

@Composable
fun TemplateCategoryTabs(selectedTab: Int, onSelectTab: (Int) -> Unit) {
    val categories = listOf("Recommend", "Simple", "Classic", "Professional")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(categories) { idx, title ->
            val isSelected = selectedTab == idx
            Surface(
                onClick = { onSelectTab(idx) },
                color = if (isSelected) BrandPrimary else Color.White,
                shape = RoundedCornerShape(20.dp),
                border = if (isSelected) null else BorderStroke(1.dp, Color(0x14090E36))
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) Color.White else TextSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun MiniInvoiceTemplateCard(
    tpl: TemplateStyle,
    selected: Boolean,
    isPro: Boolean = false,
    onClick: () -> Unit
) {
    val rawTheme = remember(tpl.themeColor) { parseColor(tpl.themeColor, Color(0xFF2962FF)) }
    // Ensure dark/muddy #000000 still looks sleek and crisp
    val accentColor = remember(rawTheme) {
        if (rawTheme == Color.Black) Color(0xFF1E293B) else rawTheme
    }
    val softTint = remember(accentColor) { accentColor.copy(alpha = 0.08f) }
    val bgName = tpl.backgroundRes?.takeIf { it.isNotBlank() }
    val isBannerHeader = tpl.style == 2 || tpl.style == 6 || tpl.style == 7

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(210f / 297f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (selected) 2.5.dp else 0.75.dp,
            color = if (selected) BrandPrimary else Color(0x1A090E36)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 6.dp else 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle background texture if available
            if (bgName != null) {
                Image(
                    painter = rememberAsyncImagePainter("file:///android_asset/template_res/$bgName.webp"),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.18f)
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Area â€” distinct look per style
                if (isBannerHeader) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor, accentColor.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("INVOICE", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = 0.8.sp)
                                Text("#INV-001", fontSize = 6.5.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(20.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("A", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    // Clean Minimalist / Classic Top Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(accentColor)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text("INVOICE", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = accentColor, letterSpacing = 0.6.sp)
                            Text("Studio Co.", fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("#INV-001", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("Due 25 Nov", fontSize = 5.5.sp, color = TextSecondary)
                        }
                    }
                }

                // Body Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    // Bill From / Bill To clean two-column block
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(softTint)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FROM", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = accentColor)
                            Text("Apex Studio", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("BILL TO", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = accentColor)
                            Text("Summit LLC", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    Spacer(Modifier.height(7.dp))

                    // Crisp Items Table
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                            .padding(horizontal = 5.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ITEM", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(2f))
                        Text("QTY", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                        Text("TOTAL", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }

                    val rows = listOf(
                        Triple("UI/UX Design", "1", "$850"),
                        Triple("App Build", "2", "$1,400"),
                        Triple("QA Testing", "1", "$350")
                    )
                    rows.forEachIndexed { idx, (name, qty, amt) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx % 2 == 1) softTint else Color.Transparent)
                                .padding(horizontal = 5.dp, vertical = 3.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, fontSize = 5.5.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2f))
                            Text(qty, fontSize = 5.5.sp, color = TextSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(0.6f))
                            Text(amt, fontSize = 5.5.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = Color(0x12090E36), thickness = 0.5.dp)
                    }

                    Spacer(Modifier.weight(1f))

                    // Total Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("BALANCE DUE", fontSize = 5.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("$2,600.00", fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }

                    Spacer(Modifier.height(5.dp))

                    // Bottom Footer Strip (Template ID + Style)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${tpl.id}",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Image(
                            painter = rememberAsyncImagePainter("file:///android_asset/signature/tem_signature_en.webp"),
                            contentDescription = null,
                            modifier = Modifier
                                .width(34.dp)
                                .height(14.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            // Sleek PRO badge
            if (tpl.vip && !isPro) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(
                            brush = Brush.horizontalGradient(listOf(Color(0xFFFFB733), Color(0xFFFF8A00))),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "PRO",
                            tint = Color.White,
                            modifier = Modifier.size(8.dp)
                        )
                        Text("PRO", fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun parseColor(hex: String?, fallback: Color): Color {
    return try {
        if (hex.isNullOrBlank()) fallback else Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

