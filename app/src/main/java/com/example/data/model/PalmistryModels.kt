package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LineColorFate
import com.example.ui.theme.LineColorHead
import com.example.ui.theme.LineColorHeart
import com.example.ui.theme.LineColorLife
import com.example.ui.theme.LineColorMarriage
import com.example.ui.theme.LineColorSun
import com.squareup.moshi.JsonClass

enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    PREFER_NOT_TO_SAY("Prefer not to say")
}

enum class DominantHand(val label: String) {
    RIGHT("Right"),
    LEFT("Left"),
    AMBIDEXTROUS("Ambidextrous")
}

enum class PalmSide(val label: String, val shortLabel: String) {
    LEFT("Left Palm", "Left"),
    RIGHT("Right Palm", "Right")
}

enum class PalmLineType(
    val key: String,
    val displayName: String,
    val sanskritName: String,
    val filterCategory: String,
    val color: Color
) {
    LIFE("life", "Life Line", "Jeevan Rekha", "Life", LineColorLife),
    HEAD("head", "Head Line", "Mastishk Rekha", "Head", LineColorHead),
    HEART("heart", "Heart Line", "Hridaya Rekha", "Heart", LineColorHeart),
    FATE("fate", "Fate Line", "Bhagya Rekha", "Career", LineColorFate),
    SUN("sun", "Sun Line", "Surya Rekha", "Money", LineColorSun),
    MARRIAGE("marriage", "Marriage Line", "Vivah Rekha", "Marriage", LineColorMarriage);

    companion object {
        fun fromKey(key: String): PalmLineType? =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) }
    }
}

@JsonClass(generateAdapter = true)
data class UserProfile(
    val name: String = "",
    val gender: Gender = Gender.PREFER_NOT_TO_SAY,
    val dominantHand: DominantHand = DominantHand.RIGHT,
    val dateOfBirth: String = "",
    val timeOfBirth: String = "",
    val placeOfBirth: String = ""
)

@JsonClass(generateAdapter = true)
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@JsonClass(generateAdapter = true)
data class PalmLineReading(
    val lineKey: String,
    val displayName: String,
    val sanskritName: String = "",
    val isVisible: Boolean = true,
    val visibilityConfidence: Float = 0f,
    val points: List<NormalizedPoint> = emptyList(),
    val observed: String = "",
    val traditionalMeaning: String = ""
)

@JsonClass(generateAdapter = true)
data class PalmMountReading(
    val name: String,
    val prominence: String = "Balanced",
    val observed: String = "",
    val meaning: String = ""
)

@JsonClass(generateAdapter = true)
data class HandAnalysisDetail(
    val handShape: String = "",
    val fingerFeatures: String = "",
    val lines: List<PalmLineReading> = emptyList(),
    val mounts: List<PalmMountReading> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ReadingSections(
    val traditionConventionNote: String = "",
    val personality: String = "",
    val career: String = "",
    val money: String = "",
    val marriageAndRelationships: String = "",
    val generalVitality: String = "",
    val strengths: String = "",
    val cautions: String = "",
    val leftVsRightComparison: String = ""
)

@JsonClass(generateAdapter = true)
data class HindiReadingSections(
    val overview: String = "",
    val personality: String = "",
    val career: String = "",
    val money: String = "",
    val marriageAndRelationships: String = "",
    val generalVitality: String = "",
    val strengths: String = "",
    val cautions: String = "",
    val leftVsRightComparison: String = ""
)

@JsonClass(generateAdapter = true)
data class PalmReadingReport(
    val id: String,
    val createdAtMillis: Long,
    val isSample: Boolean = false,
    val profile: UserProfile,
    val primaryHand: PalmSide,
    val leftHandPhotoPath: String,
    val rightHandPhotoPath: String,
    val leftHand: HandAnalysisDetail,
    val rightHand: HandAnalysisDetail,
    val sections: ReadingSections,
    val hindiSections: HindiReadingSections = HindiReadingSections()
)

@JsonClass(generateAdapter = true)
data class PalmValidationResult(
    val isValidPalm: Boolean = false,
    val detectedHand: String = "unknown",
    val isBlurry: Boolean = false,
    val confidence: Float = 0f,
    val feedbackMessage: String = ""
)
