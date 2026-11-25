package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfGenerator {

    data class GenerationResult(
        val file: File,
        val pageCount: Int
    )

    suspend fun generateCvPdf(
        profile: CvProfile,
        template: CvTemplate,
        paperSize: PaperSize,
        outputDir: File
    ): GenerationResult = withContext(Dispatchers.IO) {
        if (!outputDir.exists()) outputDir.mkdirs()
        val safeName = profile.personalInfo.fullName.ifBlank { profile.profileTitle }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(24)
        val outFile = File(outputDir, "CV_${safeName}_${System.currentTimeMillis()}.pdf")

        val pageW = paperSize.widthPts
        val pageH = paperSize.heightPts
        val document = PdfDocument()

        val primaryInt = template.primaryColorHex.toInt()
        val accentInt = template.accentColorHex.toInt()
        val sidebarBgInt = template.sidebarBgHex.toInt()

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val margin = 36f
        val style = template.layoutStyle
        val isLeftSidebar = style == TemplateLayoutStyle.MODERN_SIDEBAR || style == TemplateLayoutStyle.CASCADE_DARK_SIDEBAR
        val isRightSidebar = style == TemplateLayoutStyle.RIGHT_SIDEBAR || style == TemplateLayoutStyle.CASCADE_RIGHT_DARK
        val isDarkSidebar = style == TemplateLayoutStyle.CASCADE_DARK_SIDEBAR || style == TemplateLayoutStyle.CASCADE_RIGHT_DARK
        val isSidebar = isLeftSidebar || isRightSidebar
        val isPillStripe = style == TemplateLayoutStyle.PILL_HEADER_STRIPE || style == TemplateLayoutStyle.RIGHT_STRIPE_PILLS
        val isTwoCol = style == TemplateLayoutStyle.TWO_COLUMN_SPLIT ||
            style == TemplateLayoutStyle.TWO_COLUMN_WHITE ||
            style == TemplateLayoutStyle.CUBIC_HEADER_PANEL ||
            style == TemplateLayoutStyle.CUBIC_LEFT_PANEL ||
            style == TemplateLayoutStyle.NOVO_FRAMED_TWO_COL ||
            style == TemplateLayoutStyle.BOTTOM_ACCENT_SPLIT
        val isCubic = style == TemplateLayoutStyle.CUBIC_HEADER_PANEL || style == TemplateLayoutStyle.CUBIC_LEFT_PANEL
        val sidebarW = if (isSidebar) pageW * 0.32f else 0f
        val mainLeft = when {
            isLeftSidebar -> sidebarW + 20f
            style == TemplateLayoutStyle.PILL_HEADER_STRIPE -> margin + 10f
            else -> margin
        }
        val mainWidth = pageW - mainLeft - (if (isRightSidebar) sidebarW + 14f else margin)

        if (isLeftSidebar) {
            drawSidebarBackground(canvas, 0f, sidebarW, pageH.toFloat(), if (isDarkSidebar) primaryInt else sidebarBgInt, primaryInt)
            drawSidebarContent(canvas, profile, 18f, sidebarW - 30f, primaryInt, accentInt, isDarkSidebar)
        } else if (isRightSidebar) {
            val rightStart = pageW - sidebarW
            drawSidebarBackground(canvas, rightStart, pageW.toFloat(), pageH.toFloat(), if (isDarkSidebar) primaryInt else sidebarBgInt, primaryInt)
            drawSidebarContent(canvas, profile, rightStart + 14f, sidebarW - 28f, primaryInt, accentInt, isDarkSidebar)
        } else if (isPillStripe) {
            val stripePaint = Paint().apply { color = primaryInt; this.style = Paint.Style.FILL }
            val stripeX = if (style == TemplateLayoutStyle.RIGHT_STRIPE_PILLS) pageW - 12f else 0f
            canvas.drawRect(stripeX, 0f, stripeX + 12f, pageH.toFloat(), stripePaint)
        }

        var y = when {
            isSidebar -> drawMainHeader(canvas, profile, mainLeft, mainWidth, primaryInt, accentInt, compact = true)
            style == TemplateLayoutStyle.CENTERED_HERO ||
                style == TemplateLayoutStyle.CENTERED_PILLS ||
                style == TemplateLayoutStyle.CANVA_PILLS_CENTER -> drawCenteredHeroHeader(canvas, profile, pageW.toFloat(), margin, primaryInt, accentInt)
            style == TemplateLayoutStyle.TIMELINE_ACCENT -> drawTimelineHeader(canvas, profile, mainLeft, mainWidth, primaryInt, accentInt)
            style == TemplateLayoutStyle.NOVO_FRAMED_HEADER ||
                style == TemplateLayoutStyle.NOVO_FRAMED_TWO_COL -> drawNovoFramedHeader(canvas, profile, mainLeft, mainWidth, primaryInt, accentInt)
            else -> drawFullWidthHeader(canvas, profile, template, pageW.toFloat(), mainLeft, mainWidth, primaryInt, accentInt)
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageH - margin) {
                document.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                if (isLeftSidebar) {
                    drawSidebarBackground(canvas, 0f, sidebarW, pageH.toFloat(), if (isDarkSidebar) primaryInt else sidebarBgInt, primaryInt)
                } else if (isRightSidebar) {
                    drawSidebarBackground(canvas, pageW - sidebarW, pageW.toFloat(), pageH.toFloat(), sidebarBgInt, primaryInt)
                } else if (isPillStripe) {
                    val stripePaint = Paint().apply { color = primaryInt; this.style = Paint.Style.FILL }
                    canvas.drawRect(0f, 0f, 12f, pageH.toFloat(), stripePaint)
                }
                y = margin
            }
        }

        if (isTwoCol) {
            val colGap = 18f
            val colW = (mainWidth - colGap) / 2f
            val leftX = mainLeft
            val rightX = mainLeft + colW + colGap
            if (isCubic) {
                val panelPaint = Paint().apply { color = Color.parseColor("#F1F5F9"); this.style = Paint.Style.FILL }
                canvas.drawRect(rightX - 10f, y - 10f, pageW.toFloat(), pageH.toFloat(), panelPaint)
            }
            var ly = y
            var ry = y

            if (profile.objective.isNotBlank()) {
                ly = drawSectionTitle(canvas, "SUMMARY", leftX, ly, colW, primaryInt, isPillStripe)
                ly = drawWrappedText(canvas, profile.objective, leftX, ly, colW, 10f, Color.DKGRAY) + 10f
            }
            if (profile.experience.isNotEmpty()) {
                ly = drawSectionTitle(canvas, "WORK EXPERIENCE", leftX, ly, colW, primaryInt, isPillStripe)
                profile.experience.forEach { exp ->
                    val titleLine = listOf(exp.jobTitle, exp.company).filter { it.isNotBlank() }.joinToString(" â€¢ ")
                    ly = drawWrappedText(canvas, titleLine.ifBlank { "Role" }, leftX, ly, colW, 10.5f, Color.BLACK, bold = true)
                    val dates = listOf(exp.startDate, exp.endDate).filter { it.isNotBlank() }.joinToString(" â€“ ")
                    if (dates.isNotBlank()) ly = drawWrappedText(canvas, dates, leftX, ly, colW, 9f, accentInt)
                    if (exp.description.isNotBlank()) ly = drawWrappedText(canvas, exp.description, leftX, ly + 2f, colW, 9.5f, Color.DKGRAY)
                    ly += 8f
                }
            }
            if (profile.projects.isNotEmpty()) {
                ly = drawSectionTitle(canvas, "PROJECTS", leftX, ly, colW, primaryInt, isPillStripe)
                profile.projects.forEach { proj ->
                    ly = drawWrappedText(canvas, proj.title.ifBlank { "Project" }, leftX, ly, colW, 10.5f, Color.BLACK, bold = true)
                    if (proj.description.isNotBlank()) ly = drawWrappedText(canvas, proj.description, leftX, ly + 2f, colW, 9.5f, Color.DKGRAY)
                    ly += 8f
                }
            }

            if (profile.education.isNotEmpty()) {
                ry = drawSectionTitle(canvas, "EDUCATION", rightX, ry, colW, primaryInt, isPillStripe)
                profile.education.forEach { edu ->
                    val degLine = listOf(edu.degree, edu.institution).filter { it.isNotBlank() }.joinToString(" â€” ")
                    ry = drawWrappedText(canvas, degLine.ifBlank { "Degree" }, rightX, ry, colW, 10.5f, Color.BLACK, bold = true)
                    val sub = listOf(listOf(edu.startYear, edu.endYear).filter { it.isNotBlank() }.joinToString(" â€“ "), edu.gradeOrDetails).filter { it.isNotBlank() }.joinToString(" | ")
                    if (sub.isNotBlank()) ry = drawWrappedText(canvas, sub, rightX, ry, colW, 9f, Color.GRAY)
                    ry += 8f
                }
            }
            if (profile.skills.isNotEmpty()) {
                ry = drawSectionTitle(canvas, "SKILLS", rightX, ry, colW, primaryInt, isPillStripe)
                profile.skills.forEach { s ->
                    ry = drawWrappedText(canvas, "â€¢ ${s.name} (${s.level}/5)", rightX, ry, colW, 9.5f, Color.DKGRAY) + 3f
                }
                ry += 8f
            }
            if (profile.languages.isNotEmpty()) {
                ry = drawSectionTitle(canvas, "LANGUAGES", rightX, ry, colW, primaryInt, isPillStripe)
                profile.languages.forEach { l ->
                    ry = drawWrappedText(canvas, "${l.name} â€” ${l.proficiency}", rightX, ry, colW, 9.5f, Color.DKGRAY) + 3f
                }
            }

            document.finishPage(page)
            FileOutputStream(outFile).use { fos -> document.writeTo(fos) }
            document.close()
            return@withContext GenerationResult(file = outFile, pageCount = pageNum)
        }

        // Objective / Summary
        if (profile.objective.isNotBlank()) {
            ensureSpace(70f)
            y = drawSectionTitle(canvas, "PROFILE SUMMARY", mainLeft, y, mainWidth, primaryInt, isPillStripe)
            y = drawWrappedText(canvas, profile.objective, mainLeft, y, mainWidth, 10.5f, Color.DKGRAY)
            y += 12f
        }

        // Experience
        if (profile.experience.isNotEmpty()) {
            ensureSpace(60f)
            y = drawSectionTitle(canvas, "WORK EXPERIENCE", mainLeft, y, mainWidth, primaryInt, isPillStripe)
            profile.experience.forEach { exp ->
                ensureSpace(64f)
                val titleLine = listOfNotNull(
                    exp.jobTitle.takeIf { it.isNotBlank() },
                    exp.company.takeIf { it.isNotBlank() }
                ).joinToString(" â€¢ ")
                y = drawWrappedText(canvas, titleLine.ifBlank { "Role" }, mainLeft, y, mainWidth, 11f, Color.BLACK, bold = true)
                val dates = listOf(exp.startDate, exp.endDate).filter { it.isNotBlank() }.joinToString(" â€“ ")
                if (dates.isNotBlank()) {
                    y = drawWrappedText(canvas, dates, mainLeft, y, mainWidth, 9.5f, accentInt)
                }
                if (exp.description.isNotBlank()) {
                    y = drawWrappedText(canvas, exp.description, mainLeft, y + 2f, mainWidth, 10f, Color.DKGRAY)
                }
                y += 10f
            }
        }

        // Education
        if (profile.education.isNotEmpty()) {
            ensureSpace(60f)
            y = drawSectionTitle(canvas, "EDUCATION", mainLeft, y, mainWidth, primaryInt, isPillStripe)
            profile.education.forEach { edu ->
                ensureSpace(54f)
                val degLine = listOfNotNull(
                    edu.degree.takeIf { it.isNotBlank() },
                    edu.institution.takeIf { it.isNotBlank() }
                ).joinToString(" â€” ")
                y = drawWrappedText(canvas, degLine.ifBlank { "Degree" }, mainLeft, y, mainWidth, 11f, Color.BLACK, bold = true)
                val years = listOf(edu.startYear, edu.endYear).filter { it.isNotBlank() }.joinToString(" â€“ ")
                val sub = listOf(years, edu.gradeOrDetails).filter { it.isNotBlank() }.joinToString("  |  ")
                if (sub.isNotBlank()) {
                    y = drawWrappedText(canvas, sub, mainLeft, y, mainWidth, 9.5f, Color.GRAY)
                }
                y += 10f
            }
        }

        // Projects
        if (profile.projects.isNotEmpty()) {
            ensureSpace(60f)
            y = drawSectionTitle(canvas, "PROJECTS", mainLeft, y, mainWidth, primaryInt, isPillStripe)
            profile.projects.forEach { proj ->
                ensureSpace(50f)
                y = drawWrappedText(canvas, proj.title.ifBlank { "Project" }, mainLeft, y, mainWidth, 11f, Color.BLACK, bold = true)
                if (proj.roleOrTech.isNotBlank()) {
                    y = drawWrappedText(canvas, proj.roleOrTech, mainLeft, y, mainWidth, 9.5f, accentInt)
                }
                if (proj.description.isNotBlank()) {
                    y = drawWrappedText(canvas, proj.description, mainLeft, y + 2f, mainWidth, 10f, Color.DKGRAY)
                }
                y += 8f
            }
        }

        // If NOT sidebar, render Skills & Languages in main area
        if (!isSidebar) {
            if (profile.skills.isNotEmpty()) {
                ensureSpace(50f)
                y = drawSectionTitle(canvas, "SKILLS", mainLeft, y, mainWidth, primaryInt, isPillStripe)
                val skillsLine = profile.skills.joinToString("   â€¢   ") { it.name }
                y = drawWrappedText(canvas, skillsLine, mainLeft, y, mainWidth, 10.5f, Color.DKGRAY)
                y += 12f
            }
            if (profile.languages.isNotEmpty()) {
                ensureSpace(50f)
                y = drawSectionTitle(canvas, "LANGUAGES", mainLeft, y, mainWidth, primaryInt, isPillStripe)
                val langLine = profile.languages.joinToString("   â€¢   ") { "${it.name} (${it.proficiency})" }
                drawWrappedText(canvas, langLine, mainLeft, y, mainWidth, 10.5f, Color.DKGRAY)
            }
        }

        document.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()

        GenerationResult(file = outFile, pageCount = pageNum)
    }

    private fun drawSidebarBackground(canvas: Canvas, leftX: Float, rightX: Float, pageH: Float, bgColor: Int, primaryColor: Int) {
        val bgPaint = Paint().apply { color = bgColor; style = Paint.Style.FILL }
        canvas.drawRect(leftX, 0f, rightX, pageH, bgPaint)
        val stripePaint = Paint().apply { color = primaryColor; style = Paint.Style.FILL }
        val stripeLeft = if (leftX == 0f) 0f else rightX - 6f
        canvas.drawRect(stripeLeft, 0f, stripeLeft + 6f, pageH, stripePaint)
    }

    private fun drawSidebarContent(canvas: Canvas, profile: CvProfile, left: Float, width: Float, primaryColor: Int, accentColor: Int, darkSidebar: Boolean = false) {
        var sy = 36f
        val headingColor = if (darkSidebar) Color.WHITE else primaryColor
        val textColor = if (darkSidebar) Color.WHITE else Color.DKGRAY

        profile.personalInfo.photoPath?.let { path ->
            loadScaledBitmap(path, 90, 90)?.let { bmp ->
                val rect = RectF(left, sy, left + 76f, sy + 76f)
                canvas.drawBitmap(bmp, null, rect, null)
                sy += 90f
            }
        }

        sy = drawSectionTitle(canvas, "CONTACT", left, sy, width, headingColor)
        listOf(
            profile.personalInfo.phone,
            profile.personalInfo.email,
            profile.personalInfo.address,
            profile.personalInfo.website
        ).filter { it.isNotBlank() }.forEach { line ->
            sy = drawWrappedText(canvas, line, left, sy, width, 9.5f, textColor)
            sy += 4f
        }
        sy += 12f

        if (profile.skills.isNotEmpty()) {
            sy = drawSectionTitle(canvas, "SKILLS", left, sy, width, headingColor)
            profile.skills.forEach { skill ->
                sy = drawWrappedText(canvas, "â€¢ ${skill.name}", left, sy, width, 9.5f, textColor)
                val barBg = Paint().apply { color = if (darkSidebar) Color.argb(70, 255, 255, 255) else Color.LTGRAY }
                val barFg = Paint().apply { color = if (darkSidebar) Color.WHITE else accentColor }
                canvas.drawRect(left, sy + 2f, left + width, sy + 5f, barBg)
                val fillW = width * (skill.level.coerceIn(1, 5) / 5f)
                canvas.drawRect(left, sy + 2f, left + fillW, sy + 5f, barFg)
                sy += 12f
            }
            sy += 8f
        }

        if (profile.languages.isNotEmpty()) {
            sy = drawSectionTitle(canvas, "LANGUAGES", left, sy, width, headingColor)
            profile.languages.forEach { lang ->
                sy = drawWrappedText(canvas, "${lang.name} â€” ${lang.proficiency}", left, sy, width, 9.5f, textColor)
                sy += 4f
            }
        }
    }

    private fun drawCenteredHeroHeader(
        canvas: Canvas,
        profile: CvProfile,
        pageW: Float,
        margin: Float,
        primaryColor: Int,
        accentColor: Int
    ): Float {
        var y = 28f
        profile.personalInfo.photoPath?.let { path ->
            loadScaledBitmap(path, 90, 90)?.let { bmp ->
                val left = (pageW - 64f) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, y, left + 64f, y + 64f), null)
                y += 72f
            }
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(profile.personalInfo.fullName.ifBlank { profile.profileTitle }, pageW / 2f, y + 16f, namePaint)
        y += 24f
        if (profile.personalInfo.jobTitle.isNotBlank()) {
            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(profile.personalInfo.jobTitle, pageW / 2f, y + 10f, rolePaint)
            y += 16f
        }
        val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
            .filter { it.isNotBlank() }.joinToString("  â€¢  ")
        if (contact.isNotBlank()) {
            val cPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(contact, pageW / 2f, y + 10f, cPaint)
            y += 16f
        }
        val linePaint = Paint().apply { color = primaryColor; strokeWidth = 1.5f }
        canvas.drawLine(margin, y + 6f, pageW - margin, y + 6f, linePaint)
        return y + 18f
    }

    private fun drawTimelineHeader(
        canvas: Canvas,
        profile: CvProfile,
        left: Float,
        width: Float,
        primaryColor: Int,
        accentColor: Int
    ): Float {
        val barPaint = Paint().apply { color = primaryColor }
        canvas.drawRect(left, 34f, left + 5f, 82f, barPaint)
        var y = 34f
        y = drawWrappedText(canvas, profile.personalInfo.fullName.ifBlank { profile.profileTitle }, left + 14f, y, width - 14f, 20f, primaryColor, bold = true)
        if (profile.personalInfo.jobTitle.isNotBlank()) {
            y = drawWrappedText(canvas, profile.personalInfo.jobTitle, left + 14f, y + 2f, width - 14f, 12f, accentColor)
        }
        val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone).filter { it.isNotBlank() }.joinToString("  |  ")
        if (contact.isNotBlank()) {
            y = drawWrappedText(canvas, contact, left + 14f, y + 3f, width - 14f, 9.5f, Color.DKGRAY)
        }
        val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
        canvas.drawLine(left, y + 10f, left + width, y + 10f, linePaint)
        return y + 20f
    }

    private fun drawNovoFramedHeader(
        canvas: Canvas,
        profile: CvProfile,
        left: Float,
        width: Float,
        primaryColor: Int,
        accentColor: Int
    ): Float {
        val borderPaint = Paint().apply {
            color = primaryColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        var y = 38f
        y = drawWrappedText(canvas, profile.personalInfo.fullName.ifBlank { profile.profileTitle }, left + 12f, y, width - 24f, 20f, primaryColor, bold = true)
        if (profile.personalInfo.jobTitle.isNotBlank()) {
            y = drawWrappedText(canvas, profile.personalInfo.jobTitle, left + 12f, y + 2f, width - 24f, 12f, accentColor, bold = true)
        }
        val contact = listOf(profile.personalInfo.email, profile.personalInfo.phone, profile.personalInfo.address)
            .filter { it.isNotBlank() }.joinToString("  |  ")
        if (contact.isNotBlank()) {
            y = drawWrappedText(canvas, contact, left + 12f, y + 4f, width - 24f, 9.5f, Color.DKGRAY)
        }
        canvas.drawRoundRect(RectF(left, 28f, left + width, y + 12f), 6f, 6f, borderPaint)
        return y + 24f
    }

    private fun drawFullWidthHeader(
        canvas: Canvas,
        profile: CvProfile,
        template: CvTemplate,
        pageW: Float,
        margin: Float,
        contentWidth: Float,
        primaryColor: Int,
        accentColor: Int
    ): Float {
        val isBanner = template.layoutStyle == TemplateLayoutStyle.CLASSIC_HEADER ||
            template.layoutStyle == TemplateLayoutStyle.CLASSIC_HEADER_LEFT_PHOTO ||
            template.layoutStyle == TemplateLayoutStyle.TWO_COLUMN_SPLIT ||
            template.layoutStyle == TemplateLayoutStyle.CUBIC_HEADER_PANEL ||
            template.layoutStyle == TemplateLayoutStyle.CUBIC_LEFT_PANEL ||
            template.layoutStyle == TemplateLayoutStyle.TIMELINE_DARK_TOP ||
            template.layoutStyle == TemplateLayoutStyle.CANVA_PILLS_OVERLAP

        var y = margin
        if (isBanner) {
            val bannerPaint = Paint().apply { color = primaryColor; style = Paint.Style.FILL }
            canvas.drawRect(0f, 0f, pageW, 118f, bannerPaint)
            val textW = contentWidth - (if (profile.personalInfo.photoPath != null) 88f else 0f)
            var ty = 26f
            ty = drawWrappedText(canvas, profile.personalInfo.fullName.ifBlank { profile.profileTitle }, margin, ty, textW, 20f, Color.WHITE, bold = true)
            if (profile.personalInfo.jobTitle.isNotBlank()) {
                ty = drawWrappedText(canvas, profile.personalInfo.jobTitle, margin, ty + 2f, textW, 12f, Color.parseColor("#E2E8F0"))
            }
            val contactLine = listOf(
                profile.personalInfo.email,
                profile.personalInfo.phone,
                profile.personalInfo.address
            ).filter { it.isNotBlank() }.joinToString("  |  ")
            if (contactLine.isNotBlank()) {
                drawWrappedText(canvas, contactLine, margin, ty + 6f, textW, 9.5f, Color.WHITE)
            }
            profile.personalInfo.photoPath?.let { path ->
                loadScaledBitmap(path, 90, 90)?.let { bmp ->
                    val left = pageW - margin - 76f
                    canvas.drawBitmap(bmp, null, RectF(left, 21f, left + 76f, 97f), null)
                }
            }
            y = 138f
        } else {
            y = drawMainHeader(canvas, profile, margin, contentWidth, primaryColor, accentColor, compact = false)
        }
        return y
    }

    private fun drawMainHeader(
        canvas: Canvas,
        profile: CvProfile,
        left: Float,
        width: Float,
        primaryColor: Int,
        accentColor: Int,
        compact: Boolean
    ): Float {
        var y = 36f
        y = drawWrappedText(canvas, profile.personalInfo.fullName.ifBlank { profile.profileTitle }, left, y, width, 20f, primaryColor, bold = true)
        if (profile.personalInfo.jobTitle.isNotBlank()) {
            y = drawWrappedText(canvas, profile.personalInfo.jobTitle, left, y + 2f, width, 12f, accentColor, bold = true)
        }
        if (!compact) {
            val contactLine = listOf(
                profile.personalInfo.email,
                profile.personalInfo.phone,
                profile.personalInfo.address,
                profile.personalInfo.website
            ).filter { it.isNotBlank() }.joinToString("  |  ")
            if (contactLine.isNotBlank()) {
                y = drawWrappedText(canvas, contactLine, left, y + 4f, width, 9.5f, Color.DKGRAY)
            }
        }
        val linePaint = Paint().apply { color = primaryColor; strokeWidth = 1.5f }
        canvas.drawLine(left, y + 8f, left + width, y + 8f, linePaint)
        return y + 20f
    }

    private fun drawSectionTitle(canvas: Canvas, title: String, left: Float, y: Float, width: Float, color: Int, pill: Boolean = false): Float {
        if (pill) {
            val pillPaint = Paint().apply { this.color = color; style = Paint.Style.FILL }
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.WHITE
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val tw = textPaint.measureText(title)
            canvas.drawRoundRect(RectF(left, y, left + tw + 16f, y + 18f), 4f, 4f, pillPaint)
            canvas.drawText(title, left + 8f, y + 12.5f, textPaint)
            return y + 24f
        }
        val nextY = drawWrappedText(canvas, title, left, y, width, 11.5f, color, bold = true)
        val linePaint = Paint().apply { this.color = color; strokeWidth = 1f; alpha = 120 }
        canvas.drawLine(left, nextY + 2f, left + width, nextY + 2f, linePaint)
        return nextY + 8f
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        left: Float,
        y: Float,
        width: Float,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = sizeSp
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(left, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    private fun loadScaledBitmap(path: String, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > reqW * 2 || opts.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, decodeOpts)
    }.getOrNull()
}

