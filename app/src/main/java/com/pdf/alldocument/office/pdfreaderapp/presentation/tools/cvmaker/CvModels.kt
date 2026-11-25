package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import java.util.UUID

enum class TemplateCategory(val label: String) {
    ALL("All"),
    PROFESSIONAL("Professional"),
    MODERN("Modern")
}

enum class TemplateLayoutStyle {
    CASCADE_DARK_SIDEBAR,
    CASCADE_RIGHT_DARK,
    MODERN_SIDEBAR,
    RIGHT_SIDEBAR,
    CUBIC_HEADER_PANEL,
    CUBIC_LEFT_PANEL,
    CANVA_PILLS_OVERLAP,
    CANVA_PILLS_CENTER,
    NOVO_FRAMED_HEADER,
    NOVO_FRAMED_TWO_COL,
    CLASSIC_HEADER,
    CLASSIC_HEADER_LEFT_PHOTO,
    MINIMAL_EXECUTIVE,
    MINIMAL_DOUBLE_RULE,
    CENTERED_HERO,
    CENTERED_PILLS,
    TWO_COLUMN_SPLIT,
    TWO_COLUMN_WHITE,
    TIMELINE_ACCENT,
    TIMELINE_DARK_TOP,
    PILL_HEADER_STRIPE,
    RIGHT_STRIPE_PILLS,
    TOP_ACCENT_BAR,
    BOTTOM_ACCENT_SPLIT,
    CORNER_ACCENT_MODERN
}

enum class PaperSize(val label: String, val widthPts: Int, val heightPts: Int) {
    A4("A4 (210 Ã— 297 mm)", 595, 842),
    LETTER("US Letter (8.5 Ã— 11 in)", 612, 792)
}

data class CvTemplate(
    val id: String,
    val displayNumber: Int,
    val name: String,
    val category: TemplateCategory,
    val layoutStyle: TemplateLayoutStyle,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val sidebarBgHex: Long = 0xFFF4F6F9,
    val isPremium: Boolean = false
)

data class PersonalInfo(
    val fullName: String = "",
    val jobTitle: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val website: String = "",
    val photoPath: String? = null
)

data class EducationItem(
    val id: String = UUID.randomUUID().toString(),
    val degree: String = "",
    val institution: String = "",
    val startYear: String = "",
    val endYear: String = "",
    val gradeOrDetails: String = ""
)

data class ExperienceItem(
    val id: String = UUID.randomUUID().toString(),
    val jobTitle: String = "",
    val company: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val description: String = ""
)

data class ProjectItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val roleOrTech: String = "",
    val description: String = ""
)

data class SkillItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val level: Int = 4 // 1..5
)

data class LanguageItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val proficiency: String = "Fluent"
)

data class CvProfile(
    val id: String = UUID.randomUUID().toString(),
    val profileTitle: String = "My Resume",
    val personalInfo: PersonalInfo = PersonalInfo(),
    val objective: String = "",
    val education: List<EducationItem> = emptyList(),
    val experience: List<ExperienceItem> = emptyList(),
    val skills: List<SkillItem> = emptyList(),
    val projects: List<ProjectItem> = emptyList(),
    val languages: List<LanguageItem> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SavedCvRecord(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val profileName: String,
    val templateName: String,
    val filePath: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)

