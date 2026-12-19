package com.pdf.alldocument.office.pdfreaderapp.presentation.premium

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.billingclient.api.ProductDetails
import com.pdf.alldocument.office.pdfreaderapp.R
import com.pdf.alldocument.office.pdfreaderapp.core.ads.AdMobManager
import com.pdf.alldocument.office.pdfreaderapp.core.billing.BillingManager
import com.pdf.alldocument.office.pdfreaderapp.core.billing.PurchaseState
import com.pdf.alldocument.office.pdfreaderapp.core.util.findActivity
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.AccentGold
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurple
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleContainer
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleDeep
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleEnd
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.OnBrandPurpleContainer
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.SuccessGreen
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import kotlin.math.roundToInt

private data class UiPlan(
    val id: String,
    val shortTitle: String,
    val periodLabel: String,
    val renewalAdverb: String,
    val priceText: String,
    val regularPriceText: String?,
    val introPeriodLabel: String?,
    val isFreeTrial: Boolean,
    val hasIntroOffer: Boolean,
    val perMonthText: String?,
    val discountPercent: Int,
    val savingsAmountText: String?,
    val badgeText: String?,
    val isBest: Boolean,
    val product: ProductDetails?,
    val offerToken: String?
)

private data class BillingPeriodInfo(
    val shortUnit: String,
    val countLabel: String,
    val renewalAdverb: String,
    val isYearly: Boolean
)

private data class ProFeatureItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tint: Color
)

@Composable
fun PremiumScreen(
    isFromOnboarding: Boolean = false,
    viewModel: PremiumViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val purchaseState by viewModel.purchaseState.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val isRestoring by viewModel.isRestoring.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var remainingSeconds by remember { mutableIntStateOf(0) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.interstitialAdHelper.loadAd(context)
    }

    val onCloseWithAd: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            if (activity != null) {
                viewModel.interstitialAdHelper.showAd(
                    activity = activity,
                    adKey = AdMobManager.KEY_INTRO_INTER,
                    frequencyEveryClicks = 1,
                    bypassCooldown = true,
                    onAdDismissed = onNavigateBack
                )
            } else {
                onNavigateBack()
            }
        }
    }

    BackHandler(enabled = isFromOnboarding) {
        if (remainingSeconds == 0) {
            onCloseWithAd()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.restoreMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val isPro = purchaseState is PurchaseState.Subscribed
    val plans = remember(products) { buildUiPlans(products) }
    var selectedPlanIndex by remember { mutableIntStateOf(2) }
    val selectedPlan = plans.getOrNull(selectedPlanIndex) ?: plans.last()
    val maxDiscountPercent = remember(plans) { plans.maxOfOrNull { it.discountPercent } ?: 0 }
    val hasAnyIntroOffer = remember(plans) { plans.any { it.hasIntroOffer && it.discountPercent > 0 } }
    val hasAnyFreeTrial = remember(plans) { plans.any { it.isFreeTrial } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isPro) {
                PremiumBottomCtaBar(
                    selectedPlan = selectedPlan,
                    onPurchaseClick = {
                        val product = selectedPlan.product
                        val offerToken = selectedPlan.offerToken
                        if (product != null && offerToken != null && activity != null) {
                            viewModel.buyProduct(activity, product, offerToken)
                        } else {
                            Toast.makeText(
                                context,
                                "Connecting to Google Play Store. Please wait a moment and try again.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            // Seamless full-bleed top gradient (extends behind status bar, no harsh white topBar cut)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BrandPurple.copy(alpha = 0.16f),
                                BrandPurple.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clean floating header controls (Back/Close + Restore only, no redundant "Go Premium")
                PremiumHeaderRow(
                    isFromOnboarding = isFromOnboarding,
                    isRestoring = isRestoring,
                    remainingSeconds = remainingSeconds,
                    onBackClick = onNavigateBack,
                    onCloseWithAd = onCloseWithAd,
                    onRestoreClick = { viewModel.restorePurchases() }
                )

                // Clean floating 3D Crown Icon (no awkward rotating square corners)
                AnimatedCrownHero(isPro = isPro)

                Spacer(modifier = Modifier.height(10.dp))

                if (!isPro) {
                    NewUserDiscountPill(
                        discountPercent = maxDiscountPercent,
                        hasIntroOffer = hasAnyIntroOffer,
                        hasFreeTrial = hasAnyFreeTrial
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = if (isPro) "You Are a PRO Member!" else "Document Reader PRO",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isPro) {
                        "All premium PDF, CV, Invoice & Office tools are unlocked."
                    } else {
                        "Ad-free reading, unlimited PDF merges & clean e-signatures"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 2x2 Feature Grid
                ProFeaturesGrid()

                Spacer(modifier = Modifier.height(18.dp))

                if (isPro) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Text(
                            text = "Your subscription is active and all features are unlocked.",
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isFromOnboarding) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Continue to App", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // 3-Column Side-by-Side Plan Cards
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        plans.forEachIndexed { index, plan ->
                            PlanTierCard(
                                plan = plan,
                                isSelected = selectedPlanIndex == index,
                                onClick = { selectedPlanIndex = index },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Meaningful New User Savings Breakdown Card (eliminates dead empty space)
                    NewUserSavingsBreakdownCard(selectedPlan = selectedPlan)

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun PremiumHeaderRow(
    isFromOnboarding: Boolean,
    isRestoring: Boolean,
    remainingSeconds: Int,
    onBackClick: () -> Unit,
    onCloseWithAd: () -> Unit,
    onRestoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (!isFromOnboarding) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(36.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = onRestoreClick,
                enabled = !isRestoring
            ) {
                if (isRestoring) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = BrandPurpleDeep
                    )
                } else {
                    Text(
                        text = "Restore",
                        fontWeight = FontWeight.SemiBold,
                        color = BrandPurpleDeep
                    )
                }
            }

            if (isFromOnboarding) {
                Spacer(modifier = Modifier.width(4.dp))
                AnimatedContent(
                    targetState = remainingSeconds,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "countdown_cross_transition"
                ) { seconds ->
                    if (seconds > 0) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${seconds}s",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onCloseWithAd,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewUserDiscountPill(
    discountPercent: Int,
    hasIntroOffer: Boolean,
    hasFreeTrial: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "new_user_pill")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pill_pulse"
    )

    val pillText = when {
        hasIntroOffer && discountPercent > 0 -> "NEW USER OFFER • UP TO $discountPercent% OFF"
        hasFreeTrial -> "FREE TRIAL AVAILABLE • CANCEL ANYTIME"
        else -> "PRO MEMBERSHIP • AD-FREE & UNLIMITED"
    }

    Surface(
        modifier = Modifier.scale(pulseScale),
        shape = RoundedCornerShape(50),
        color = BrandPurpleContainer,
        border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocalOffer,
                contentDescription = null,
                tint = BrandPurpleDeep,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = pillText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnBrandPurpleContainer,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun AnimatedCrownHero(isPro: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "crown_hero")

    val floatOffsetY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_float"
    )

    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crown_glow"
    )

    Box(
        modifier = Modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft circular ambient glow (matches brand purple, no harsh square corners)
        Box(
            modifier = Modifier
                .size(88.dp)
                .scale(glowScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            BrandPurple.copy(alpha = 0.26f),
                            AccentGold.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Crisp 3D Crown Icon
        Box(
            modifier = Modifier
                .size(68.dp)
                .offset(y = floatOffsetY.dp)
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = BrandPurpleDeep, spotColor = BrandPurpleDeep)
                .clip(RoundedCornerShape(20.dp))
                .background(BrandPurpleDeep),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_premium_crown),
                contentDescription = if (isPro) "PRO Crown" else "Upgrade to PRO",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.26f)
            )
        }
    }
}

@Composable
private fun ProFeaturesGrid() {
    val features = remember {
        listOf(
            ProFeatureItem(Icons.Default.Block, "100% Ad-Free", "Zero interruptions", Color(0xFF6244E8)),
            ProFeatureItem(Icons.Default.MergeType, "Unlimited PDF", "Merge & organize", Color(0xFF0284C7)),
            ProFeatureItem(Icons.Default.Draw, "E-Signatures", "No watermarks", Color(0xFFD97706)),
            ProFeatureItem(Icons.Default.OfflineBolt, "Offline Office", "Fast doc viewer", Color(0xFF16A34A))
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureGridTile(item = features[0], modifier = Modifier.weight(1f))
            FeatureGridTile(item = features[1], modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FeatureGridTile(item = features[2], modifier = Modifier.weight(1f))
            FeatureGridTile(item = features[3], modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun FeatureGridTile(
    item: ProFeatureItem,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(item.tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlanTierCard(
    plan: UiPlan,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "tier_scale"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            if (plan.isBest) AccentGold.copy(alpha = 0.11f) else BrandPurple.copy(alpha = 0.09f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(220),
        label = "tier_bg"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "tier_badge")
    val badgeScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (plan.isBest) 1.05f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tier_badge_scale"
    )

    val borderModifier = if (isSelected) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(
                colors = if (plan.isBest) {
                    listOf(AccentGold, Color(0xFFFF8F00), BrandPurple)
                } else {
                    listOf(BrandPurpleDeep, BrandPurpleEnd)
                }
            ),
            shape = RoundedCornerShape(16.dp)
        )
    } else {
        Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Box(
        modifier = modifier.scale(scale),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .then(borderModifier)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            color = containerColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = plan.shortTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (plan.hasIntroOffer && plan.regularPriceText != null) {
                        Text(
                            text = plan.regularPriceText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Text(
                        text = plan.priceText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) BrandPurpleDeep else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = if (plan.isFreeTrial) {
                            plan.introPeriodLabel ?: "free trial"
                        } else {
                            "/ ${plan.periodLabel}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (plan.perMonthText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SuccessGreen.copy(alpha = 0.14f))
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = plan.perMonthText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = if (plan.id == BillingManager.PRODUCT_WEEKLY) "Flexible" else "Standard",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (plan.badgeText != null) {
            Box(
                modifier = Modifier
                    .scale(badgeScale)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (plan.isBest) {
                            Brush.linearGradient(listOf(AccentGold, Color(0xFFFF8F00)))
                        } else {
                            Brush.linearGradient(listOf(BrandPurpleDeep, BrandPurpleEnd))
                        }
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = plan.badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = if (plan.isBest) Color.Black else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NewUserSavingsBreakdownCard(selectedPlan: UiPlan) {
    AnimatedContent(
        targetState = selectedPlan,
        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
        label = "savings_breakdown"
    ) { plan ->
        val hasRealOffer = (plan.hasIntroOffer && plan.discountPercent > 0) || plan.isFreeTrial
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (hasRealOffer) SuccessGreen.copy(alpha = 0.08f) else BrandPurpleContainer.copy(alpha = 0.55f),
            border = BorderStroke(
                1.dp,
                if (hasRealOffer) SuccessGreen.copy(alpha = 0.25f) else BrandPurple.copy(alpha = 0.25f)
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = if (hasRealOffer) SuccessGreen else BrandPurpleDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                plan.isFreeTrial -> "Free Trial Included"
                                plan.hasIntroOffer && plan.discountPercent > 0 -> "Introductory Offer Applied"
                                else -> "${plan.shortTitle} Plan Summary"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (hasRealOffer) SuccessGreen else BrandPurpleDeep
                        )
                    }
                    if (plan.hasIntroOffer && plan.discountPercent > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SuccessGreen)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${plan.discountPercent}% OFF",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                when {
                    plan.isFreeTrial && plan.regularPriceText != null -> {
                        Text(
                            text = "${plan.introPeriodLabel ?: "Free"} trial, then ${plan.regularPriceText}/${plan.periodLabel} (${plan.renewalAdverb}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    plan.hasIntroOffer && plan.regularPriceText != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Regular: ${plan.regularPriceText}/${plan.periodLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = "First ${plan.introPeriodLabel ?: plan.periodLabel}: ${plan.priceText}" +
                                    (plan.savingsAmountText?.let { " ($it)" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Renews automatically at ${plan.regularPriceText}/${plan.periodLabel} after intro period.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    plan.product == null -> {
                        Text(
                            text = "Fetching live subscription pricing and terms from Google Play...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        val eqText = plan.perMonthText?.let { " ($it)" } ?: ""
                        Text(
                            text = "Billed ${plan.priceText} per ${plan.periodLabel}$eqText. Automatically renews ${plan.renewalAdverb} until canceled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PremiumBottomCtaBar(
    selectedPlan: UiPlan,
    onPurchaseClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cta_shimmer")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -250f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_shimmer_x"
    )

    val isReady = selectedPlan.product != null && selectedPlan.offerToken != null
    val ctaLabel = when {
        !isReady -> "Loading Google Play Plans..."
        selectedPlan.isFreeTrial -> "Start ${selectedPlan.introPeriodLabel ?: ""} Free Trial".trim()
        selectedPlan.hasIntroOffer && selectedPlan.discountPercent > 0 ->
            "Claim ${selectedPlan.discountPercent}% OFF • ${selectedPlan.priceText}"
        else -> "Subscribe • ${selectedPlan.priceText} / ${selectedPlan.periodLabel}"
    }

    val renewalDisclosure = when {
        !isReady -> "Connecting to Google Play to load exact subscription price and billing terms."
        selectedPlan.isFreeTrial && selectedPlan.regularPriceText != null ->
            "${selectedPlan.introPeriodLabel ?: "Free"} free trial, then ${selectedPlan.regularPriceText}/${selectedPlan.periodLabel}. Subscription automatically renews ${selectedPlan.renewalAdverb} until canceled in Google Play at least 24 hours before renewal."
        selectedPlan.hasIntroOffer && selectedPlan.regularPriceText != null ->
            "Pay ${selectedPlan.priceText} for the first ${selectedPlan.introPeriodLabel ?: selectedPlan.periodLabel}, then ${selectedPlan.regularPriceText}/${selectedPlan.periodLabel}. Subscription automatically renews ${selectedPlan.renewalAdverb} until canceled in Google Play at least 24 hours before renewal."
        else ->
            "Billed ${selectedPlan.priceText} per ${selectedPlan.periodLabel}. Subscription automatically renews ${selectedPlan.renewalAdverb} until canceled. Manage or cancel anytime in Google Play Subscriptions."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPurchaseClick,
                enabled = isReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (isReady) {
                                listOf(BrandPurpleDeep, BrandPurpleEnd, BrandPurpleDeep)
                            } else {
                                listOf(Color.Gray.copy(alpha = 0.5f), Color.Gray.copy(alpha = 0.5f))
                            },
                            start = Offset(shimmerX, 0f),
                            end = Offset(shimmerX + 420f, 140f)
                        )
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = renewalDisclosure,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(3.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "Subscription is optional • Close to continue free with ads",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun selectBestOffer(product: ProductDetails?): ProductDetails.SubscriptionOfferDetails? {
    val offers = product?.subscriptionOfferDetails ?: return null
    return offers.firstOrNull { it.offerId != null } ?: offers.firstOrNull()
}

private fun buildUiPlans(products: List<ProductDetails>): List<UiPlan> {
    return listOf(
        buildSinglePlan(
            product = products.find { it.productId == BillingManager.PRODUCT_WEEKLY },
            id = BillingManager.PRODUCT_WEEKLY,
            shortTitle = "Weekly",
            fallbackPeriod = BillingPeriodInfo("week", "1 week", "weekly", isYearly = false),
            defaultBadge = null,
            isBest = false
        ),
        buildSinglePlan(
            product = products.find { it.productId == BillingManager.PRODUCT_MONTHLY },
            id = BillingManager.PRODUCT_MONTHLY,
            shortTitle = "Monthly",
            fallbackPeriod = BillingPeriodInfo("month", "1 month", "monthly", isYearly = false),
            defaultBadge = "POPULAR",
            isBest = false
        ),
        buildSinglePlan(
            product = products.find { it.productId == BillingManager.PRODUCT_YEARLY },
            id = BillingManager.PRODUCT_YEARLY,
            shortTitle = "Yearly",
            fallbackPeriod = BillingPeriodInfo("year", "1 year", "yearly", isYearly = true),
            defaultBadge = "BEST VALUE",
            isBest = true
        )
    )
}

private fun buildSinglePlan(
    product: ProductDetails?,
    id: String,
    shortTitle: String,
    fallbackPeriod: BillingPeriodInfo,
    defaultBadge: String?,
    isBest: Boolean
): UiPlan {
    val offer = selectBestOffer(product)
    val phases = offer?.pricingPhases?.pricingPhaseList.orEmpty()
    val firstPhase = phases.firstOrNull()
    val regularPhase = phases.lastOrNull()

    if (product == null || offer == null || firstPhase == null || regularPhase == null) {
        return UiPlan(
            id = id,
            shortTitle = shortTitle,
            periodLabel = fallbackPeriod.shortUnit,
            renewalAdverb = fallbackPeriod.renewalAdverb,
            priceText = "—",
            regularPriceText = null,
            introPeriodLabel = null,
            isFreeTrial = false,
            hasIntroOffer = false,
            perMonthText = null,
            discountPercent = 0,
            savingsAmountText = null,
            badgeText = defaultBadge,
            isBest = isBest,
            product = null,
            offerToken = null
        )
    }

    // Always use Play Store's actual recurring billingPeriod so UI matches the Google Play cart
    val recurringPeriodInfo = parseBillingPeriod(regularPhase.billingPeriod) ?: fallbackPeriod
    val introPeriodInfo = parseBillingPeriod(firstPhase.billingPeriod, firstPhase.billingCycleCount)
    val hasMultiplePhases = phases.size > 1
    val isFreeTrial = hasMultiplePhases && firstPhase.priceAmountMicros == 0L
    val hasIntroOffer = hasMultiplePhases &&
        !isFreeTrial &&
        firstPhase.priceAmountMicros < regularPhase.priceAmountMicros

    val discountPercent = if (hasIntroOffer) {
        computeIntroDiscount(firstPhase.priceAmountMicros, regularPhase.priceAmountMicros)
    } else {
        0
    }

    val savingsAmountText = if (hasIntroOffer && discountPercent > 0) {
        formatLikePlayPrice(
            diffMicros(regularPhase.priceAmountMicros, firstPhase.priceAmountMicros),
            firstPhase.formattedPrice,
            firstPhase.priceCurrencyCode
        )?.let { "Save $it" }
    } else {
        null
    }

    val perMonthText = if (recurringPeriodInfo.isYearly && !isFreeTrial) {
        formatLikePlayPrice(
            regularPhase.priceAmountMicros / 12L,
            regularPhase.formattedPrice,
            regularPhase.priceCurrencyCode
        )?.let { "$it / mo" }
    } else if (isFreeTrial) {
        "Then ${regularPhase.formattedPrice}/${recurringPeriodInfo.shortUnit}"
    } else {
        null
    }

    val badgeText = when {
        isFreeTrial -> "${introPeriodInfo?.countLabel?.uppercase() ?: "FREE"} TRIAL"
        hasIntroOffer && discountPercent > 0 -> "SAVE $discountPercent%"
        else -> defaultBadge
    }

    return UiPlan(
        id = id,
        shortTitle = shortTitle,
        periodLabel = recurringPeriodInfo.shortUnit,
        renewalAdverb = recurringPeriodInfo.renewalAdverb,
        priceText = if (isFreeTrial) "Free" else firstPhase.formattedPrice,
        regularPriceText = if (hasMultiplePhases) regularPhase.formattedPrice else null,
        introPeriodLabel = if (hasMultiplePhases) introPeriodInfo?.countLabel else null,
        isFreeTrial = isFreeTrial,
        hasIntroOffer = hasIntroOffer,
        perMonthText = perMonthText,
        discountPercent = discountPercent,
        savingsAmountText = savingsAmountText,
        badgeText = badgeText,
        isBest = isBest,
        product = product,
        offerToken = offer.offerToken
    )
}

private fun parseBillingPeriod(isoPeriod: String?, cycleCount: Int = 1): BillingPeriodInfo? {
    if (isoPeriod.isNullOrBlank()) return null
    val match = Regex("^P(\\d+)([DWMY])$", RegexOption.IGNORE_CASE).matchEntire(isoPeriod.trim())
        ?: return null
    val baseCount = match.groupValues[1].toIntOrNull() ?: return null
    val totalCount = baseCount * cycleCount.coerceAtLeast(1)
    val unit = match.groupValues[2].uppercase()

    return when (unit) {
        "D" -> BillingPeriodInfo(
            shortUnit = if (totalCount == 1) "day" else "$totalCount days",
            countLabel = if (totalCount == 1) "1 day" else "$totalCount days",
            renewalAdverb = if (totalCount == 1) "daily" else "every $totalCount days",
            isYearly = false
        )
        "W" -> BillingPeriodInfo(
            shortUnit = if (totalCount == 1) "week" else "$totalCount weeks",
            countLabel = if (totalCount == 1) "1 week" else "$totalCount weeks",
            renewalAdverb = if (totalCount == 1) "weekly" else "every $totalCount weeks",
            isYearly = false
        )
        "M" -> BillingPeriodInfo(
            shortUnit = if (totalCount == 1) "month" else "$totalCount months",
            countLabel = if (totalCount == 1) "1 month" else "$totalCount months",
            renewalAdverb = if (totalCount == 1) "monthly" else "every $totalCount months",
            isYearly = false
        )
        "Y" -> BillingPeriodInfo(
            shortUnit = if (totalCount == 1) "year" else "$totalCount years",
            countLabel = if (totalCount == 1) "1 year" else "$totalCount years",
            renewalAdverb = if (totalCount == 1) "yearly" else "every $totalCount years",
            isYearly = totalCount == 1
        )
        else -> null
    }
}

private fun computeIntroDiscount(currentMicros: Long?, regularMicros: Long?): Int {
    if (currentMicros == null || regularMicros == null || regularMicros <= currentMicros || regularMicros <= 0L) {
        return 0
    }
    return (((regularMicros - currentMicros).toDouble() / regularMicros.toDouble()) * 100.0)
        .roundToInt()
        .coerceIn(1, 99)
}

private fun diffMicros(higherMicros: Long?, lowerMicros: Long?): Long? {
    if (higherMicros == null || lowerMicros == null || higherMicros <= lowerMicros) return null
    return higherMicros - lowerMicros
}

private fun formatLikePlayPrice(
    micros: Long?,
    sampleFormattedPrice: String?,
    currencyCode: String?
): String? {
    if (micros == null) return null
    val amount = micros / 1_000_000.0
    val prefix = sampleFormattedPrice
        ?.takeWhile { !it.isDigit() }
        ?.takeIf { it.isNotBlank() }

    if (prefix != null) {
        val numberStr = if (micros % 1_000_000L == 0L) {
            DecimalFormat("#,##0").format(amount)
        } else {
            DecimalFormat("#,##0.00").format(amount)
        }
        return "$prefix$numberStr"
    }

    if (currencyCode == null) return null
    return try {
        val formatter = NumberFormat.getCurrencyInstance().apply {
            currency = Currency.getInstance(currencyCode)
            maximumFractionDigits = if ((micros % 1_000_000L) == 0L) 0 else 2
        }
        formatter.format(amount)
    } catch (_: Exception) {
        "$currencyCode ${"%.2f".format(amount)}"
    }
}
