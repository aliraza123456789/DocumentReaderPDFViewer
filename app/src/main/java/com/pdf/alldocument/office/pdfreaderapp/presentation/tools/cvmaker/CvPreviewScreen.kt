package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvPreviewScreen(
    profile: CvProfile,
    template: CvTemplate,
    paperSize: PaperSize,
    isGenerating: Boolean,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onSelectPaperSize: (PaperSize) -> Unit,
    onGeneratePdf: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CV Preview (${template.name})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEditProfile) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Resume")
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Paper:", style = MaterialTheme.typography.labelLarge)
                    PaperSize.entries.forEach { size ->
                        FilterChip(
                            selected = paperSize == size,
                            onClick = { onSelectPaperSize(size) },
                            label = { Text(size.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onGeneratePdf,
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating PDF...")
                    } else {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate & Save PDF")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE5E7EB))
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(4.dp)
            ) {
                when (template.layoutStyle) {
                    TemplateLayoutStyle.MODERN_SIDEBAR -> SidebarCvSheet(profile, template, sidebarOnRight = false, darkSidebar = false)
                    TemplateLayoutStyle.RIGHT_SIDEBAR -> SidebarCvSheet(profile, template, sidebarOnRight = true, darkSidebar = false)
                    TemplateLayoutStyle.CASCADE_DARK_SIDEBAR -> SidebarCvSheet(profile, template, sidebarOnRight = false, darkSidebar = true)
                    TemplateLayoutStyle.CASCADE_RIGHT_DARK -> SidebarCvSheet(profile, template, sidebarOnRight = true, darkSidebar = true)
                    TemplateLayoutStyle.CUBIC_HEADER_PANEL -> CubicHeaderPanelCvSheet(profile, template, panelOnLeft = false)
                    TemplateLayoutStyle.CUBIC_LEFT_PANEL -> CubicHeaderPanelCvSheet(profile, template, panelOnLeft = true)
                    TemplateLayoutStyle.CANVA_PILLS_OVERLAP -> CanvaPillsOverlapCvSheet(profile, template, centeredPhoto = false)
                    TemplateLayoutStyle.CANVA_PILLS_CENTER -> CanvaPillsOverlapCvSheet(profile, template, centeredPhoto = true)
                    TemplateLayoutStyle.NOVO_FRAMED_HEADER -> NovoFramedCvSheet(profile, template, twoCol = false)
                    TemplateLayoutStyle.NOVO_FRAMED_TWO_COL -> NovoFramedCvSheet(profile, template, twoCol = true)
                    TemplateLayoutStyle.TWO_COLUMN_SPLIT,
                    TemplateLayoutStyle.TWO_COLUMN_WHITE,
                    TemplateLayoutStyle.BOTTOM_ACCENT_SPLIT -> TwoColumnSplitCvSheet(profile, template)
                    TemplateLayoutStyle.CENTERED_HERO,
                    TemplateLayoutStyle.CENTERED_PILLS -> CenteredHeroCvSheet(profile, template)
                    TemplateLayoutStyle.TIMELINE_ACCENT,
                    TemplateLayoutStyle.TIMELINE_DARK_TOP -> TimelineCvSheet(profile, template)
                    TemplateLayoutStyle.PILL_HEADER_STRIPE,
                    TemplateLayoutStyle.RIGHT_STRIPE_PILLS,
                    TemplateLayoutStyle.CORNER_ACCENT_MODERN -> PillStripeCvSheet(profile, template)
                    TemplateLayoutStyle.CLASSIC_HEADER,
                    TemplateLayoutStyle.CLASSIC_HEADER_LEFT_PHOTO,
                    TemplateLayoutStyle.MINIMAL_EXECUTIVE,
                    TemplateLayoutStyle.MINIMAL_DOUBLE_RULE,
                    TemplateLayoutStyle.TOP_ACCENT_BAR -> ClassicCvSheet(profile, template)
                }
            }
        }
    }
}

@Composable
private fun SidebarCvSheet(
    profile: CvProfile,
    template: CvTemplate,
    sidebarOnRight: Boolean = false,
    darkSidebar: Boolean = false
) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)
    val sidebarBg = if (darkSidebar) primary else Color(template.sidebarBgHex)
    val sideHeadingColor = if (darkSidebar) Color.White else primary
    val sideTextColor = if (darkSidebar) Color.White.copy(alpha = 0.9f) else Color.DarkGray

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        val sidebarContent: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .background(sidebarBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfilePhotoThumb(profile.personalInfo.photoPath)
                CvSectionHeading("CONTACT", sideHeadingColor)
                listOf(
                    profile.personalInfo.phone,
                    profile.personalInfo.email,
                    profile.personalInfo.address,
                    profile.personalInfo.website
                ).filter { it.isNotBlank() }.forEach { line ->
                    Text(line, fontSize = 10.sp, color = sideTextColor)
                }

                if (profile.skills.isNotEmpty()) {
                    CvSectionHeading("SKILLS", sideHeadingColor)
                    profile.skills.forEach { s ->
                        Text("â€¢ ${s.name}", fontSize = 10.sp, color = sideTextColor)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    if (darkSidebar) Color.White.copy(alpha = 0.25f) else Color.LightGray,
                                    RoundedCornerShape(2.dp)
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((s.level.coerceIn(1, 5)) / 5f)
                                    .fillMaxHeight()
                                    .background(if (darkSidebar) Color.White else accent, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                if (profile.languages.isNotEmpty()) {
                    CvSectionHeading("LANGUAGES", sideHeadingColor)
                    profile.languages.forEach { l ->
                        Text("${l.name} â€” ${l.proficiency}", fontSize = 10.sp, color = sideTextColor)
                    }
                }
            }
        }

        val mainContent: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            Column(
                modifier = Modifier
                    .weight(0.65f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                if (profile.personalInfo.jobTitle.isNotBlank()) {
                    Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent, fontWeight = FontWeight.Medium)
                }
                HorizontalDivider(color = primary.copy(alpha = 0.4f))
                CvBodySections(profile, primary, accent, includeSkillsAndLang = false)
            }
        }

        if (sidebarOnRight) {
            mainContent()
            sidebarContent()
        } else {
            sidebarContent()
            mainContent()
        }
    }
}

@Composable
private fun CubicHeaderPanelCvSheet(profile: CvProfile, template: CvTemplate, panelOnLeft: Boolean = false) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(primary)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (profile.personalInfo.jobTitle.isNotBlank()) {
                    Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
            ProfilePhotoThumb(profile.personalInfo.photoPath)
        }
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            val mainCol: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profile.objective.isNotBlank()) {
                        CvSectionHeading("SUMMARY", primary)
                        Text(profile.objective, fontSize = 10.5.sp, color = Color.DarkGray)
                    }
                    if (profile.experience.isNotEmpty()) {
                        CvSectionHeading("EXPERIENCE", primary)
                        profile.experience.forEach { exp ->
                            Text(listOf(exp.jobTitle, exp.company).filter { it.isNotBlank() }.joinToString(" â€¢ "), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            val dates = listOf(exp.startDate, exp.endDate).filter { it.isNotBlank() }.joinToString(" â€“ ")
                            if (dates.isNotBlank()) Text(dates, fontSize = 9.5.sp, color = accent)
                            if (exp.description.isNotBlank()) Text(exp.description, fontSize = 10.sp, color = Color.DarkGray)
                        }
                    }
                    if (profile.education.isNotEmpty()) {
                        CvSectionHeading("EDUCATION", primary)
                        profile.education.forEach { edu ->
                            Text(listOf(edu.degree, edu.institution).filter { it.isNotBlank() }.joinToString(" â€” "), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            val sub = listOf(listOf(edu.startYear, edu.endYear).filter { it.isNotBlank() }.joinToString(" â€“ "), edu.gradeOrDetails).filter { it.isNotBlank() }.joinToString(" | ")
                            if (sub.isNotBlank()) Text(sub, fontSize = 9.5.sp, color = Color.Gray)
                        }
                    }
                }
            }
            val sidePanel: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .background(Color(0xFFF1F5F9))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CvSectionHeading("CONTACT", primary)
                    listOf(profile.personalInfo.phone, profile.personalInfo.email, profile.personalInfo.address, profile.personalInfo.website)
                        .filter { it.isNotBlank() }
                        .forEach { Text(it, fontSize = 10.sp, color = Color.DarkGray) }
                    if (profile.skills.isNotEmpty()) {
                        CvSectionHeading("SKILLS", primary)
                        profile.skills.forEach { s -> Text("â€¢ ${s.name} (${s.level}/5)", fontSize = 10.sp, color = Color.Black) }
                    }
                    if (profile.languages.isNotEmpty()) {
                        CvSectionHeading("LANGUAGES", primary)
                        profile.languages.forEach { l -> Text("${l.name} â€” ${l.proficiency}", fontSize = 10.sp, color = Color.DarkGray) }
                    }
                }
            }
            if (panelOnLeft) {
                sidePanel()
                mainCol()
            } else {
                mainCol()
                sidePanel()
            }
        }
    }
}

@Composable
private fun CanvaPillsOverlapCvSheet(profile: CvProfile, template: CvTemplate, centeredPhoto: Boolean = false) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(64.dp).background(primary))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ProfilePhotoThumb(profile.personalInfo.photoPath, roundedSquare = true, borderColor = primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    if (profile.personalInfo.jobTitle.isNotBlank()) {
                        Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
                .filter { it.isNotBlank() }.joinToString("  â€¢  ")
            if (contact.isNotBlank()) Text(contact, fontSize = 10.sp, color = Color.DarkGray)
            if (profile.skills.isNotEmpty()) {
                CvSectionHeading("SKILLS", primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profile.skills.take(6).forEach { s ->
                        androidx.compose.material3.Surface(
                            color = primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = s.name,
                                fontSize = 10.sp,
                                color = primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            CvBodySections(profile.copy(skills = emptyList()), primary, accent, includeSkillsAndLang = true)
        }
    }
}

@Composable
private fun NovoFramedCvSheet(profile: CvProfile, template: CvTemplate, twoCol: Boolean = false) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(6.dp))
                .padding(1.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, primary),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                        if (profile.personalInfo.jobTitle.isNotBlank()) {
                            Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent, fontWeight = FontWeight.Medium)
                        }
                        val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
                            .filter { it.isNotBlank() }.joinToString("  |  ")
                        if (contact.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(contact, fontSize = 10.sp, color = Color.DarkGray)
                        }
                    }
                    ProfilePhotoThumb(profile.personalInfo.photoPath)
                }
            }
        }
        CvBodySections(profile, primary, accent, includeSkillsAndLang = true)
    }
}

@Composable
private fun TwoColumnSplitCvSheet(profile: CvProfile, template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(primary)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (profile.personalInfo.jobTitle.isNotBlank()) {
                    Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                }
                val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
                    .filter { it.isNotBlank() }.joinToString("  |  ")
                if (contact.isNotBlank()) {
                    Text(contact, fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f))
                }
            }
            ProfilePhotoThumb(profile.personalInfo.photoPath)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile.objective.isNotBlank()) {
                    CvSectionHeading("SUMMARY", primary)
                    Text(profile.objective, fontSize = 10.5.sp, color = Color.DarkGray)
                }
                if (profile.experience.isNotEmpty()) {
                    CvSectionHeading("EXPERIENCE", primary)
                    profile.experience.forEach { exp ->
                        Text(listOf(exp.jobTitle, exp.company).filter { it.isNotBlank() }.joinToString(" â€¢ "), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        val dates = listOf(exp.startDate, exp.endDate).filter { it.isNotBlank() }.joinToString(" â€“ ")
                        if (dates.isNotBlank()) Text(dates, fontSize = 9.5.sp, color = accent)
                        if (exp.description.isNotBlank()) Text(exp.description, fontSize = 10.sp, color = Color.DarkGray)
                    }
                }
                if (profile.projects.isNotEmpty()) {
                    CvSectionHeading("PROJECTS", primary)
                    profile.projects.forEach { p ->
                        Text(p.title, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (p.description.isNotBlank()) Text(p.description, fontSize = 10.sp, color = Color.DarkGray)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile.education.isNotEmpty()) {
                    CvSectionHeading("EDUCATION", primary)
                    profile.education.forEach { edu ->
                        Text(listOf(edu.degree, edu.institution).filter { it.isNotBlank() }.joinToString(" â€” "), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        val sub = listOf(listOf(edu.startYear, edu.endYear).filter { it.isNotBlank() }.joinToString(" â€“ "), edu.gradeOrDetails).filter { it.isNotBlank() }.joinToString(" | ")
                        if (sub.isNotBlank()) Text(sub, fontSize = 9.5.sp, color = Color.Gray)
                    }
                }
                if (profile.skills.isNotEmpty()) {
                    CvSectionHeading("SKILLS", primary)
                    profile.skills.forEach { s ->
                        Text("â€¢ ${s.name} (${s.level}/5)", fontSize = 10.sp, color = Color.DarkGray)
                    }
                }
                if (profile.languages.isNotEmpty()) {
                    CvSectionHeading("LANGUAGES", primary)
                    profile.languages.forEach { l ->
                        Text("${l.name} â€” ${l.proficiency}", fontSize = 10.sp, color = Color.DarkGray)
                    }
                }
            }
        }
    }
}

@Composable
private fun CenteredHeroCvSheet(profile: CvProfile, template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProfilePhotoThumb(profile.personalInfo.photoPath)
        Text(
            text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = primary
        )
        if (profile.personalInfo.jobTitle.isNotBlank()) {
            Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent, fontWeight = FontWeight.Medium)
        }
        val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
            .filter { it.isNotBlank() }.joinToString("  â€¢  ")
        if (contact.isNotBlank()) Text(contact, fontSize = 10.sp, color = Color.DarkGray)
        HorizontalDivider(color = primary, thickness = 1.2.dp)
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CvBodySections(profile, primary, accent, includeSkillsAndLang = true)
        }
    }
}

@Composable
private fun TimelineCvSheet(profile: CvProfile, template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(5.dp).height(48.dp).background(primary))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                if (profile.personalInfo.jobTitle.isNotBlank()) {
                    Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent)
                }
                val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone)
                    .filter { it.isNotBlank() }.joinToString("  |  ")
                if (contact.isNotBlank()) Text(contact, fontSize = 10.sp, color = Color.DarkGray)
            }
            ProfilePhotoThumb(profile.personalInfo.photoPath)
        }
        HorizontalDivider(color = Color(0xFFE5E7EB))
        CvBodySections(profile, primary, accent, includeSkillsAndLang = true)
    }
}

@Composable
private fun PillStripeCvSheet(profile: CvProfile, template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(modifier = Modifier.width(10.dp).fillMaxHeight().background(primary))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    if (profile.personalInfo.jobTitle.isNotBlank()) {
                        Text(profile.personalInfo.jobTitle, fontSize = 12.sp, color = accent)
                    }
                    val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
                        .filter { it.isNotBlank() }.joinToString("  |  ")
                    if (contact.isNotBlank()) Text(contact, fontSize = 10.sp, color = Color.DarkGray)
                }
                ProfilePhotoThumb(profile.personalInfo.photoPath)
            }
            CvBodySections(profile, primary, accent, includeSkillsAndLang = true, pillHeadings = true)
        }
    }
}

@Composable
private fun ClassicCvSheet(profile: CvProfile, template: CvTemplate) {
    val primary = Color(template.primaryColorHex)
    val accent = Color(template.accentColorHex)
    val isBanner = template.layoutStyle == TemplateLayoutStyle.CLASSIC_HEADER ||
        template.layoutStyle == TemplateLayoutStyle.TWO_COLUMN_SPLIT ||
        template.layoutStyle == TemplateLayoutStyle.PILL_HEADER_STRIPE

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isBanner) primary else Color.White)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.personalInfo.fullName.ifBlank { profile.profileTitle },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isBanner) Color.White else primary
                )
                if (profile.personalInfo.jobTitle.isNotBlank()) {
                    Text(
                        text = profile.personalInfo.jobTitle,
                        fontSize = 12.sp,
                        color = if (isBanner) Color.White.copy(alpha = 0.85f) else accent
                    )
                }
                val contact = listOf(
                    profile.personalInfo.email,
                    profile.personalInfo.phone,
                    profile.personalInfo.address
                ).filter { it.isNotBlank() }.joinToString("  |  ")
                if (contact.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = contact,
                        fontSize = 10.sp,
                        color = if (isBanner) Color.White.copy(alpha = 0.9f) else Color.DarkGray
                    )
                }
            }
            ProfilePhotoThumb(profile.personalInfo.photoPath)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CvBodySections(profile, primary, accent, includeSkillsAndLang = true)
        }
    }
}

@Composable
private fun CvBodySections(
    profile: CvProfile,
    primary: Color,
    accent: Color,
    includeSkillsAndLang: Boolean,
    pillHeadings: Boolean = false
) {
    if (profile.objective.isNotBlank()) {
        CvSectionHeading("PROFILE SUMMARY", primary, pillHeadings)
        Text(profile.objective, fontSize = 11.sp, color = Color.DarkGray)
    }

    if (profile.experience.isNotEmpty()) {
        CvSectionHeading("WORK EXPERIENCE", primary, pillHeadings)
        profile.experience.forEach { exp ->
            Text(
                text = listOf(exp.jobTitle, exp.company).filter { it.isNotBlank() }.joinToString(" â€¢ "),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            val dates = listOf(exp.startDate, exp.endDate).filter { it.isNotBlank() }.joinToString(" â€“ ")
            if (dates.isNotBlank()) Text(dates, fontSize = 10.sp, color = accent)
            if (exp.description.isNotBlank()) Text(exp.description, fontSize = 10.5.sp, color = Color.DarkGray)
        }
    }

    if (profile.education.isNotEmpty()) {
        CvSectionHeading("EDUCATION", primary, pillHeadings)
        profile.education.forEach { edu ->
            Text(
                text = listOf(edu.degree, edu.institution).filter { it.isNotBlank() }.joinToString(" â€” "),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            val sub = listOf(
                listOf(edu.startYear, edu.endYear).filter { it.isNotBlank() }.joinToString(" â€“ "),
                edu.gradeOrDetails
            ).filter { it.isNotBlank() }.joinToString(" | ")
            if (sub.isNotBlank()) Text(sub, fontSize = 10.sp, color = Color.Gray)
        }
    }

    if (profile.projects.isNotEmpty()) {
        CvSectionHeading("PROJECTS", primary, pillHeadings)
        profile.projects.forEach { p ->
            Text(p.title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            if (p.roleOrTech.isNotBlank()) Text(p.roleOrTech, fontSize = 10.sp, color = accent)
            if (p.description.isNotBlank()) Text(p.description, fontSize = 10.5.sp, color = Color.DarkGray)
        }
    }

    if (includeSkillsAndLang) {
        if (profile.skills.isNotEmpty()) {
            CvSectionHeading("SKILLS", primary, pillHeadings)
            Text(profile.skills.joinToString("  â€¢  ") { it.name }, fontSize = 10.5.sp, color = Color.DarkGray)
        }
        if (profile.languages.isNotEmpty()) {
            CvSectionHeading("LANGUAGES", primary, pillHeadings)
            Text(profile.languages.joinToString("  â€¢  ") { "${it.name} (${it.proficiency})" }, fontSize = 10.5.sp, color = Color.DarkGray)
        }
    }
}

@Composable
private fun CvSectionHeading(title: String, color: Color, pill: Boolean = false) {
    if (pill) {
        androidx.compose.material3.Surface(
            color = color,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = title,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    } else {
        Column {
            Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
            HorizontalDivider(color = color.copy(alpha = 0.4f), thickness = 1.dp)
        }
    }
}

@Composable
private fun ProfilePhotoThumb(
    photoPath: String?,
    roundedSquare: Boolean = false,
    borderColor: Color? = null
) {
    if (photoPath == null) return
    val bmp = remember(photoPath) { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }
    val shape = if (roundedSquare) RoundedCornerShape(10.dp) else CircleShape
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "Photo",
            modifier = Modifier
                .size(64.dp)
                .clip(shape),
            contentScale = ContentScale.Crop
        )
    }
}

