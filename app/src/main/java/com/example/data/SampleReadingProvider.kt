package com.example.data

import com.example.data.model.DominantHand
import com.example.data.model.Gender
import com.example.data.model.HandAnalysisDetail
import com.example.data.model.HindiReadingSections
import com.example.data.model.NormalizedPoint
import com.example.data.model.PalmLineReading
import com.example.data.model.PalmMountReading
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import com.example.data.model.ReadingSections
import com.example.data.model.UserProfile
import com.example.util.ImageUtils

object SampleReadingProvider {

    fun createSampleReport(): PalmReadingReport {
        val rightLines = listOf(
            PalmLineReading(
                lineKey = "life",
                displayName = "Life Line",
                sanskritName = "Jeevan Rekha",
                isVisible = true,
                visibilityConfidence = 0.94f,
                points = listOf(
                    NormalizedPoint(0.28f, 0.52f),
                    NormalizedPoint(0.36f, 0.59f),
                    NormalizedPoint(0.42f, 0.68f),
                    NormalizedPoint(0.44f, 0.77f),
                    NormalizedPoint(0.43f, 0.85f)
                ),
                observed = "Clear, smoothly sweeping arc curving gracefully around the Mount of Venus without heavy breaks.",
                traditionalMeaning = "In Hasta Samudrika Shastra, a wide, uninterrupted Jeevan Rekha reflects grounded vitality, emotional warmth, and steady resilience through life transitions."
            ),
            PalmLineReading(
                lineKey = "head",
                displayName = "Head Line",
                sanskritName = "Mastishk Rekha",
                isVisible = true,
                visibilityConfidence = 0.92f,
                points = listOf(
                    NormalizedPoint(0.29f, 0.51f),
                    NormalizedPoint(0.41f, 0.55f),
                    NormalizedPoint(0.54f, 0.61f),
                    NormalizedPoint(0.66f, 0.67f),
                    NormalizedPoint(0.73f, 0.71f)
                ),
                observed = "Begins closely aligned with the Life Line and slopes gently toward the upper Mount of Moon.",
                traditionalMeaning = "A gently sloping Mastishk Rekha suggests a harmonious blend of practical reasoning and creative intuition, favoring thoughtful planning and diplomacy."
            ),
            PalmLineReading(
                lineKey = "heart",
                displayName = "Heart Line",
                sanskritName = "Hridaya Rekha",
                isVisible = true,
                visibilityConfidence = 0.95f,
                points = listOf(
                    NormalizedPoint(0.75f, 0.54f),
                    NormalizedPoint(0.64f, 0.53f),
                    NormalizedPoint(0.52f, 0.51f),
                    NormalizedPoint(0.41f, 0.48f),
                    NormalizedPoint(0.34f, 0.45f)
                ),
                observed = "Deep, steady curve rising smoothly from below the little finger toward the space between the index and middle fingers.",
                traditionalMeaning = "Traditionally linked with loyal affection, sincerity in close bonds, and an ability to balance heartfelt devotion with realistic expectations."
            ),
            PalmLineReading(
                lineKey = "fate",
                displayName = "Fate Line",
                sanskritName = "Bhagya Rekha",
                isVisible = true,
                visibilityConfidence = 0.78f,
                points = listOf(
                    NormalizedPoint(0.49f, 0.83f),
                    NormalizedPoint(0.49f, 0.72f),
                    NormalizedPoint(0.50f, 0.61f),
                    NormalizedPoint(0.51f, 0.51f),
                    NormalizedPoint(0.52f, 0.44f)
                ),
                observed = "Moderately defined vertical crease ascending from the lower palm center toward the Mount of Saturn.",
                traditionalMeaning = "Indicates self-directed growth where consistent effort, discipline, and evolving responsibilities shape meaningful long-term progress."
            ),
            PalmLineReading(
                lineKey = "sun",
                displayName = "Sun Line",
                sanskritName = "Surya Rekha",
                isVisible = true,
                visibilityConfidence = 0.72f,
                points = listOf(
                    NormalizedPoint(0.61f, 0.62f),
                    NormalizedPoint(0.62f, 0.55f),
                    NormalizedPoint(0.63f, 0.48f),
                    NormalizedPoint(0.63f, 0.43f)
                ),
                observed = "Fine, delicate vertical line visible beneath the ring finger (Mount of Surya).",
                traditionalMeaning = "Associated in Vedic palmistry with creative expression, quiet recognition for craftsmanship, and personal satisfaction in one's chosen path."
            ),
            PalmLineReading(
                lineKey = "marriage",
                displayName = "Marriage Line",
                sanskritName = "Vivah Rekha",
                isVisible = true,
                visibilityConfidence = 0.68f,
                points = listOf(
                    NormalizedPoint(0.76f, 0.49f),
                    NormalizedPoint(0.72f, 0.49f),
                    NormalizedPoint(0.68f, 0.50f)
                ),
                observed = "Single neat horizontal marking on the percussion edge below the little finger.",
                traditionalMeaning = "Symbolizes a steady, companionable approach to committed partnership built on mutual respect and shared daily harmony."
            )
        )

        val leftLines = rightLines.map { line ->
            line.copy(
                points = line.points.map { pt -> NormalizedPoint(1f - pt.x, pt.y) },
                observed = when (line.lineKey) {
                    "fate" -> "Slightly softer vertical trajectory than the right hand, showing innate adaptability."
                    "sun" -> "Faint impression below the ring finger reflecting latent artistic appreciation."
                    else -> line.observed
                }
            )
        }

        val sampleMounts = listOf(
            PalmMountReading(
                name = "Guru Parvat (Mount of Jupiter)",
                prominence = "Balanced",
                observed = "Gently raised beneath the index finger with clean skin texture.",
                meaning = "Reflects quiet confidence, ethical curiosity, and natural mentorship."
            ),
            PalmMountReading(
                name = "Shani Parvat (Mount of Saturn)",
                prominence = "Balanced",
                observed = "Evenly contoured beneath the middle finger.",
                meaning = "Suggests patience, steady responsibility, and reflective temperament."
            ),
            PalmMountReading(
                name = "Surya Parvat (Mount of Sun)",
                prominence = "Prominent",
                observed = "Warm, well-formed cushion under the ring finger crossed by a fine Surya Rekha.",
                meaning = "Points toward aesthetic sensitivity, warmth, and appreciation for harmony."
            ),
            PalmMountReading(
                name = "Budha Parvat (Mount of Mercury)",
                prominence = "Balanced",
                observed = "Clear contours beneath the little finger.",
                meaning = "Supports articulate communication, tact, and practical resourcefulness."
            ),
            PalmMountReading(
                name = "Shukra Parvat (Mount of Venus)",
                prominence = "Prominent",
                observed = "Full, well-rounded cushion framed by the Jeevan Rekha.",
                meaning = "Symbolizes hospitality, affection for family, and appreciation of comfort and beauty."
            ),
            PalmMountReading(
                name = "Chandra Parvat (Mount of Moon)",
                prominence = "Balanced",
                observed = "Smooth, gentle fullness along the outer lower palm.",
                meaning = "Encourages vivid imagination, empathy, and love for travel or quiet reflection."
            )
        )

        return PalmReadingReport(
            id = "sample-demo-aarav",
            createdAtMillis = System.currentTimeMillis(),
            isSample = true,
            profile = UserProfile(
                name = "Aarav Sharma (Sample)",
                gender = Gender.MALE,
                dominantHand = DominantHand.RIGHT,
                dateOfBirth = "14 Aug 1995",
                timeOfBirth = "07:30 AM",
                placeOfBirth = "Jaipur, India"
            ),
            primaryHand = PalmSide.RIGHT,
            leftHandPhotoPath = ImageUtils.SAMPLE_LEFT_PATH,
            rightHandPhotoPath = ImageUtils.SAMPLE_RIGHT_PATH,
            leftHand = HandAnalysisDetail(
                handShape = "Vayu-Prithvi Blend (Balanced rectangular palm with proportionate fingers)",
                fingerFeatures = "Well-spaced, straight fingers with a supple thumb indicating thoughtful independence and steady follow-through.",
                lines = leftLines,
                mounts = sampleMounts
            ),
            rightHand = HandAnalysisDetail(
                handShape = "Vayu-Prithvi Blend (Balanced rectangular palm with proportionate fingers)",
                fingerFeatures = "Slightly stronger Saturn and Sun finger alignment on the active hand, showing disciplined initiative.",
                lines = rightLines,
                mounts = sampleMounts
            ),
            sections = ReadingSections(
                traditionConventionNote = "Following traditional Hasta Samudrika Shastra for men, the Right palm is read as primary (present choices and unfolding direction) while the Left palm reflects inherited tendencies. Note that palmistry traditions vary across Indian and global schools.",
                personality = "Your palm reflects a grounded yet imaginative nature. The balanced Mastishk Rekha paired with a warm Shukra Parvat shows someone who thinks carefully before acting, values harmony in daily spaces, and treats friends and family with genuine loyalty.",
                career = "A steady Bhagya Rekha complemented by a fine Surya Rekha suggests career satisfaction grows strongest when practical organization meets creative expression—such as design, teaching, advisory work, technology, or independent leadership.",
                money = "Rather than sudden windfalls, the markings highlight gradual stability earned through consistency, measured decisions, and thoughtful long-term stewardship of resources.",
                marriageAndRelationships = "A clear, gently ascending Hridaya Rekha together with a neat Vivah Rekha suggests sincerity, patience, and mutual understanding in relationships. Open communication strengthens bonds further.",
                generalVitality = "The broad, clear curve of the Jeevan Rekha and balanced Mount of Venus reflect steady everyday energy and resilience when supported by regular rest and mindful routines.",
                strengths = "Calm problem-solving under pressure, diplomatic communication, dependability, and an eye for balance and craftsmanship.",
                cautions = "A tendency to over-analyze subtle details or carry others' responsibilities quietly; remember to set gentle boundaries and make time for restorative leisure.",
                leftVsRightComparison = "Comparing your Left (innate) and Right (active) palms shows that while your natural curiosity was present early on, your active hand displays a clearer Bhagya and Surya Rekha—suggesting that deliberate habits and lived experience have sharpened your focus over time."
            ),
            hindiSections = HindiReadingSections(
                overview = "नमस्ते आरव। हस्त सामुद्रिक शास्त्र के अनुसार आपका दाहिना हाथ आपके वर्तमान कर्म और दिशा को दर्शाता है, जबकि बायाँ हाथ आपके जन्मजात स्वभाव को दिखाता है।",
                personality = "व्यक्तित्व: आपकी मस्तिष्क रेखा और शुक्र पर्वत का संतुलन दिखाता है कि आप शांत, विचारशील और रचनात्मक स्वभाव के हैं। आप रिश्तों में ईमानदारी और संतुलन को महत्व देते हैं।",
                career = "करियर: आपकी भाग्य रेखा और सूर्य रेखा संकेत देती हैं कि निरंतर मेहनत और रचनात्मक सोच से आप अपने कार्यक्षेत्र में सम्मान और स्थिर प्रगति प्राप्त कर सकते हैं।",
                money = "धन और समृद्धि: आपकी रेखाएँ धीरे-धीरे और सुविचारित निर्णयों से आने वाली आर्थिक स्थिरता की ओर संकेत करती हैं।",
                marriageAndRelationships = "विवाह और संबंध: आपकी हृदय रेखा और विवाह रेखा आपसी सम्मान, धैर्य और गहरे भावनात्मक जुड़ाव को दर्शाती हैं।",
                generalVitality = "ऊर्जा और जीवनशैली: आपकी जीवन रेखा स्पष्ट और संतुलित है, जो नियमित दिनचर्या और विश्राम के साथ अच्छी दैनिक ऊर्जा का संकेत देती है।",
                strengths = "प्रमुख शक्तियाँ: शांत निर्णय क्षमता, मधुर संवाद, विश्वसनीयता और संतुलित दृष्टिकोण।",
                cautions = "सजगता के बिंदु: कभी-कभी अधिक सोचने या दूसरों की जिम्मेदारियाँ स्वयं उठाने की प्रवृत्ति हो सकती है; अपने लिए भी समय निकालें।",
                leftVsRightComparison = "बाएँ और दाएँ हाथ की तुलना: दाएँ हाथ में भाग्य और सूर्य रेखाएँ अधिक स्पष्ट हैं, जो दर्शाता है कि समय और अनुभव के साथ आपने अपने लक्ष्य और आत्मविश्वास को और मजबूत किया है।"
            )
        )
    }
}
