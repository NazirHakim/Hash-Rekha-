package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PalmReadingRepository
import com.example.data.SampleReadingProvider
import com.example.data.model.DominantHand
import com.example.data.model.Gender
import com.example.data.model.NormalizedPoint
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import com.example.data.model.PalmValidationResult
import com.example.data.model.UserProfile
import com.example.data.remote.GeminiApiService
import com.example.data.remote.GeminiException
import com.example.ui.theme.ThemeMode
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ValidationUiState {
    data object Idle : ValidationUiState
    data object Checking : ValidationUiState
    data class Valid(val path: String, val message: String) : ValidationUiState
    data class NeedsRetake(val reason: String, val previewPath: String?) : ValidationUiState
    data class Error(val message: String, val isMissingKey: Boolean = false, val isInvalidKey: Boolean = false) : ValidationUiState
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data object Analyzing : AnalysisUiState
    data class Success(val report: PalmReadingReport) : AnalysisUiState
    data class Error(
        val title: String,
        val message: String,
        val isMissingKey: Boolean = false,
        val isInvalidKey: Boolean = false
    ) : AnalysisUiState
}

data class HastRekhaUiState(
    val consentAccepted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasApiKey: Boolean = false,
    val apiKeyMasked: String = "",
    val modelId: String = GeminiApiService.DEFAULT_MODEL_ID,
    val profile: UserProfile = UserProfile(),
    val activeCaptureSide: PalmSide = PalmSide.LEFT,
    val leftPhotoPath: String? = null,
    val rightPhotoPath: String? = null,
    val leftValidation: ValidationUiState = ValidationUiState.Idle,
    val rightValidation: ValidationUiState = ValidationUiState.Idle,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val currentReport: PalmReadingReport? = null,
    val statusBannerMessage: String? = null
)

class HastRekhaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PalmReadingRepository(application)

    val savedReadings: StateFlow<List<PalmReadingReport>> = repository.allReadings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(
        HastRekhaUiState(
            consentAccepted = repository.isConsentAccepted(),
            themeMode = repository.getThemeMode(),
            hasApiKey = repository.hasApiKey(),
            apiKeyMasked = maskKey(repository.getApiKey()),
            modelId = repository.getModelId()
        )
    )
    val uiState: StateFlow<HastRekhaUiState> = _uiState.asStateFlow()

    fun setConsentAccepted(accepted: Boolean) {
        repository.setConsentAccepted(accepted)
        _uiState.update { it.copy(consentAccepted = accepted) }
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun saveApiKey(rawKey: String) {
        repository.saveApiKey(rawKey)
        val stored = repository.getApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = !stored.isNullOrBlank(),
                apiKeyMasked = maskKey(stored),
                statusBannerMessage = if (stored.isNullOrBlank()) "API key cleared." else "API key encrypted and saved on device."
            )
        }
    }

    fun saveModelId(rawModelId: String) {
        repository.saveModelId(rawModelId)
        val savedModel = repository.getModelId()
        _uiState.update {
            it.copy(
                modelId = savedModel,
                statusBannerMessage = "Gemini model set to $savedModel."
            )
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun getDecryptedApiKey(): String = repository.getApiKey().orEmpty()

    fun updateProfile(
        name: String? = null,
        gender: Gender? = null,
        dominantHand: DominantHand? = null,
        dateOfBirth: String? = null,
        timeOfBirth: String? = null,
        placeOfBirth: String? = null
    ) {
        _uiState.update { state ->
            val p = state.profile
            state.copy(
                profile = p.copy(
                    name = name ?: p.name,
                    gender = gender ?: p.gender,
                    dominantHand = dominantHand ?: p.dominantHand,
                    dateOfBirth = dateOfBirth ?: p.dateOfBirth,
                    timeOfBirth = timeOfBirth ?: p.timeOfBirth,
                    placeOfBirth = placeOfBirth ?: p.placeOfBirth
                )
            )
        }
    }

    fun startNewCaptureFlow() {
        _uiState.update {
            it.copy(
                activeCaptureSide = PalmSide.LEFT,
                leftPhotoPath = null,
                rightPhotoPath = null,
                leftValidation = ValidationUiState.Idle,
                rightValidation = ValidationUiState.Idle,
                analysisState = AnalysisUiState.Idle
            )
        }
    }

    fun setActiveCaptureSide(side: PalmSide) {
        _uiState.update { it.copy(activeCaptureSide = side) }
    }

    fun retakeActiveSide() {
        _uiState.update { state ->
            if (state.activeCaptureSide == PalmSide.LEFT) {
                state.leftPhotoPath?.let { ImageUtils.deleteFileIfLocal(it) }
                state.copy(leftPhotoPath = null, leftValidation = ValidationUiState.Idle)
            } else {
                state.rightPhotoPath?.let { ImageUtils.deleteFileIfLocal(it) }
                state.copy(rightPhotoPath = null, rightValidation = ValidationUiState.Idle)
            }
        }
    }

    fun onPhotoFromGallery(uri: Uri, side: PalmSide) {
        viewModelScope.launch {
            setValidationChecking(side)
            try {
                val savedPath = withContext(Dispatchers.IO) {
                    ImageUtils.saveNormalizedPalmFromUri(
                        getApplication(),
                        uri,
                        if (side == PalmSide.LEFT) "left" else "right"
                    )
                }
                validateSavedPalmPhoto(savedPath, side)
            } catch (e: Exception) {
                setValidationState(
                    side,
                    ValidationUiState.Error(e.message ?: "Unable to open selected photo.")
                )
            }
        }
    }

    fun onPhotoCapturedFile(tempFile: File, side: PalmSide) {
        viewModelScope.launch {
            setValidationChecking(side)
            try {
                val savedPath = withContext(Dispatchers.IO) {
                    val path = ImageUtils.saveNormalizedPalmFromFile(
                        getApplication(),
                        tempFile,
                        if (side == PalmSide.LEFT) "left" else "right"
                    )
                    tempFile.delete()
                    path
                }
                validateSavedPalmPhoto(savedPath, side)
            } catch (e: Exception) {
                tempFile.delete()
                setValidationState(
                    side,
                    ValidationUiState.Error(e.message ?: "Failed to process captured photo.")
                )
            }
        }
    }

    private suspend fun validateSavedPalmPhoto(savedPath: String, side: PalmSide) {
        if (!repository.hasApiKey()) {
            ImageUtils.deleteFileIfLocal(savedPath)
            setValidationState(
                side,
                ValidationUiState.Error(
                    message = "Please add your Gemini API key in Settings so Hast Rekha can verify your palm photo.",
                    isMissingKey = true
                )
            )
            return
        }

        val bitmap = withContext(Dispatchers.IO) {
            ImageUtils.loadBitmapForDisplay(getApplication(), savedPath, 768)
        }
        if (bitmap == null) {
            setValidationState(side, ValidationUiState.Error("Could not decode the palm photo."))
            return
        }

        try {
            val result: PalmValidationResult = repository.validatePalmPhoto(bitmap, side)
            val expectedKey = if (side == PalmSide.LEFT) "left" else "right"
            val wrongHand = result.detectedHand.equals(
                if (side == PalmSide.LEFT) "right" else "left",
                ignoreCase = true
            )

            if (!result.isValidPalm || result.isBlurry || wrongHand) {
                val reason = buildString {
                    if (!result.isValidPalm) {
                        append("We couldn't see a clear open palm. ")
                    } else if (result.isBlurry) {
                        append("The photo looks a bit blurry or dim. ")
                    } else if (wrongHand) {
                        append("This looks like your ${result.detectedHand.uppercase()} palm instead of your ${expectedKey.uppercase()} palm. ")
                    }
                    if (result.feedbackMessage.isNotBlank()) {
                        append(result.feedbackMessage)
                    }
                }.trim()
                setValidationState(side, ValidationUiState.NeedsRetake(reason, savedPath))
            } else {
                _uiState.update { state ->
                    if (side == PalmSide.LEFT) {
                        state.copy(
                            leftPhotoPath = savedPath,
                            leftValidation = ValidationUiState.Valid(
                                savedPath,
                                result.feedbackMessage.ifBlank { "Clear Left palm verified." }
                            )
                        )
                    } else {
                        state.copy(
                            rightPhotoPath = savedPath,
                            rightValidation = ValidationUiState.Valid(
                                savedPath,
                                result.feedbackMessage.ifBlank { "Clear Right palm verified." }
                            )
                        )
                    }
                }
            }
        } catch (e: GeminiException.MissingApiKey) {
            ImageUtils.deleteFileIfLocal(savedPath)
            setValidationState(side, ValidationUiState.Error(e.message ?: "Missing API key.", isMissingKey = true))
        } catch (e: GeminiException.InvalidApiKey) {
            ImageUtils.deleteFileIfLocal(savedPath)
            setValidationState(side, ValidationUiState.Error(e.message ?: "Invalid API key.", isInvalidKey = true))
        } catch (e: GeminiException) {
            ImageUtils.deleteFileIfLocal(savedPath)
            setValidationState(side, ValidationUiState.Error(e.message ?: "Could not verify photo."))
        } catch (e: Exception) {
            ImageUtils.deleteFileIfLocal(savedPath)
            setValidationState(side, ValidationUiState.Error(e.message ?: "Photo check failed."))
        } finally {
            bitmap.recycle()
        }
    }

    private fun setValidationChecking(side: PalmSide) {
        setValidationState(side, ValidationUiState.Checking)
    }

    private fun setValidationState(side: PalmSide, validation: ValidationUiState) {
        _uiState.update { state ->
            if (side == PalmSide.LEFT) {
                state.copy(leftValidation = validation)
            } else {
                state.copy(rightValidation = validation)
            }
        }
    }

    fun startAnalysis() {
        val state = _uiState.value
        val leftPath = state.leftPhotoPath
        val rightPath = state.rightPhotoPath
        if (leftPath.isNullOrBlank() || rightPath.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    analysisState = AnalysisUiState.Error(
                        title = "Photos Needed",
                        message = "Please capture and verify both your Left and Right palms first."
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(analysisState = AnalysisUiState.Analyzing) }
            try {
                val report = repository.analyzeAndSaveReading(
                    profile = state.profile,
                    leftPath = leftPath,
                    rightPath = rightPath
                )
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Success(report),
                        currentReport = report
                    )
                }
            } catch (e: GeminiException.MissingApiKey) {
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            title = "API Key Required",
                            message = e.message ?: "Please enter your Gemini API key in Settings.",
                            isMissingKey = true
                        )
                    )
                }
            } catch (e: GeminiException.InvalidApiKey) {
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            title = "Invalid Gemini API Key",
                            message = e.message ?: "Please check your Gemini API key in Settings.",
                            isInvalidKey = true
                        )
                    )
                }
            } catch (e: GeminiException.NoInternet) {
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            title = "No Internet Connection",
                            message = e.message ?: "Please connect to the internet and try again."
                        )
                    )
                }
            } catch (e: GeminiException.QuotaExceeded) {
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            title = "Quota Limit Reached",
                            message = e.message ?: "Your Gemini API quota has been exceeded."
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            title = "Analysis Interrupted",
                            message = e.message ?: "Something went wrong while analyzing your palms. Please try again."
                        )
                    )
                }
            }
        }
    }

    fun openSampleReading(): PalmReadingReport {
        val sample = SampleReadingProvider.createSampleReport()
        viewModelScope.launch {
            val saved = repository.getReadingById(sample.id) ?: sample
            _uiState.update { it.copy(currentReport = saved) }
        }
        _uiState.update { it.copy(currentReport = sample) }
        return sample
    }

    fun openSavedReading(report: PalmReadingReport) {
        _uiState.update { it.copy(currentReport = report) }
    }

    fun updateLinePoints(
        side: PalmSide,
        lineKey: String,
        newPoints: List<NormalizedPoint>
    ) {
        val report = _uiState.value.currentReport ?: return
        val updatedHand = if (side == PalmSide.LEFT) {
            report.leftHand.copy(
                lines = report.leftHand.lines.map { line ->
                    if (line.lineKey == lineKey) {
                        line.copy(points = newPoints, isVisible = newPoints.isNotEmpty())
                    } else line
                }
            )
        } else {
            report.rightHand.copy(
                lines = report.rightHand.lines.map { line ->
                    if (line.lineKey == lineKey) {
                        line.copy(points = newPoints, isVisible = newPoints.isNotEmpty())
                    } else line
                }
            )
        }
        val updatedReport = if (side == PalmSide.LEFT) {
            report.copy(leftHand = updatedHand)
        } else {
            report.copy(rightHand = updatedHand)
        }
        _uiState.update { it.copy(currentReport = updatedReport) }
        viewModelScope.launch {
            repository.saveReport(updatedReport)
        }
    }

    fun deleteReading(report: PalmReadingReport) {
        viewModelScope.launch {
            repository.deleteReading(report)
            if (_uiState.value.currentReport?.id == report.id) {
                _uiState.update { it.copy(currentReport = null) }
            }
        }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repository.deleteAllData()
            _uiState.update {
                HastRekhaUiState(
                    consentAccepted = false,
                    themeMode = it.themeMode,
                    hasApiKey = false,
                    apiKeyMasked = "",
                    modelId = GeminiApiService.DEFAULT_MODEL_ID,
                    statusBannerMessage = "All photos, readings, and encrypted keys have been deleted from this device."
                )
            }
        }
    }

    private fun maskKey(key: String?): String {
        if (key.isNullOrBlank()) return ""
        return if (key.length <= 8) "••••••••"
        else "${key.take(4)}••••••••${key.takeLast(4)}"
    }
}
