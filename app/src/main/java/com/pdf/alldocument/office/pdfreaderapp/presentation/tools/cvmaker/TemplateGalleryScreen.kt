package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateGalleryScreen(
    templates: List<CvTemplate>,
    selectedCategory: TemplateCategory,
    isGridLayout: Boolean,
    savedPdfCount: Int,
    profileCount: Int,
    isPro: Boolean = false,
    unlockedTemplateIds: Set<String> = emptySet(),
    onSelectCategory: (TemplateCategory) -> Unit,
    onToggleLayout: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenProfiles: () -> Unit,
    onTemplateSelected: (CvTemplate) -> Unit
) {
    val categories = TemplateCategory.entries
    val pagerState = rememberPagerState(
        initialPage = categories.indexOf(selectedCategory).coerceAtLeast(0),
        pageCount = { categories.size }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        onSelectCategory(categories[pagerState.currentPage])
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Intelligent CV", fontWeight = FontWeight.Bold) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clickable { onOpenDownloads() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "My CVs",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "My CVs ($savedPdfCount)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onToggleLayout) {
                        Icon(
                            imageVector = if (isGridLayout) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                            contentDescription = "Toggle View"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1565C0),
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (profileCount > 0) {
                Surface(
                    color = Color(0xFFE3F2FD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenProfiles() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tap any template below or manage your $profileCount saved profile(s)",
                            fontSize = 12.sp,
                            color = Color(0xFF0D47A1),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Profiles >",
                            fontSize = 12.sp,
                            color = Color(0xFF1565C0),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            PrimaryTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = Color(0xFF1565C0),
                contentColor = Color.White
            ) {
                categories.forEachIndexed { index, cat ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        text = {
                            Text(
                                text = cat.label.uppercase(),
                                fontWeight = FontWeight.SemiBold,
                                color = if (pagerState.currentPage == index) Color.White else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFEBEBEB))
            ) { pageIndex ->
                val cat = categories[pageIndex]
                val filtered = if (cat == TemplateCategory.ALL) {
                    templates
                } else {
                    templates.filter { it.category == cat }
                }

                if (isGridLayout) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { tpl ->
                            val isLocked = tpl.isPremium && !isPro && tpl.id !in unlockedTemplateIds
                            TemplateGridCard(
                                template = tpl,
                                isLocked = isLocked,
                                onClick = { onTemplateSelected(tpl) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { tpl ->
                            val isLocked = tpl.isPremium && !isPro && tpl.id !in unlockedTemplateIds
                            TemplateListCard(
                                template = tpl,
                                isLocked = isLocked,
                                onClick = { onTemplateSelected(tpl) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateGridCard(
    template: CvTemplate,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(306f / 396f)
                .background(Color.White)
        ) {
            TemplateThumbnailArt(template)
            if (isLocked) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFF9800),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "PRO",
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "PRO",
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = Color(template.primaryColorHex),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${template.displayNumber}",
                        fontSize = 9.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateListCard(
    template: CvTemplate,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .height(108.dp)
                    .border(0.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White)
            ) {
                TemplateThumbnailArt(template)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isLocked) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFF9800)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "PRO",
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${template.category.label} â€¢ ${template.layoutStyle.name.replace('_', ' ')}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TemplateThumbnailArt(template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)
    val sidebarBg = Color(template.sidebarBgHex)

    when (template.layoutStyle) {
        TemplateLayoutStyle.MODERN_SIDEBAR -> {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Sidebar
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.36f)
                        .background(sidebarBg)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.18f))
                            .border(1.dp, primary, CircleShape)
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    MiniHeading("CONTACT", primary)
                    MiniText("+1 234 567 890")
                    MiniText("alex@mail.com")
                    MiniText("New York, USA")
                    Spacer(modifier = Modifier.height(3.dp))
                    MiniHeading("SKILLS", primary)
                    MiniSkillBar("Kotlin / Java", 0.9f, accent)
                    MiniSkillBar("UI Design", 0.78f, accent)
                    MiniSkillBar("Leadership", 0.85f, accent)
                    Spacer(modifier = Modifier.height(3.dp))
                    MiniHeading("LANGUAGES", primary)
                    MiniText("English â€¢ Native")
                    MiniText("Spanish â€¢ Fluent")
                }

                // Right Main Content
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.64f)
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "ALEXANDER REED",
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Text(
                        text = "Senior Product Designer",
                        fontSize = 5.5.sp,
                        lineHeight = 6.5.sp,
                        color = accent,
                        fontWeight = FontWeight.Medium
                    )
                    HorizontalDivider(color = primary.copy(alpha = 0.4f), thickness = 0.7.dp)
                    MiniHeading("PROFILE", primary)
                    MiniText("Creative designer with 6+ years building mobile & web products.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Lead Designer â€¢ Studio X")
                    MiniMuted("2021 â€“ Present", accent)
                    MiniText("Led design system & mobile UX for 2M+ users.")
                    MiniBold("UI Designer â€¢ TechCorp")
                    MiniMuted("2018 â€“ 2021", accent)
                    MiniText("Designed responsive dashboards & iOS apps.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.S. Computer Science")
                    MiniMuted("State University â€¢ 2018", Color.Gray)
                }
            }
        }

        TemplateLayoutStyle.CLASSIC_HEADER -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(primary)
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SARAH JENKINS",
                            fontSize = 8.5.sp,
                            lineHeight = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Software Engineer",
                            fontSize = 5.5.sp,
                            lineHeight = 6.5.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text = "sarah@email.com | +1 555 234 567",
                            fontSize = 4.5.sp,
                            lineHeight = 5.5.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                            .border(1.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MiniHeading("CAREER OBJECTIVE", primary)
                    MiniText("Results-driven engineer experienced in Android, Kotlin, and scalable backend APIs.")
                    MiniHeading("WORK EXPERIENCE", primary)
                    MiniBold("Senior Android Developer â€¢ FinTech Inc")
                    MiniMuted("2022 â€“ Present", accent)
                    MiniText("â€¢ Architected Jetpack Compose app with 99.9% crash-free sessions.")
                    MiniBold("Mobile Engineer â€¢ AppWorks")
                    MiniMuted("2019 â€“ 2022", accent)
                    MiniText("â€¢ Built real-time sync & offline PDF generation modules.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.Sc. Software Engineering")
                    MiniMuted("2015 â€“ 2019 â€¢ GPA 3.8/4.0", Color.Gray)
                    MiniHeading("SKILLS", primary)
                    MiniText("Kotlin  â€¢  Jetpack Compose  â€¢  MVVM  â€¢  Coroutines  â€¢  Git")
                }
            }
        }

        TemplateLayoutStyle.RIGHT_SIDEBAR -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.64f)
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "DAVID MILLER",
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Text(
                        text = "Full-Stack Developer",
                        fontSize = 5.5.sp,
                        lineHeight = 6.5.sp,
                        color = accent,
                        fontWeight = FontWeight.Medium
                    )
                    HorizontalDivider(color = primary.copy(alpha = 0.4f), thickness = 0.7.dp)
                    MiniHeading("SUMMARY", primary)
                    MiniText("Full-stack engineer building cloud-native mobile & web apps.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Tech Lead â€¢ CloudNine")
                    MiniMuted("2021 â€“ Present", accent)
                    MiniText("Scaled microservices & Android client for 1M+ users.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("M.S. Software Systems")
                    MiniMuted("MIT â€¢ 2019", Color.Gray)
                }
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.36f)
                        .background(sidebarBg)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(primary.copy(alpha = 0.2f))
                            .border(1.dp, primary, CircleShape)
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = primary, modifier = Modifier.size(15.dp))
                    }
                    MiniHeading("CONTACT", primary)
                    MiniText("+1 888 234 990")
                    MiniText("david@dev.io")
                    MiniHeading("SKILLS", primary)
                    MiniSkillBar("Kotlin", 0.92f, accent)
                    MiniSkillBar("React", 0.8f, accent)
                    MiniSkillBar("Docker", 0.75f, accent)
                }
            }
        }

        TemplateLayoutStyle.CENTERED_HERO -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.15f))
                        .border(1.2.dp, primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = primary, modifier = Modifier.size(15.dp))
                }
                Text("EMILY WATSON", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                Text("Marketing Director", fontSize = 5.5.sp, lineHeight = 6.5.sp, color = accent, fontWeight = FontWeight.Medium)
                Text("emily@brand.co  |  +1 415 890 1234", fontSize = 4.5.sp, lineHeight = 5.5.sp, color = Color.Gray)
                HorizontalDivider(color = primary, thickness = 0.8.dp)
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MiniHeading("OBJECTIVE", primary)
                    MiniText("Growth-focused marketing leader driving 3x brand engagement.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Marketing Director â€¢ Nova")
                    MiniMuted("2020 â€“ Present", accent)
                    MiniText("Managed \$2M ad budget & 12-person creative team.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.A. Marketing â€¢ UCLA")
                }
            }
        }

        TemplateLayoutStyle.TWO_COLUMN_SPLIT -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(primary)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Column {
                        Text("OMAR FAROOQ", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Data Scientist  â€¢  omar@ai.org", fontSize = 5.sp, lineHeight = 6.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniHeading("EXPERIENCE", primary)
                        MiniBold("ML Engineer â€¢ DataFlow")
                        MiniMuted("2021 â€“ Present", accent)
                        MiniText("Built NLP models & analytics pipelines.")
                        MiniBold("Analyst â€¢ QuantLab")
                        MiniMuted("2019 â€“ 2021", accent)
                        MiniHeading("PROJECTS", primary)
                        MiniBold("Resume AI Parser")
                        MiniText("Python + TensorFlow")
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniHeading("EDUCATION", primary)
                        MiniBold("M.S. Data Science")
                        MiniMuted("2019 â€¢ 3.9 GPA", Color.Gray)
                        MiniHeading("SKILLS", primary)
                        MiniSkillBar("Python", 0.95f, accent)
                        MiniSkillBar("SQL", 0.88f, accent)
                        MiniSkillBar("TensorFlow", 0.8f, accent)
                        MiniHeading("LANGUAGES", primary)
                        MiniText("English, Urdu")
                    }
                }
            }
        }

        TemplateLayoutStyle.TIMELINE_ACCENT -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.width(3.dp).height(24.dp).background(primary))
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text("ZARA KHAN", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                        Text("UX Researcher  â€¢  zara@ux.com", fontSize = 5.sp, lineHeight = 6.sp, color = accent)
                    }
                }
                HorizontalDivider(color = Color(0xFFE5E7EB), thickness = 0.6.dp)
                MiniHeading("EXPERIENCE", primary)
                Row(verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.padding(top = 2.dp).size(5.dp).background(primary, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        MiniBold("Senior UX â€¢ PixelStudio")
                        MiniMuted("2021 â€“ Present", accent)
                        MiniText("Conducted 100+ usability studies.")
                    }
                }
                Row(verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.padding(top = 2.dp).size(5.dp).background(accent, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        MiniBold("Product Analyst â€¢ Webify")
                        MiniMuted("2018 â€“ 2021", accent)
                    }
                }
                MiniHeading("EDUCATION", primary)
                Row(verticalAlignment = Alignment.Top) {
                    Box(modifier = Modifier.padding(top = 2.dp).size(5.dp).background(primary, CircleShape))
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        MiniBold("B.Des Interaction Design")
                        MiniMuted("2018", Color.Gray)
                    }
                }
            }
        }

        TemplateLayoutStyle.CASCADE_DARK_SIDEBAR -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.37f)
                        .background(primary)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                            .border(1.dp, Color.White, CircleShape)
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    Text("CONTACT", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("+1 555 019 283", fontSize = 4.3.sp, color = Color.White.copy(alpha = 0.88f))
                    Text("kate@zety.io", fontSize = 4.3.sp, color = Color.White.copy(alpha = 0.88f))
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("SKILLS", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    listOf("Strategy" to 0.9f, "Figma" to 0.82f, "Analytics" to 0.75f).forEach { (lbl, p) ->
                        Text(lbl, fontSize = 4.3.sp, color = Color.White)
                        Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(2.dp))) {
                            Box(modifier = Modifier.fillMaxWidth(p).fillMaxHeight().background(Color.White, RoundedCornerShape(2.dp)))
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(0.63f)
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("KATE BENNETT", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                    Text("Product Manager", fontSize = 5.5.sp, color = accent, fontWeight = FontWeight.Medium)
                    HorizontalDivider(color = primary.copy(alpha = 0.35f), thickness = 0.7.dp)
                    MiniHeading("SUMMARY", primary)
                    MiniText("Product leader scaling SaaS & mobile apps.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("PM â€¢ StripeFlow")
                    MiniMuted("2021 â€“ Present", accent)
                    MiniText("Grew retention by 34% YoY.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("MBA â€¢ Stanford")
                }
            }
        }

        TemplateLayoutStyle.CUBIC_HEADER_PANEL -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(primary)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Column {
                        Text("LIAM O'CONNOR", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Financial Analyst  â€¢  Dublin", fontSize = 5.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                            .padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MiniHeading("EXPERIENCE", primary)
                        MiniBold("Senior Analyst â€¢ FinCorp")
                        MiniMuted("2020 â€“ Present", accent)
                        MiniText("Managed \$50M portfolio models.")
                        MiniBold("Junior Analyst â€¢ BankX")
                        MiniMuted("2018 â€“ 2020", accent)
                        MiniHeading("EDUCATION", primary)
                        MiniBold("B.Sc. Finance â€¢ UCD")
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .background(Color(0xFFF1F5F9))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MiniHeading("CONTACT", primary)
                        MiniText("liam@fin.co")
                        MiniText("+353 87 1234")
                        MiniHeading("SKILLS", primary)
                        MiniSkillBar("Excel", 0.95f, primary)
                        MiniSkillBar("SQL", 0.8f, primary)
                        MiniHeading("LANGUAGES", primary)
                        MiniText("English, Irish")
                    }
                }
            }
        }

        TemplateLayoutStyle.CANVA_PILLS_OVERLAP -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(primary)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 8.dp, top = 12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .border(1.5.dp, primary, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.padding(bottom = 2.dp)) {
                            Text("MAYA LIN", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("Android Engineer", fontSize = 5.sp, color = accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MiniHeading("SKILLS", primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("Kotlin", "Compose", "MVVM").forEach { tag ->
                            Surface(color = primary.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(tag, fontSize = 4.3.sp, color = primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp))
                            }
                        }
                    }
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Mobile Lead â€¢ AppLab")
                    MiniMuted("2021 â€“ Present", accent)
                    MiniText("Shipped 5M+ downloads app.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.S. Computer Science")
                }
            }
        }

        TemplateLayoutStyle.NOVO_FRAMED_HEADER -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.2.dp, primary, RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Column {
                        Text("ROBERT HAYES", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                        Text("Systems Architect  |  rob@sys.dev  |  +1 202 555 014", fontSize = 4.5.sp, color = Color.DarkGray)
                    }
                }
                MiniHeading("SUMMARY", primary)
                MiniText("Enterprise architect specializing in distributed cloud systems.")
                MiniHeading("EXPERIENCE", primary)
                MiniBold("Principal Architect â€¢ CoreTech")
                MiniMuted("2020 â€“ Present", accent)
                MiniText("Designed high-availability multi-region services.")
                MiniHeading("EDUCATION", primary)
                MiniBold("M.S. Distributed Systems")
            }
        }

        TemplateLayoutStyle.PILL_HEADER_STRIPE -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(primary))
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("DANIEL BROOKS", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                    Text("Cloud Architect  |  daniel@cloud.net", fontSize = 5.sp, lineHeight = 6.sp, color = accent)
                    Surface(color = primary, shape = RoundedCornerShape(3.dp)) {
                        Text("EXPERIENCE", fontSize = 4.8.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                    MiniBold("Principal Architect â€¢ SkyNet")
                    MiniText("Designed multi-region AWS & Kubernetes clusters.")
                    Surface(color = primary, shape = RoundedCornerShape(3.dp)) {
                        Text("EDUCATION", fontSize = 4.8.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                    MiniBold("B.S. Computer Engineering")
                    Surface(color = primary, shape = RoundedCornerShape(3.dp)) {
                        Text("SKILLS", fontSize = 4.8.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                    MiniText("AWS  â€¢  Kubernetes  â€¢  Terraform  â€¢  Go")
                }
            }
        }

        TemplateLayoutStyle.CASCADE_RIGHT_DARK -> {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxHeight().weight(0.63f).padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("KATE BENNETT", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = primary)
                    Text("Product Manager", fontSize = 5.5.sp, color = accent, fontWeight = FontWeight.Medium)
                    HorizontalDivider(color = primary.copy(alpha = 0.35f), thickness = 0.7.dp)
                    MiniHeading("SUMMARY", primary)
                    MiniText("Product leader scaling SaaS & mobile apps.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("PM â€¢ StripeFlow")
                    MiniMuted("2021 â€“ Present", accent)
                    MiniText("Grew retention by 34% YoY.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("MBA â€¢ Stanford")
                }
                Column(
                    modifier = Modifier.fillMaxHeight().weight(0.37f).background(primary).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                            .border(1.dp, Color.White, CircleShape).align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    Text("CONTACT", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("kate@zety.io", fontSize = 4.3.sp, color = Color.White.copy(alpha = 0.88f))
                    Text("SKILLS", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    listOf("Strategy" to 0.9f, "Figma" to 0.82f, "Analytics" to 0.75f).forEach { (lbl, p) ->
                        Text(lbl, fontSize = 4.3.sp, color = Color.White)
                        Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(2.dp))) {
                            Box(modifier = Modifier.fillMaxWidth(p).fillMaxHeight().background(Color.White, RoundedCornerShape(2.dp)))
                        }
                    }
                }
            }
        }

        TemplateLayoutStyle.CUBIC_LEFT_PANEL -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().background(primary).padding(horizontal = 8.dp, vertical = 7.dp)) {
                    Column {
                        Text("LIAM O'CONNOR", fontSize = 8.5.sp, lineHeight = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Financial Analyst  â€¢  Dublin", fontSize = 5.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.weight(0.38f).fillMaxHeight().background(Color(0xFFF1F5F9)).padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MiniHeading("CONTACT", primary)
                        MiniText("liam@fin.co")
                        MiniHeading("SKILLS", primary)
                        MiniSkillBar("Excel", 0.95f, primary)
                        MiniSkillBar("SQL", 0.8f, primary)
                        MiniHeading("LANGUAGES", primary)
                        MiniText("English, Irish")
                    }
                    Column(
                        modifier = Modifier.weight(0.62f).fillMaxHeight().padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        MiniHeading("EXPERIENCE", primary)
                        MiniBold("Senior Analyst â€¢ FinCorp")
                        MiniMuted("2020 â€“ Present", accent)
                        MiniText("Managed \$50M portfolio models.")
                        MiniHeading("EDUCATION", primary)
                        MiniBold("B.Sc. Finance â€¢ UCD")
                    }
                }
            }
        }

        TemplateLayoutStyle.CANVA_PILLS_CENTER -> {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(modifier = Modifier.fillMaxWidth().height(30.dp).background(primary))
                    Box(
                        modifier = Modifier.padding(top = 14.dp).size(28.dp).clip(CircleShape)
                            .background(Color.White).border(1.5.dp, primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                    }
                }
                Text("MAYA LIN", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = primary)
                Text("Android Engineer", fontSize = 5.sp, color = accent)
                Column(modifier = Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("Kotlin", "Compose", "MVVM").forEach { tag ->
                            Surface(color = primary.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(tag, fontSize = 4.3.sp, color = primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp))
                            }
                        }
                    }
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Mobile Lead â€¢ AppLab")
                    MiniText("Shipped 5M+ downloads app.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.S. Computer Science")
                }
            }
        }

        TemplateLayoutStyle.NOVO_FRAMED_TWO_COL -> {
            Column(modifier = Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth().border(1.2.dp, primary, RoundedCornerShape(4.dp)).padding(5.dp)) {
                    Column {
                        Text("ROBERT HAYES", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = primary)
                        Text("Systems Architect  |  rob@sys.dev", fontSize = 4.5.sp, color = Color.DarkGray)
                    }
                }
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniHeading("EXPERIENCE", primary)
                        MiniBold("Architect â€¢ CoreTech")
                        MiniText("Multi-region cloud.")
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        MiniHeading("EDUCATION", primary)
                        MiniBold("M.S. Distributed Sys")
                        MiniHeading("SKILLS", primary)
                        MiniText("Go â€¢ K8s â€¢ AWS")
                    }
                }
            }
        }

        TemplateLayoutStyle.CLASSIC_HEADER_LEFT_PHOTO -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(primary).padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f))
                            .border(1.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SARAH JENKINS", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Software Engineer â€¢ sarah@email.com", fontSize = 4.8.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
                Column(modifier = Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MiniHeading("OBJECTIVE", primary)
                    MiniText("Results-driven engineer in Android & Kotlin.")
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Senior Android Dev â€¢ FinTech")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("B.Sc. Software Engineering")
                }
            }
        }

        TemplateLayoutStyle.MINIMAL_DOUBLE_RULE,
        TemplateLayoutStyle.CENTERED_PILLS,
        TemplateLayoutStyle.TWO_COLUMN_WHITE,
        TemplateLayoutStyle.TIMELINE_DARK_TOP,
        TemplateLayoutStyle.RIGHT_STRIPE_PILLS,
        TemplateLayoutStyle.TOP_ACCENT_BAR,
        TemplateLayoutStyle.BOTTOM_ACCENT_SPLIT,
        TemplateLayoutStyle.CORNER_ACCENT_MODERN -> {
            Column(modifier = Modifier.fillMaxSize()) {
                when (template.layoutStyle) {
                    TemplateLayoutStyle.TOP_ACCENT_BAR -> Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(primary))
                    TemplateLayoutStyle.CORNER_ACCENT_MODERN -> Box(modifier = Modifier.fillMaxWidth(0.45f).height(8.dp).background(primary))
                    TemplateLayoutStyle.TIMELINE_DARK_TOP -> Box(modifier = Modifier.fillMaxWidth().background(primary).padding(6.dp)) {
                        Text("ZARA KHAN â€¢ UX LEAD", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    else -> {}
                }
                Column(
                    modifier = Modifier.weight(1f).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (template.layoutStyle != TemplateLayoutStyle.TIMELINE_DARK_TOP) {
                        Text("MICHAEL CARTER", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = primary)
                        Text("Operations & Strategy", fontSize = 5.sp, color = accent)
                    }
                    if (template.layoutStyle == TemplateLayoutStyle.MINIMAL_DOUBLE_RULE) {
                        HorizontalDivider(color = primary, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(1.dp))
                        HorizontalDivider(color = primary, thickness = 0.5.dp)
                    } else {
                        HorizontalDivider(color = primary.copy(alpha = 0.5f), thickness = 0.7.dp)
                    }
                    MiniHeading("EXPERIENCE", primary)
                    MiniBold("Lead Manager â€¢ GlobalLogix")
                    MiniMuted("2020 â€“ Present", accent)
                    MiniText("Optimized delivery & 22% cost reduction.")
                    MiniHeading("EDUCATION", primary)
                    MiniBold("MBA â€¢ London Business School")
                    MiniHeading("SKILLS", primary)
                    if (template.layoutStyle == TemplateLayoutStyle.CENTERED_PILLS || template.layoutStyle == TemplateLayoutStyle.CORNER_ACCENT_MODERN) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf("Strategy", "Agile", "SQL").forEach { t ->
                                Surface(color = primary.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                    Text(t, fontSize = 4.3.sp, color = primary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                }
                            }
                        }
                    } else {
                        MiniText("Strategy  â€¢  Agile  â€¢  Leadership")
                    }
                }
                if (template.layoutStyle == TemplateLayoutStyle.BOTTOM_ACCENT_SPLIT) {
                    Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(primary))
                }
            }
        }

        TemplateLayoutStyle.MINIMAL_EXECUTIVE -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "MICHAEL CARTER",
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                Text(
                    text = "Business Operations Manager",
                    fontSize = 5.5.sp,
                    lineHeight = 6.5.sp,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "m.carter@email.com  â€¢  +44 7700 900123  â€¢  London, UK",
                    fontSize = 4.5.sp,
                    lineHeight = 5.5.sp,
                    color = Color.DarkGray
                )
                HorizontalDivider(color = primary, thickness = 1.dp)
                MiniHeading("EXECUTIVE SUMMARY", primary)
                MiniText("Strategic operations leader with 8+ years optimizing cross-functional delivery & revenue growth.")
                MiniHeading("EXPERIENCE", primary)
                MiniBold("Operations Manager â€¢ GlobalLogix")
                MiniMuted("2020 â€“ Present", accent)
                MiniText("Reduced operational costs by 22% across 4 regional hubs.")
                MiniBold("Project Coordinator â€¢ Apex Group")
                MiniMuted("2017 â€“ 2020", accent)
                MiniText("Managed enterprise client onboarding and SLA reporting.")
                MiniHeading("EDUCATION", primary)
                MiniBold("MBA, Business Administration")
                MiniMuted("London Business School â€¢ 2017", Color.Gray)
                MiniHeading("CORE COMPETENCIES", primary)
                MiniText("Strategy  â€¢  Agile Delivery  â€¢  Budgeting  â€¢  Team Leadership")
            }
        }
    }
}

@Composable
private fun MiniHeading(text: String, color: Color) {
    Column {
        Text(
            text = text,
            fontSize = 5.2.sp,
            lineHeight = 6.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
        HorizontalDivider(color = color.copy(alpha = 0.35f), thickness = 0.5.dp)
    }
}

@Composable
private fun MiniBold(text: String) {
    Text(
        text = text,
        fontSize = 5.2.sp,
        lineHeight = 6.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF111827),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MiniText(text: String) {
    Text(
        text = text,
        fontSize = 4.6.sp,
        lineHeight = 5.6.sp,
        color = Color(0xFF4B5563),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MiniMuted(text: String, color: Color) {
    Text(
        text = text,
        fontSize = 4.4.sp,
        lineHeight = 5.2.sp,
        color = color
    )
}

@Composable
private fun MiniSkillBar(label: String, progress: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, fontSize = 4.5.sp, lineHeight = 5.2.sp, color = Color(0xFF1F2937))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(Color(0xFFD1D5DB), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}

