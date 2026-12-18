package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.data.local.HastRekhaDatabase
import com.example.data.local.PalmReadingEntity
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import com.example.data.model.PalmValidationResult
import com.example.data.model.UserProfile
import com.example.data.remote.GeminiApiService
import com.example.data.remote.GeminiException
import com.example.data.security.SecureKeyStore
import com.example.ui.theme.ThemeMode
import com.example.util.ImageUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PalmReadingRepository(private val context: Context) {

    private val database = HastRekhaDatabase.getInstance(context)
    private val dao = database.palmReadingDao()
    private val secureKeyStore = SecureKeyStore(context)
    private val geminiService = GeminiApiService(context)

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val reportAdapter = moshi.adapter(PalmReadingReport::class.java)

    val allReadings: Flow<List<PalmReadingReport>> = dao.observeAllReadings().map { entities ->
        entities.mapNotNull { entity ->
            runCatching { reportAdapter.fromJson(entity.reportJson) }.getOrNull()
        }
    }

    fun hasApiKey(): Boolean = secureKeyStore.hasApiKey()

    fun getApiKey(): String? = secureKeyStore.getApiKey()

    fun saveApiKey(key: String) = secureKeyStore.saveApiKey(key)

    fun clearApiKey() = secureKeyStore.clearApiKey()

    fun isConsentAccepted(): Boolean = secureKeyStore.isConsentAccepted()

    fun setConsentAccepted(accepted: Boolean) = secureKeyStore.setConsentAccepted(accepted)

    fun getThemeMode(): ThemeMode = secureKeyStore.getThemeMode()

    fun setThemeMode(mode: ThemeMode) = secureKeyStore.setThemeMode(mode)

    fun getModelId(): String = secureKeyStore.getModelId()

    fun saveModelId(modelId: String) = secureKeyStore.saveModelId(modelId)

    suspend fun validatePalmPhoto(bitmap: Bitmap, expectedSide: PalmSide): PalmValidationResult {
        val key = secureKeyStore.getApiKey().orEmpty()
        if (key.isBlank()) throw GeminiException.MissingApiKey()
        return geminiService.validatePalmPhoto(
            apiKey = key,
            bitmap = bitmap,
            expectedSide = expectedSide,
            modelId = secureKeyStore.getModelId()
        )
    }

    suspend fun analyzeAndSaveReading(
        profile: UserProfile,
        leftPath: String,
        rightPath: String
    ): PalmReadingReport {
        val key = secureKeyStore.getApiKey().orEmpty()
        if (key.isBlank()) throw GeminiException.MissingApiKey()

        val leftBitmap = ImageUtils.loadBitmapForDisplay(context, leftPath, 1024)
            ?: throw IllegalStateException("Left palm photo could not be loaded.")
        val rightBitmap = ImageUtils.loadBitmapForDisplay(context, rightPath, 1024)
            ?: throw IllegalStateException("Right palm photo could not be loaded.")

        return try {
            val report = geminiService.analyzePalms(
                apiKey = key,
                profile = profile,
                leftBitmap = leftBitmap,
                rightBitmap = rightBitmap,
                leftPath = leftPath,
                rightPath = rightPath,
                modelId = secureKeyStore.getModelId()
            )
            saveReport(report)
            report
        } finally {
            leftBitmap.recycle()
            rightBitmap.recycle()
        }
    }

    suspend fun saveReport(report: PalmReadingReport) {
        val json = reportAdapter.toJson(report)
        dao.upsertReading(
            PalmReadingEntity(
                id = report.id,
                createdAtMillis = report.createdAtMillis,
                profileName = report.profile.name,
                primaryHand = report.primaryHand.name,
                isSample = report.isSample,
                leftPhotoPath = report.leftHandPhotoPath,
                rightPhotoPath = report.rightHandPhotoPath,
                reportJson = json
            )
        )
    }

    suspend fun getReadingById(id: String): PalmReadingReport? {
        if (id == "sample-demo-aarav") {
            val existing = dao.getReadingById(id)
            if (existing != null) {
                return runCatching { reportAdapter.fromJson(existing.reportJson) }.getOrNull()
            }
            return SampleReadingProvider.createSampleReport()
        }
        val entity = dao.getReadingById(id) ?: return null
        return runCatching { reportAdapter.fromJson(entity.reportJson) }.getOrNull()
    }

    suspend fun deleteReading(report: PalmReadingReport) {
        dao.deleteReadingById(report.id)
        ImageUtils.deleteFileIfLocal(report.leftHandPhotoPath)
        ImageUtils.deleteFileIfLocal(report.rightHandPhotoPath)
    }

    suspend fun deleteAllData() {
        dao.deleteAllReadings()
        ImageUtils.deleteAllPalmFiles(context)
        secureKeyStore.clearAllUserData()
    }
}
