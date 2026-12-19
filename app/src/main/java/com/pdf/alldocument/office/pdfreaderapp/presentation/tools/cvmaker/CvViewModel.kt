package com.pdf.alldocument.office.pdfreaderapp.presentation.tools.cvmaker

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pdf.alldocument.office.pdfreaderapp.BuildConfig
import com.pdf.alldocument.office.pdfreaderapp.core.ads.RewardedAdHelper
import com.pdf.alldocument.office.pdfreaderapp.core.designsystem.ProFeatureGateDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class CvAppScreen {
    HOME,
    PROFILE_LIST,
    RESUME_BUILDER,
    CV_PREVIEW,
    DOWNLOADS,
    PDF_VIEWER
}

enum class BuilderSection(val title: String) {
    PERSONAL("Personal Details"),
    OBJECTIVE("Objective"),
    EXPERIENCE("Experience"),
    EDUCATION("Education"),
    SKILLS("Skills"),
    PROJECTS("Projects"),
    LANGUAGES("Languages")
}

data class CvUiState(
    val currentScreen: CvAppScreen = CvAppScreen.HOME,
    val backStack: List<CvAppScreen> = emptyList(),
    val profiles: List<CvProfile> = emptyList(),
    val activeProfile: CvProfile = CvProfile(),
    val activeBuilderSection: BuilderSection? = null,
    val templates: List<CvTemplate> = CvTemplates.all,
    val selectedCategory: TemplateCategory = TemplateCategory.ALL,
    val isGridLayout: Boolean = true,
    val selectedTemplate: CvTemplate = CvTemplates.all.first(),
    val unlockedTemplateIds: Set<String> = emptySet(),
    val paperSize: PaperSize = PaperSize.A4,
    val savedCvs: List<SavedCvRecord> = emptyList(),
    val activePdfRecord: SavedCvRecord? = null,
    val isGeneratingPdf: Boolean = false,
    val isGeneratingAi: Boolean = false,
    val statusMessage: String? = null
)

class CvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CvRepository(application.applicationContext)
    private val aiClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val _uiState = MutableStateFlow(CvUiState())
    val uiState: StateFlow<CvUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val loadedProfiles = repository.loadProfiles()
            val loadedCvs = repository.loadSavedCvs()
            _uiState.update {
                it.copy(
                    profiles = loadedProfiles,
                    savedCvs = loadedCvs,
                    activeProfile = loadedProfiles.firstOrNull() ?: CvProfile()
                )
            }
        }
    }

    fun navigateTo(screen: CvAppScreen) {
        _uiState.update { state ->
            if (state.currentScreen == screen) state
            else state.copy(
                backStack = state.backStack + state.currentScreen,
                currentScreen = screen
            )
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.currentScreen == CvAppScreen.RESUME_BUILDER && state.activeBuilderSection != null) {
            _uiState.update { it.copy(activeBuilderSection = null) }
            return true
        }
        val stack = state.backStack
        if (stack.isEmpty()) return false
        _uiState.update {
            it.copy(
                currentScreen = stack.last(),
                backStack = stack.dropLast(1),
                activeBuilderSection = null
            )
        }
        return true
    }

    fun openBuilderSection(section: BuilderSection?) {
        _uiState.update { it.copy(activeBuilderSection = section) }
    }

    fun createNewProfile() {
        _uiState.update {
            it.copy(
                activeProfile = CvProfile(id = UUID.randomUUID().toString(), profileTitle = "New Resume"),
                activeBuilderSection = null
            )
        }
        navigateTo(CvAppScreen.RESUME_BUILDER)
    }

    fun editProfile(profile: CvProfile) {
        _uiState.update { it.copy(activeProfile = profile, activeBuilderSection = null) }
        navigateTo(CvAppScreen.RESUME_BUILDER)
    }

    fun openPreviewForProfile(profile: CvProfile) {
        _uiState.update { it.copy(activeProfile = profile) }
        navigateTo(CvAppScreen.CV_PREVIEW)
    }

    fun updateActiveProfile(transform: (CvProfile) -> CvProfile) {
        _uiState.update { state ->
            state.copy(activeProfile = transform(state.activeProfile).copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun saveActiveProfile(goToPreview: Boolean = false) {
        viewModelScope.launch {
            val current = _uiState.value.activeProfile.copy(updatedAt = System.currentTimeMillis())
            val updatedList = _uiState.value.profiles
                .filterNot { it.id == current.id }
                .let { listOf(current) + it }
            repository.saveProfiles(updatedList)
            _uiState.update {
                it.copy(
                    profiles = updatedList,
                    activeProfile = current,
                    statusMessage = if (goToPreview) null else "Profile saved"
                )
            }
            if (goToPreview) {
                navigateTo(CvAppScreen.CV_PREVIEW)
            }
        }
    }

    fun deleteProfile(profile: CvProfile) {
        viewModelScope.launch {
            val updatedList = _uiState.value.profiles.filterNot { it.id == profile.id }
            repository.saveProfiles(updatedList)
            _uiState.update { it.copy(profiles = updatedList, statusMessage = "Profile deleted") }
        }
    }

    fun setProfilePhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val path = repository.copyPickedPhotoToInternal(uri)
            if (path != null) {
                updateActiveProfile { p ->
                    p.copy(personalInfo = p.personalInfo.copy(photoPath = path))
                }
            }
        }
    }

    fun clearProfilePhoto() {
        updateActiveProfile { p ->
            p.copy(personalInfo = p.personalInfo.copy(photoPath = null))
        }
    }

    fun selectCategory(category: TemplateCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleGridList() {
        _uiState.update { it.copy(isGridLayout = !it.isGridLayout) }
    }

    fun selectTemplate(template: CvTemplate) {
        _uiState.update { it.copy(selectedTemplate = template) }
        navigateTo(CvAppScreen.PROFILE_LIST)
    }

    fun unlockTemplate(templateId: String) {
        _uiState.update { it.copy(unlockedTemplateIds = it.unlockedTemplateIds + templateId) }
    }

    fun selectPaperSize(size: PaperSize) {
        _uiState.update { it.copy(paperSize = size) }
    }

    fun generateAndSavePdf(isPro: Boolean = false) {
        val state = _uiState.value
        if (state.isGeneratingPdf) return
        if (!isPro && state.selectedTemplate.isPremium && state.selectedTemplate.id !in state.unlockedTemplateIds) {
            _uiState.update { it.copy(statusMessage = "This template is locked. Upgrade to PRO or unlock it first.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingPdf = true) }
            runCatching {
                val current = state.activeProfile.copy(updatedAt = System.currentTimeMillis())
                val updatedProfiles = state.profiles.filterNot { it.id == current.id }.let { listOf(current) + it }
                repository.saveProfiles(updatedProfiles)

                val result = PdfGenerator.generateCvPdf(
                    profile = current,
                    template = state.selectedTemplate,
                    paperSize = state.paperSize,
                    outputDir = repository.resumesDir
                )

                val record = SavedCvRecord(
                    title = result.file.name,
                    profileName = current.personalInfo.fullName.ifBlank { current.profileTitle },
                    templateName = state.selectedTemplate.name,
                    filePath = result.file.absolutePath,
                    sizeBytes = result.file.length(),
                    pageCount = result.pageCount
                )
                val updatedCvs = listOf(record) + state.savedCvs
                repository.saveSavedCvs(updatedCvs)

                _uiState.update {
                    it.copy(
                        profiles = updatedProfiles,
                        activeProfile = current,
                        savedCvs = updatedCvs,
                        activePdfRecord = record,
                        isGeneratingPdf = false,
                        statusMessage = "PDF saved (${result.pageCount} page${if (result.pageCount > 1) "s" else ""})"
                    )
                }
                navigateTo(CvAppScreen.PDF_VIEWER)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isGeneratingPdf = false,
                        statusMessage = "Failed to generate PDF: ${err.message}"
                    )
                }
            }
        }
    }

    fun openPdfRecord(record: SavedCvRecord) {
        _uiState.update { it.copy(activePdfRecord = record) }
        navigateTo(CvAppScreen.PDF_VIEWER)
    }

    fun deletePdfRecord(record: SavedCvRecord) {
        viewModelScope.launch {
            runCatching { File(record.filePath).delete() }
            val updated = _uiState.value.savedCvs.filterNot { it.id == record.id }
            repository.saveSavedCvs(updated)
            _uiState.update { it.copy(savedCvs = updated, statusMessage = "PDF deleted") }
        }
    }

    suspend fun exportProfileJson(profile: CvProfile): String = repository.exportProfileJson(profile)

    fun importProfileFromJson(jsonText: String) {
        viewModelScope.launch {
            val imported = repository.importProfileJson(jsonText)
            if (imported != null) {
                val updated = listOf(imported) + _uiState.value.profiles
                repository.saveProfiles(updated)
                _uiState.update { it.copy(profiles = updated, statusMessage = "Profile imported") }
            } else {
                _uiState.update { it.copy(statusMessage = "Invalid .icv / JSON file") }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun generateAiContent(prompt: String, onSuccess: (String) -> Unit) {
        val apiKey = BuildConfig.GROQ_API_KEY
        if (apiKey.isBlank()) {
            _uiState.update { it.copy(statusMessage = "AI service is not configured yet.") }
            return
        }
        if (_uiState.value.isGeneratingAi) return

        _uiState.update { it.copy(isGeneratingAi = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                executeGroqCompletion(apiKey, "llama-3.3-70b-versatile", prompt)
                    ?: executeGroqCompletion(apiKey, "llama-3.1-8b-instant", prompt)
            }
            _uiState.update { it.copy(isGeneratingAi = false) }
            if (!result.isNullOrBlank()) {
                onSuccess(result.trim())
            } else {
                _uiState.update { it.copy(statusMessage = "Could not generate AI content. Please try again.") }
            }
        }
    }

    private fun executeGroqCompletion(apiKey: String, model: String, prompt: String): String? {
        return try {
            val body = JSONObject().apply {
                put("model", model)
                put("temperature", 0.5)
                put("max_tokens", 280)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "system")
                        put("content", "You are an expert resume writer. Return only the requested text with no markdown headings or preamble.")
                    })
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    })
                })
            }.toString()

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            aiClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
            }
        } catch (_: Exception) {
            null
        }
    }
}


@Composable
fun CvMakerEntryScreen(
    isPro: Boolean = false,
    rewardedAdHelper: RewardedAdHelper? = null,
    onNavigateToPremium: () -> Unit = {},
    vm: CvViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as? Activity

    var showMultiProfileGate by remember { mutableStateOf(false) }
    var pendingAiRequest by remember { mutableStateOf<Pair<String, (String) -> Unit>?>(null) }
    var pendingLockedTemplate by remember { mutableStateOf<CvTemplate?>(null) }
    var isLoadingRewardedAd by remember { mutableStateOf(false) }

    LaunchedEffect(pendingLockedTemplate, showMultiProfileGate, pendingAiRequest) {
        if (!isPro && (pendingLockedTemplate != null || showMultiProfileGate || pendingAiRequest != null)) {
            rewardedAdHelper?.loadAd(context)
        }
    }

    pendingLockedTemplate?.let { tpl ->
        ProFeatureGateDialog(
            title = "Premium CV Template",
            description = "\"${tpl.name}\" is a PRO template. Upgrade to PRO to unlock all 55 CV templates, or watch 1 short ad to unlock this template.",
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
                            vm.unlockTemplate(tpl.id)
                            vm.selectTemplate(tpl)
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

    if (showMultiProfileGate) {
        ProFeatureGateDialog(
            title = "Multiple CV Profiles",
            description = "Free users can save 1 CV profile. Upgrade to PRO for unlimited CV profiles or watch a short video ad to create another.",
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
                            showMultiProfileGate = false
                            vm.createNewProfile()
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
            onDismiss = { showMultiProfileGate = false }
        )
    }

    pendingAiRequest?.let { (prompt, onResult) ->
        ProFeatureGateDialog(
            title = "AI Resume Writer",
            description = "Generate tailored career summaries and punchy experience bullets with AI. Upgrade to PRO for unlimited access or watch 1 ad.",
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
                            pendingAiRequest = null
                            vm.generateAiContent(prompt, onResult)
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
            onDismiss = { pendingAiRequest = null }
        )
    }

    var pendingExportProfile by remember {
        mutableStateOf<CvProfile?>(null)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val profile = pendingExportProfile
        pendingExportProfile = null
        if (uri != null && profile != null) {
            scope.launch {
                val json = vm.exportProfileJson(profile)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray())
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
                if (text != null) vm.importProfileFromJson(text)
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    BackHandler(enabled = state.backStack.isNotEmpty()) {
        vm.navigateBack()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier.padding(innerPadding)
        ) {
            Crossfade(targetState = state.currentScreen, label = "cv_screen") { screen ->
                when (screen) {
                    CvAppScreen.HOME -> TemplateGalleryScreen(
                        templates = state.templates,
                        selectedCategory = state.selectedCategory,
                        isGridLayout = state.isGridLayout,
                        savedPdfCount = state.savedCvs.size,
                        profileCount = state.profiles.size,
                        isPro = isPro,
                        unlockedTemplateIds = state.unlockedTemplateIds,
                        onSelectCategory = { vm.selectCategory(it) },
                        onToggleLayout = { vm.toggleGridList() },
                        onOpenDownloads = { vm.navigateTo(CvAppScreen.DOWNLOADS) },
                        onOpenProfiles = { vm.navigateTo(CvAppScreen.PROFILE_LIST) },
                        onTemplateSelected = { tpl ->
                            if (isPro || !tpl.isPremium || tpl.id in state.unlockedTemplateIds) {
                                vm.selectTemplate(tpl)
                            } else {
                                pendingLockedTemplate = tpl
                            }
                        }
                    )

                    CvAppScreen.PROFILE_LIST -> ProfileListScreen(
                        profiles = state.profiles,
                        onBack = { vm.navigateBack() },
                        onCreateNew = {
                            if (isPro || state.profiles.isEmpty()) {
                                vm.createNewProfile()
                            } else {
                                showMultiProfileGate = true
                            }
                        },
                        onEditProfile = { vm.editProfile(it) },
                        onViewCv = { vm.openPreviewForProfile(it) },
                        onExportProfile = { p ->
                            pendingExportProfile = p
                            exportLauncher.launch("CV_${p.profileTitle.replace(" ", "_")}.icv")
                        },
                        onImportProfile = {
                            importLauncher.launch(arrayOf("*/*"))
                        },
                        onDeleteProfile = { vm.deleteProfile(it) }
                    )

                    CvAppScreen.RESUME_BUILDER -> ResumeBuilderScreen(
                        profile = state.activeProfile,
                        activeSection = state.activeBuilderSection,
                        isPro = isPro,
                        isGeneratingAi = state.isGeneratingAi,
                        onBack = { vm.navigateBack() },
                        onOpenSection = { vm.openBuilderSection(it) },
                        onUpdateProfile = { vm.updateActiveProfile(it) },
                        onRequestAiGenerate = { prompt, onResult ->
                            if (isPro) {
                                vm.generateAiContent(prompt, onResult)
                            } else {
                                pendingAiRequest = prompt to onResult
                            }
                        },
                        onPickPhotoUri = { vm.setProfilePhotoFromUri(it) },
                        onClearPhoto = { vm.clearProfilePhoto() },
                        onSaveOnly = { vm.saveActiveProfile(goToPreview = false) },
                        onViewCv = { vm.saveActiveProfile(goToPreview = true) }
                    )

                    CvAppScreen.CV_PREVIEW -> CvPreviewScreen(
                        profile = state.activeProfile,
                        template = state.selectedTemplate,
                        paperSize = state.paperSize,
                        isGenerating = state.isGeneratingPdf,
                        onBack = { vm.navigateBack() },
                        onEditProfile = { vm.navigateTo(CvAppScreen.RESUME_BUILDER) },
                        onSelectPaperSize = { vm.selectPaperSize(it) },
                        onGeneratePdf = { vm.generateAndSavePdf(isPro) }
                    )

                    CvAppScreen.DOWNLOADS -> DownloadsScreen(
                        records = state.savedCvs,
                        onBack = { vm.navigateBack() },
                        onOpenPdf = { vm.openPdfRecord(it) },
                        onDeletePdf = { vm.deletePdfRecord(it) }
                    )

                    CvAppScreen.PDF_VIEWER -> CvPdfViewerScreen(
                        record = state.activePdfRecord,
                        onBack = { vm.navigateBack() },
                        onDelete = { vm.deletePdfRecord(it) }
                    )
                }
            }
        }
    }
}
