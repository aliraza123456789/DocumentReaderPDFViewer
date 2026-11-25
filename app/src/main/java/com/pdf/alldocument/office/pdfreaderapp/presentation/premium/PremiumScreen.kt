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
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.AccentGold
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurple
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleContainer
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleDeep
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.BrandPurpleEnd
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.OnBrandPurpleContainer
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.SuccessGreen
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import kotlin.math.roundToInt

private data class UiPlan(
    val id: String,
    val shortTitle: String,
    val periodLabel: String,
    val priceText: String,
    val originalPriceText: String?,
    val perMonthText: String?,
    val discountPercent: Int,
    val savingsAmountText: String?,
    val badgeText: String?,
    val isBest: Boolean,
    val product: ProductDetails?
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
    val activity = context as? Activity

    var remainingSeconds by remember { mutableIntStateOf(if (isFromOnboarding) 3 else 0) }

    LaunchedEffect(Unit) {
        viewModel.interstitialAdHelper.loadAd(context)
    }

    LaunchedEffect(isFromOnboarding) {
        if (isFromOnboarding) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
        }
    }

    val onCloseWithAd = {
        if (activity != null) {
            viewModel.interstitialAdHelper.showAd(
                activity = activity,
                adKey = AdMobManager.KEY_INTRO_INTER,
                frequencyEveryClicks = 1,
                onAdDismissed = onNavigateBack
            )
        } else {
            onNavigateBack()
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
    val maxDiscountPercent = remember(plans) { plans.maxOfOrNull { it.discountPercent } ?: 80 }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isPro) {
                PremiumBottomCtaBar(
                    selectedPlan = selectedPlan,
                    onPurchaseClick = {
                        val product = selectedPlan.product
                        if (product != null && activity != null) {
                            viewModel.buyProduct(activity, product)
                        } else {
                            Toast.makeText(
                                context,
                                "Connecting to Google Play Store. If testing, please ensure you use an Internal Testing build.",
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
                    NewUserDiscountPill(discountPercent = maxDiscountPercent)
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
private fun NewUserDiscountPill(discountPercent: Int) {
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
                text = "NEW USER OFFER • UP TO $discountPercent% OFF",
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
                    if (plan.originalPriceText != null) {
                        Text(
                            text = plan.originalPriceText,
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
                        text = "/ ${plan.periodLabel}",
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
        val hasDiscount = plan.discountPercent > 0
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = if (hasDiscount) SuccessGreen.copy(alpha = 0.08f) else AccentGold.copy(alpha = 0.10f),
            border = BorderStroke(
                1.dp,
                if (hasDiscount) SuccessGreen.copy(alpha = 0.25f) else AccentGold.copy(alpha = 0.35f)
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
                            tint = if (hasDiscount) SuccessGreen else Color(0xFFE65100),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasDiscount) "New User Discount Applied" else "Unlock Maximum Savings",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (hasDiscount) SuccessGreen else Color(0xFFE65100)
                        )
                    }
                    if (hasDiscount) {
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

                if (hasDiscount && plan.originalPriceText != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Regular: ${plan.originalPriceText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                        Text(
                            text = "You Pay: ${plan.priceText} (${plan.savingsAmountText ?: ""})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Text(
                        text = "Select Yearly to get up to 60–80% New User Discount & lowest monthly rate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPurchaseClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                BrandPurpleDeep,
                                BrandPurpleEnd,
                                BrandPurpleDeep
                            ),
                            start = Offset(shimmerX, 0f),
                            end = Offset(shimmerX + 420f, 140f)
                        )
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (selectedPlan.discountPercent > 0) {
                        "Claim ${selectedPlan.discountPercent}% OFF & Continue"
                    } else {
                        "Continue to PRO"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Cancel anytime • Secured by Google Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun buildUiPlans(products: List<ProductDetails>): List<UiPlan> {
    val weeklyProduct = products.find { it.productId == BillingManager.PRODUCT_WEEKLY }
    val monthlyProduct = products.find { it.productId == BillingManager.PRODUCT_MONTHLY }
    val yearlyProduct = products.find { it.productId == BillingManager.PRODUCT_YEARLY }

    val weeklyPhases = weeklyProduct?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList.orEmpty()
    val monthlyPhases = monthlyProduct?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList.orEmpty()
    val yearlyPhases = yearlyProduct?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList.orEmpty()

    val weeklyPhase = weeklyPhases.firstOrNull()
    val monthlyPhase = monthlyPhases.firstOrNull()
    val yearlyPhase = yearlyPhases.firstOrNull()

    val weeklyOriginal = if (weeklyPhases.size > 1) weeklyPhases.last() else null
    val weeklyDiscount = computeIntroDiscount(weeklyPhase?.priceAmountMicros, weeklyOriginal?.priceAmountMicros)
    val weeklyPlan = UiPlan(
        id = BillingManager.PRODUCT_WEEKLY,
        shortTitle = "Weekly",
        periodLabel = "week",
        priceText = weeklyPhase?.formattedPrice ?: "$1.99",
        originalPriceText = weeklyOriginal?.formattedPrice,
        perMonthText = null,
        discountPercent = weeklyDiscount,
        savingsAmountText = if (weeklyDiscount > 0) {
            formatLikePlayPrice(
                diffMicros(weeklyOriginal?.priceAmountMicros, weeklyPhase?.priceAmountMicros),
                weeklyPhase?.formattedPrice,
                weeklyPhase?.priceCurrencyCode
            )?.let { "Save $it" }
        } else null,
        badgeText = if (weeklyDiscount > 0) "-$weeklyDiscount%" else null,
        isBest = false,
        product = weeklyProduct
    )

    val monthlyOriginal = if (monthlyPhases.size > 1) monthlyPhases.last() else null
    val monthlyIntroDiscount = computeIntroDiscount(monthlyPhase?.priceAmountMicros, monthlyOriginal?.priceAmountMicros)
    val monthlyPlan = UiPlan(
        id = BillingManager.PRODUCT_MONTHLY,
        shortTitle = "Monthly",
        periodLabel = "month",
        priceText = monthlyPhase?.formattedPrice ?: "$4.99",
        originalPriceText = monthlyOriginal?.formattedPrice,
        perMonthText = null,
        discountPercent = monthlyIntroDiscount,
        savingsAmountText = if (monthlyIntroDiscount > 0) {
            formatLikePlayPrice(
                diffMicros(monthlyOriginal?.priceAmountMicros, monthlyPhase?.priceAmountMicros),
                monthlyPhase?.formattedPrice,
                monthlyPhase?.priceCurrencyCode
            )?.let { "Save $it" }
        } else null,
        badgeText = if (monthlyIntroDiscount > 0) "-$monthlyIntroDiscount%" else "POPULAR",
        isBest = false,
        product = monthlyProduct
    )

    val yearlyRegularPhase = if (yearlyPhases.size > 1) yearlyPhases.last() else null
    val yearlyCurrentMicros = yearlyPhase?.priceAmountMicros
    val yearlyCurrency = yearlyPhase?.priceCurrencyCode
    val yearlySampleFormatted = yearlyPhase?.formattedPrice

    val weeklyAnnualMicros = weeklyPhases.lastOrNull()?.priceAmountMicros?.times(52L)
    val monthlyAnnualMicros = monthlyPhases.lastOrNull()?.priceAmountMicros?.times(12L)
    val referenceAnnualMicros = listOfNotNull(
        yearlyRegularPhase?.priceAmountMicros,
        weeklyAnnualMicros,
        monthlyAnnualMicros
    ).maxOrNull()

    val computedYearlyDiscount = if (yearlyCurrentMicros != null && referenceAnnualMicros != null && referenceAnnualMicros > yearlyCurrentMicros) {
        (((referenceAnnualMicros - yearlyCurrentMicros).toDouble() / referenceAnnualMicros.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(1, 95)
    } else {
        80
    }

    val yearlyOriginalText = when {
        yearlyRegularPhase != null -> yearlyRegularPhase.formattedPrice
        referenceAnnualMicros != null -> formatLikePlayPrice(referenceAnnualMicros, yearlySampleFormatted, yearlyCurrency)
        else -> "$99.99"
    }

    val yearlyPerMonthText = if (yearlyCurrentMicros != null) {
        formatLikePlayPrice(yearlyCurrentMicros / 12L, yearlySampleFormatted, yearlyCurrency)?.let { "$it / mo" }
    } else {
        "$1.67 / mo"
    }

    val yearlySavingsText = if (yearlyCurrentMicros != null && referenceAnnualMicros != null && referenceAnnualMicros > yearlyCurrentMicros) {
        formatLikePlayPrice(referenceAnnualMicros - yearlyCurrentMicros, yearlySampleFormatted, yearlyCurrency)
            ?.let { "Save $it" }
    } else {
        "Save 80%"
    }

    val yearlyPlan = UiPlan(
        id = BillingManager.PRODUCT_YEARLY,
        shortTitle = "Yearly",
        periodLabel = "year",
        priceText = yearlySampleFormatted ?: "$19.99",
        originalPriceText = yearlyOriginalText,
        perMonthText = yearlyPerMonthText,
        discountPercent = computedYearlyDiscount,
        savingsAmountText = yearlySavingsText,
        badgeText = "SAVE $computedYearlyDiscount%",
        isBest = true,
        product = yearlyProduct
    )

    return listOf(weeklyPlan, monthlyPlan, yearlyPlan)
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
