package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class CvRepository(private val context: Context) {

    private val profilesFile: File
        get() = File(context.filesDir, "profiles.json")

    private val savedCvsFile: File
        get() = File(context.filesDir, "saved_cvs.json")

    val resumesDir: File
        get() = File(context.filesDir, "resumes").apply { if (!exists()) mkdirs() }

    val photosDir: File
        get() = File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }

    suspend fun loadProfiles(): List<CvProfile> = withContext(Dispatchers.IO) {
        if (!profilesFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(profilesFile.readText())
            (0 until arr.length()).map { parseProfile(arr.getJSONObject(it)) }
                .sortedByDescending { it.updatedAt }
        }.getOrElse { emptyList() }
    }

    suspend fun saveProfiles(profiles: List<CvProfile>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        profiles.forEach { arr.put(serializeProfile(it)) }
        profilesFile.writeText(arr.toString(2))
    }

    suspend fun loadSavedCvs(): List<SavedCvRecord> = withContext(Dispatchers.IO) {
        if (!savedCvsFile.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(savedCvsFile.readText())
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.getJSONObject(idx)
                val path = obj.optString("filePath")
                if (path.isNotBlank() && File(path).exists()) {
                    SavedCvRecord(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "Resume.pdf"),
                        profileName = obj.optString("profileName", ""),
                        templateName = obj.optString("templateName", ""),
                        filePath = path,
                        sizeBytes = File(path).length(),
                        pageCount = obj.optInt("pageCount", 1),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                } else null
            }.sortedByDescending { it.createdAt }
        }.getOrElse { emptyList() }
    }

    suspend fun saveSavedCvs(records: List<SavedCvRecord>) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(JSONObject().apply {
                put("id", rec.id)
                put("title", rec.title)
                put("profileName", rec.profileName)
                put("templateName", rec.templateName)
                put("filePath", rec.filePath)
                put("sizeBytes", rec.sizeBytes)
                put("pageCount", rec.pageCount)
                put("createdAt", rec.createdAt)
            })
        }
        savedCvsFile.writeText(arr.toString(2))
    }

    suspend fun copyPickedPhotoToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(photosDir, "photo_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (outFile.exists() && outFile.length() > 0) outFile.absolutePath else null
        }.getOrNull()
    }

    suspend fun exportProfileJson(profile: CvProfile): String = withContext(Dispatchers.Default) {
        serializeProfile(profile).toString(2)
    }

    suspend fun importProfileJson(jsonText: String): CvProfile? = withContext(Dispatchers.Default) {
        runCatching {
            val parsed = parseProfile(JSONObject(jsonText))
            parsed.copy(
                id = UUID.randomUUID().toString(),
                profileTitle = "${parsed.profileTitle} (Imported)",
                updatedAt = System.currentTimeMillis()
            )
        }.getOrNull()
    }

    private fun serializeProfile(p: CvProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("profileTitle", p.profileTitle)
        put("objective", p.objective)
        put("updatedAt", p.updatedAt)
        put("personalInfo", JSONObject().apply {
            put("fullName", p.personalInfo.fullName)
            put("jobTitle", p.personalInfo.jobTitle)
            put("email", p.personalInfo.email)
            put("phone", p.personalInfo.phone)
            put("address", p.personalInfo.address)
            put("website", p.personalInfo.website)
            put("photoPath", p.personalInfo.photoPath ?: "")
        })
        put("education", JSONArray().apply {
            p.education.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("degree", e.degree)
                    put("institution", e.institution)
                    put("startYear", e.startYear)
                    put("endYear", e.endYear)
                    put("gradeOrDetails", e.gradeOrDetails)
                })
            }
        })
        put("experience", JSONArray().apply {
            p.experience.forEach { ex ->
                put(JSONObject().apply {
                    put("id", ex.id)
                    put("jobTitle", ex.jobTitle)
                    put("company", ex.company)
                    put("startDate", ex.startDate)
                    put("endDate", ex.endDate)
                    put("description", ex.description)
                })
            }
        })
        put("skills", JSONArray().apply {
            p.skills.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("level", s.level)
                })
            }
        })
        put("projects", JSONArray().apply {
            p.projects.forEach { pr ->
                put(JSONObject().apply {
                    put("id", pr.id)
                    put("title", pr.title)
                    put("roleOrTech", pr.roleOrTech)
                    put("description", pr.description)
                })
            }
        })
        put("languages", JSONArray().apply {
            p.languages.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("name", l.name)
                    put("proficiency", l.proficiency)
                })
            }
        })
    }

    private fun parseProfile(obj: JSONObject): CvProfile {
        val piObj = obj.optJSONObject("personalInfo") ?: JSONObject()
        val photo = piObj.optString("photoPath").takeIf { it.isNotBlank() }
        val eduArr = obj.optJSONArray("education") ?: JSONArray()
        val expArr = obj.optJSONArray("experience") ?: JSONArray()
        val skillArr = obj.optJSONArray("skills") ?: JSONArray()
        val projArr = obj.optJSONArray("projects") ?: JSONArray()
        val langArr = obj.optJSONArray("languages") ?: JSONArray()

        return CvProfile(
            id = obj.optString("id", UUID.randomUUID().toString()),
            profileTitle = obj.optString("profileTitle", "My Resume"),
            objective = obj.optString("objective", ""),
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
            personalInfo = PersonalInfo(
                fullName = piObj.optString("fullName", ""),
                jobTitle = piObj.optString("jobTitle", ""),
                email = piObj.optString("email", ""),
                phone = piObj.optString("phone", ""),
                address = piObj.optString("address", ""),
                website = piObj.optString("website", ""),
                photoPath = photo
            ),
            education = (0 until eduArr.length()).map { i ->
                val e = eduArr.getJSONObject(i)
                EducationItem(
                    id = e.optString("id", UUID.randomUUID().toString()),
                    degree = e.optString("degree", ""),
                    institution = e.optString("institution", ""),
                    startYear = e.optString("startYear", ""),
                    endYear = e.optString("endYear", ""),
                    gradeOrDetails = e.optString("gradeOrDetails", "")
                )
            },
            experience = (0 until expArr.length()).map { i ->
                val ex = expArr.getJSONObject(i)
                ExperienceItem(
                    id = ex.optString("id", UUID.randomUUID().toString()),
                    jobTitle = ex.optString("jobTitle", ""),
                    company = ex.optString("company", ""),
                    startDate = ex.optString("startDate", ""),
                    endDate = ex.optString("endDate", ""),
                    description = ex.optString("description", "")
                )
            },
            skills = (0 until skillArr.length()).map { i ->
                val s = skillArr.getJSONObject(i)
                SkillItem(
                    id = s.optString("id", UUID.randomUUID().toString()),
                    name = s.optString("name", ""),
                    level = s.optInt("level", 4)
                )
            },
            projects = (0 until projArr.length()).map { i ->
                val pr = projArr.getJSONObject(i)
                ProjectItem(
                    id = pr.optString("id", UUID.randomUUID().toString()),
                    title = pr.optString("title", ""),
                    roleOrTech = pr.optString("roleOrTech", ""),
                    description = pr.optString("description", "")
                )
            },
            languages = (0 until langArr.length()).map { i ->
                val l = langArr.getJSONObject(i)
                LanguageItem(
                    id = l.optString("id", UUID.randomUUID().toString()),
                    name = l.optString("name", ""),
                    proficiency = l.optString("proficiency", "Fluent")
                )
            }
        )
    }
}

