package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProBadgePill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumeBuilderScreen(
    profile: CvProfile,
    activeSection: BuilderSection?,
    isPro: Boolean = false,
    isGeneratingAi: Boolean = false,
    onBack: () -> Unit,
    onOpenSection: (BuilderSection?) -> Unit,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit,
    onRequestAiGenerate: (prompt: String, onResult: (String) -> Unit) -> Unit = { _, _ -> },
    onPickPhotoUri: (android.net.Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onSaveOnly: () -> Unit,
    onViewCv: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickPhotoUri(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(activeSection?.title ?: "Profile")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1565C0),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            if (activeSection == null) {
                Surface(shadowElevation = 8.dp, color = Color.White) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveOnly,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save")
                        }
                        Button(
                            onClick = onViewCv,
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View CV")
                        }
                    }
                }
            } else {
                Surface(shadowElevation = 8.dp, color = Color.White) {
                    Button(
                        onClick = {
                            onSaveOnly()
                            onOpenSection(null)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                    ) {
                        Text("Save & Done")
                    }
                }
            }
        }
    ) { padding ->
        if (activeSection == null) {
            SectionsDashboard(
                profile = profile,
                modifier = Modifier.padding(padding),
                onOpenSection = { onOpenSection(it) }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSection) {
                    BuilderSection.PERSONAL -> PersonalSection(
                        profile = profile,
                        onUpdateProfile = onUpdateProfile,
                        onPickPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearPhoto = onClearPhoto
                    )
                    BuilderSection.OBJECTIVE -> SummarySection(
                        profile = profile,
                        isPro = isPro,
                        isGeneratingAi = isGeneratingAi,
                        onUpdateProfile = onUpdateProfile,
                        onRequestAiGenerate = onRequestAiGenerate
                    )
                    BuilderSection.EXPERIENCE -> ExperienceSection(
                        profile = profile,
                        isPro = isPro,
                        isGeneratingAi = isGeneratingAi,
                        onUpdateProfile = onUpdateProfile,
                        onRequestAiGenerate = onRequestAiGenerate
                    )
                    BuilderSection.EDUCATION -> EducationSection(profile, onUpdateProfile)
                    BuilderSection.SKILLS -> SkillsSection(profile, onUpdateProfile)
                    BuilderSection.PROJECTS -> ProjectsSection(profile, onUpdateProfile)
                    BuilderSection.LANGUAGES -> LanguagesSection(profile, onUpdateProfile)
                }
            }
        }
    }
}

private data class SectionCardMeta(
    val section: BuilderSection,
    val icon: ImageVector,
    val tint: Color,
    val statusText: String,
    val isFilled: Boolean
)

@Composable
private fun SectionsDashboard(
    profile: CvProfile,
    modifier: Modifier = Modifier,
    onOpenSection: (BuilderSection) -> Unit
) {
    val cards = listOf(
        SectionCardMeta(
            BuilderSection.PERSONAL,
            Icons.Default.Person,
            Color(0xFF1565C0),
            if (profile.personalInfo.fullName.isNotBlank()) profile.personalInfo.fullName else "Tap to add",
            profile.personalInfo.fullName.isNotBlank()
        ),
        SectionCardMeta(
            BuilderSection.EDUCATION,
            Icons.Default.School,
            Color(0xFF2E7D32),
            if (profile.education.isNotEmpty()) "${profile.education.size} added" else "Tap to add",
            profile.education.isNotEmpty()
        ),
        SectionCardMeta(
            BuilderSection.EXPERIENCE,
            Icons.Default.Work,
            Color(0xFF6A1B9A),
            if (profile.experience.isNotEmpty()) "${profile.experience.size} added" else "Tap to add",
            profile.experience.isNotEmpty()
        ),
        SectionCardMeta(
            BuilderSection.SKILLS,
            Icons.Default.Psychology,
            Color(0xFFEF6C00),
            if (profile.skills.isNotEmpty()) "${profile.skills.size} added" else "Tap to add",
            profile.skills.isNotEmpty()
        ),
        SectionCardMeta(
            BuilderSection.OBJECTIVE,
            Icons.Default.Description,
            Color(0xFF00838F),
            if (profile.objective.isNotBlank()) "Added" else "Tap to add",
            profile.objective.isNotBlank()
        ),
        SectionCardMeta(
            BuilderSection.PROJECTS,
            Icons.Default.Code,
            Color(0xFFC62828),
            if (profile.projects.isNotEmpty()) "${profile.projects.size} added" else "Tap to add",
            profile.projects.isNotEmpty()
        ),
        SectionCardMeta(
            BuilderSection.LANGUAGES,
            Icons.Default.Language,
            Color(0xFF37474F),
            if (profile.languages.isNotEmpty()) "${profile.languages.size} added" else "Tap to add",
            profile.languages.isNotEmpty()
        )
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
    ) {
        items(cards, key = { it.section.name }) { meta ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSection(meta.section) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    if (meta.isFilled) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = meta.tint.copy(alpha = 0.12f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = meta.section.title,
                                    tint = meta.tint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = meta.section.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = meta.statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalSection(
    profile: CvProfile,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit
) {
    val pi = profile.personalInfo
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        val bitmap = remember(pi.photoPath) {
            pi.photoPath?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() }
        }
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Profile Photo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            OutlinedButton(onClick = onPickPhoto) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Select Photo")
            }
            if (pi.photoPath != null) {
                TextButton(onClick = onClearPhoto) {
                    Text("Remove Photo", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    OutlinedTextField(
        value = profile.profileTitle,
        onValueChange = { v -> onUpdateProfile { it.copy(profileTitle = v) } },
        label = { Text("Profile Label") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.fullName,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(fullName = v)) } },
        label = { Text("Full Name") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.jobTitle,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(jobTitle = v)) } },
        label = { Text("Job Title / Designation") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.email,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(email = v)) } },
        label = { Text("Email") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.phone,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(phone = v)) } },
        label = { Text("Phone") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.address,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(address = v)) } },
        label = { Text("Address") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    OutlinedTextField(
        value = pi.website,
        onValueChange = { v -> onUpdateProfile { it.copy(personalInfo = it.personalInfo.copy(website = v)) } },
        label = { Text("Website / LinkedIn") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
private fun SummarySection(
    profile: CvProfile,
    isPro: Boolean,
    isGeneratingAi: Boolean,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit,
    onRequestAiGenerate: (prompt: String, onResult: (String) -> Unit) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(
            enabled = !isGeneratingAi,
            onClick = {
                val skillsText = profile.skills.joinToString(", ") { it.name }.ifBlank { "general office & technical skills" }
                val roleHint = profile.experience.firstOrNull()?.jobTitle?.ifBlank { null } ?: profile.profileTitle
                val prompt = "Write a concise, impactful 3-sentence resume career summary for a $roleHint " +
                    "named ${profile.personalInfo.fullName.ifBlank { "candidate" }} with skills in $skillsText."
                onRequestAiGenerate(prompt) { generated ->
                    onUpdateProfile { it.copy(objective = generated) }
                }
            }
        ) {
            if (isGeneratingAi) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generating...")
            } else {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Write Summary")
                if (!isPro) {
                    Spacer(modifier = Modifier.width(6.dp))
                    ProBadgePill(text = "PRO / AD")
                }
            }
        }
    }
    OutlinedTextField(
        value = profile.objective,
        onValueChange = { v -> onUpdateProfile { it.copy(objective = v) } },
        label = { Text("Career Objective / Summary") },
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    )
}

@Composable
private fun ExperienceSection(
    profile: CvProfile,
    isPro: Boolean,
    isGeneratingAi: Boolean,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit,
    onRequestAiGenerate: (prompt: String, onResult: (String) -> Unit) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(onClick = {
            onUpdateProfile { it.copy(experience = it.experience + ExperienceItem()) }
        }) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Experience")
        }
    }

    profile.experience.forEachIndexed { idx, item ->
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Experience #${idx + 1}", fontWeight = FontWeight.Medium)
                    IconButton(onClick = {
                        onUpdateProfile { p -> p.copy(experience = p.experience.filterNot { it.id == item.id }) }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                OutlinedTextField(
                    value = item.jobTitle,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(experience = p.experience.map { if (it.id == item.id) it.copy(jobTitle = v) else it }) }
                    },
                    label = { Text("Job Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = item.company,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(experience = p.experience.map { if (it.id == item.id) it.copy(company = v) else it }) }
                    },
                    label = { Text("Company Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = item.startDate,
                        onValueChange = { v ->
                            onUpdateProfile { p -> p.copy(experience = p.experience.map { if (it.id == item.id) it.copy(startDate = v) else it }) }
                        },
                        label = { Text("Start Date") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = item.endDate,
                        onValueChange = { v ->
                            onUpdateProfile { p -> p.copy(experience = p.experience.map { if (it.id == item.id) it.copy(endDate = v) else it }) }
                        },
                        label = { Text("End Date") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = item.description,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(experience = p.experience.map { if (it.id == item.id) it.copy(description = v) else it }) }
                    },
                    label = { Text("Details") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        enabled = !isGeneratingAi,
                        onClick = {
                            val title = item.jobTitle.ifBlank { "Specialist" }
                            val company = item.company.ifBlank { "a company" }
                            val draft = item.description.ifBlank { "No draft provided" }
                            val prompt = "Write 3 concise, action-verb resume bullet points (using •) for a $title at $company. Context: $draft"
                            onRequestAiGenerate(prompt) { generated ->
                                onUpdateProfile { p ->
                                    p.copy(experience = p.experience.map {
                                        if (it.id == item.id) it.copy(description = generated) else it
                                    })
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Polish Bullets")
                        if (!isPro) {
                            Spacer(modifier = Modifier.width(6.dp))
                            ProBadgePill(text = "PRO / AD")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EducationSection(
    profile: CvProfile,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(onClick = {
            onUpdateProfile { it.copy(education = it.education + EducationItem()) }
        }) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Education")
        }
    }

    profile.education.forEachIndexed { idx, item ->
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Education #${idx + 1}", fontWeight = FontWeight.Medium)
                    IconButton(onClick = {
                        onUpdateProfile { p -> p.copy(education = p.education.filterNot { it.id == item.id }) }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                OutlinedTextField(
                    value = item.degree,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(education = p.education.map { if (it.id == item.id) it.copy(degree = v) else it }) }
                    },
                    label = { Text("Course / Degree") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = item.institution,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(education = p.education.map { if (it.id == item.id) it.copy(institution = v) else it }) }
                    },
                    label = { Text("School / University") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = item.startYear,
                        onValueChange = { v ->
                            onUpdateProfile { p -> p.copy(education = p.education.map { if (it.id == item.id) it.copy(startYear = v) else it }) }
                        },
                        label = { Text("Start Year") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = item.endYear,
                        onValueChange = { v ->
                            onUpdateProfile { p -> p.copy(education = p.education.map { if (it.id == item.id) it.copy(endYear = v) else it }) }
                        },
                        label = { Text("End Year") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = item.gradeOrDetails,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(education = p.education.map { if (it.id == item.id) it.copy(gradeOrDetails = v) else it }) }
                    },
                    label = { Text("Grade / Score") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
private fun SkillsSection(
    profile: CvProfile,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(onClick = {
            onUpdateProfile { it.copy(skills = it.skills + SkillItem()) }
        }) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Skill")
        }
    }

    profile.skills.forEach { skill ->
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = skill.name,
                        onValueChange = { v ->
                            onUpdateProfile { p -> p.copy(skills = p.skills.map { if (it.id == skill.id) it.copy(name = v) else it }) }
                        },
                        label = { Text("Skill") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(onClick = {
                        onUpdateProfile { p -> p.copy(skills = p.skills.filterNot { it.id == skill.id }) }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                Text("Level: ${skill.level}/5", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = skill.level.toFloat(),
                    onValueChange = { lvl ->
                        onUpdateProfile { p -> p.copy(skills = p.skills.map { if (it.id == skill.id) it.copy(level = lvl.toInt().coerceIn(1, 5)) else it }) }
                    },
                    valueRange = 1f..5f,
                    steps = 3
                )
            }
        }
    }
}

@Composable
private fun ProjectsSection(
    profile: CvProfile,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(onClick = {
            onUpdateProfile { it.copy(projects = it.projects + ProjectItem()) }
        }) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Project")
        }
    }

    profile.projects.forEach { proj ->
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(proj.title.ifBlank { "Project" }, fontWeight = FontWeight.Medium)
                    IconButton(onClick = {
                        onUpdateProfile { p -> p.copy(projects = p.projects.filterNot { it.id == proj.id }) }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                OutlinedTextField(
                    value = proj.title,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(projects = p.projects.map { if (it.id == proj.id) it.copy(title = v) else it }) }
                    },
                    label = { Text("Project Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = proj.roleOrTech,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(projects = p.projects.map { if (it.id == proj.id) it.copy(roleOrTech = v) else it }) }
                    },
                    label = { Text("Tech Stack / Role") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = proj.description,
                    onValueChange = { v ->
                        onUpdateProfile { p -> p.copy(projects = p.projects.map { if (it.id == proj.id) it.copy(description = v) else it }) }
                    },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LanguagesSection(
    profile: CvProfile,
    onUpdateProfile: ((CvProfile) -> CvProfile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        OutlinedButton(onClick = {
            onUpdateProfile { it.copy(languages = it.languages + LanguageItem()) }
        }) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Language")
        }
    }

    profile.languages.forEach { lang ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = lang.name,
                onValueChange = { v ->
                    onUpdateProfile { p -> p.copy(languages = p.languages.map { if (it.id == lang.id) it.copy(name = v) else it }) }
                },
                label = { Text("Language") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = lang.proficiency,
                onValueChange = { v ->
                    onUpdateProfile { p -> p.copy(languages = p.languages.map { if (it.id == lang.id) it.copy(proficiency = v) else it }) }
                },
                label = { Text("Proficiency") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(onClick = {
                onUpdateProfile { p -> p.copy(languages = p.languages.filterNot { it.id == lang.id }) }
            }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

