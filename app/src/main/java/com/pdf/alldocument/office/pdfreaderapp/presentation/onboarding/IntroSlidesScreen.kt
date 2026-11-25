package com.pdf.alldocument.office.pdfreaderapp.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.pdf.alldocument.office.pdfreaderapp.R
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

// ---------------------------------------------------------------------------
// Data model
// ---------------------------------------------------------------------------

data class OnboardingPage(
    val illustrationRes: Int,
    val badge: String,
    val title: String,
    val description: String,
    val highlights: List<String>
)

val onboardingPages = listOf(
    OnboardingPage(
        illustrationRes = R.drawable.onboarding_1_all_in_one,
        badge = "ALL-IN-ONE VIEWER",
        title = "All Your Documents",
        description = "Read PDF, Word, Excel, PowerPoint — all in one fast, distraction-free reader.",
        highlights = listOf("PDF", "DOCX", "XLSX", "PPTX")
    ),
    OnboardingPage(
        illustrationRes = R.drawable.onboarding_2_scan_to_pdf,
        badge = "SMART CAM SCANNER",
        title = "Scan & Convert",
        description = "Turn camera photos into crisp, searchable PDFs in seconds — 100% offline.",
        highlights = listOf("Auto-Crop", "HD Filter", "Offline OCR")
    ),
    OnboardingPage(
        illustrationRes = R.drawable.onboarding_3_edit_tools,
        badge = "PRO PDF TOOLKIT",
        title = "Powerful PDF Tools",
        description = "Merge files, add e-signatures, lock with passwords, and organize with ease.",
        highlights = listOf("Merge", "E-Sign", "Lock PDF", "Organize")
    )
)

// ---------------------------------------------------------------------------
// Palette
// ---------------------------------------------------------------------------

private val TextPrimary = Color(0xFF0F172A)
private val TextSecondary = Color(0xFF475569)
private val CardSurface = Color(0xFFF8FAFC)
private val CardBorder = Color(0xFFE2E8F0)
private val Indigo = Color(0xFF6366F1)
private val IndigoSoft = Color(0xFFEEF2FF)
private val IndigoBorder = Color(0xFFC7D2FE)
private val CyanAccent = Color(0xFF06B6D4)

// ---------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntroSlidesScreen(
    viewModel: IntroViewModel = hiltViewModel(),
    onFinish: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val pages = onboardingPages
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex
    val currentPageData = pages[pagerState.currentPage]

    val infiniteTransition = rememberInfiniteTransition(label = "onboarding_motion")
    val floatOffsetY by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ── Top Bar: Skip only ──────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = !isLastPage,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TextButton(
                    onClick = {
                        viewModel.completeOnboarding()
                        onFinish()
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Skip",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
            }
        }

        // ── Animated Hero Illustration Stage ────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Indigo.copy(alpha = 0.08f),
                            CyanAccent.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.52f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = size.minDimension * 0.52f
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageOffset = (
                    (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                ).absoluteValue.coerceIn(0f, 1f)
                val scale = 1f - (pageOffset * 0.14f)
                val alpha = 1f - (pageOffset * 0.55f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(300.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                                translationY = floatOffsetY
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = pages[page].illustrationRes),
                            contentDescription = pages[page].title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (page == 1) {
                            ScannerBeamOverlay(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Sleek Floating Light Card ───────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(CardSurface)
                .border(
                    width = 1.dp,
                    color = CardBorder,
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            AnimatedContent(
                targetState = currentPageData,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 6 })
                        .togetherWith(fadeOut(tween(170)) + slideOutVertically(tween(170)) { -it / 8 })
                },
                label = "onboarding_copy"
            ) { pageData ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pageData.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = Indigo
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pageData.title,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = pageData.description,
                        fontSize = 15.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        minLines = 2
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pageData.highlights.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(IndigoSoft)
                                    .border(
                                        width = 1.dp,
                                        color = IndigoBorder,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Indigo
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Bottom navigation row: Dot indicators + Expanding CTA button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    pages.indices.forEach { index ->
                        val isSelected = index == pagerState.currentPage
                        val animatedWidth by animateDpAsState(
                            targetValue = if (isSelected) 26.dp else 8.dp,
                            animationSpec = tween(durationMillis = 250),
                            label = "dot_width_$index"
                        )
                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(50))
                                .width(animatedWidth)
                                .height(8.dp)
                                .background(
                                    if (isSelected) Indigo
                                    else TextPrimary.copy(alpha = 0.16f)
                                )
                        )
                    }
                }

                val ctaWidth by animateDpAsState(
                    targetValue = if (isLastPage) 168.dp else 56.dp,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    label = "cta_width"
                )

                Button(
                    onClick = {
                        if (!isLastPage) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            viewModel.completeOnboarding()
                            onFinish()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo),
                    modifier = Modifier
                        .width(ctaWidth)
                        .height(54.dp),
                    contentPadding = PaddingValues(horizontal = if (isLastPage) 20.dp else 0.dp)
                ) {
                    if (isLastPage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Get Started",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Get Started",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "By continuing, you agree to our ",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Text(
                    text = "Privacy Policy",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Indigo,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { onOpenPrivacyPolicy() }
                )
            }
            }
        }
    }
}

@Composable
private fun ScannerBeamOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanner_beam")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    Canvas(modifier = modifier) {
        val y = size.height * progress
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    CyanAccent.copy(alpha = 0.18f),
                    Indigo.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                startY = (y - 36.dp.toPx()).coerceAtLeast(0f),
                endY = (y + 36.dp.toPx()).coerceAtMost(size.height)
            ),
            topLeft = Offset(size.width * 0.12f, (y - 36.dp.toPx()).coerceAtLeast(0f)),
            size = Size(
                width = size.width * 0.76f,
                height = 72.dp.toPx()
            )
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    CyanAccent,
                    Indigo,
                    Color.Transparent
                )
            ),
            start = Offset(size.width * 0.1f, y),
            end = Offset(size.width * 0.9f, y),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
