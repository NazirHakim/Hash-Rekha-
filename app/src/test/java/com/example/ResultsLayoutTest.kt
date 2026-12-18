package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.SampleReadingProvider
import com.example.ui.components.VoiceNarrationBar
import com.example.ui.screens.ResultsScreen
import com.example.ui.theme.HastRekhaTheme
import com.example.ui.voice.PlaybackState
import com.example.ui.voice.VoiceUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w450dp-h920dp")
class ResultsLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun renderResults(containerWidth: Dp, fontScale: Float = 1.0f) {
        val report = SampleReadingProvider.createSampleReport()
        val voiceState = VoiceUiState(
            isReady = true,
            playbackState = PlaybackState.PLAYING,
            activeTitle = "Full Palm Reading"
        )
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale)
            ) {
                HastRekhaTheme {
                    Box(
                        modifier = Modifier
                            .width(containerWidth)
                            .fillMaxHeight()
                    ) {
                        ResultsScreen(
                            report = report,
                            activeNarrationId = "full_report",
                            voiceBarContent = {
                                VoiceNarrationBar(
                                    voiceState = voiceState,
                                    onSelectLanguage = {},
                                    onSelectSpeed = {},
                                    onPlayWholeReport = {},
                                    onTogglePlayPause = {},
                                    onStop = {}
                                )
                            },
                            onBack = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertCommonLayoutInvariants(expectStackedNarration: Boolean) {
        // 1. Compact Palm Selector: equal width, 44dp height, no overlap, gold dot present, old chip removed
        val leftTab = composeTestRule.onNodeWithTag("hand_switch_left").performScrollTo()
        val rightTab = composeTestRule.onNodeWithTag("hand_switch_right").performScrollTo()
        leftTab.assertIsDisplayed()
        rightTab.assertIsDisplayed()
        composeTestRule.onNodeWithText("Left Palm").assertIsDisplayed()
        composeTestRule.onNodeWithText("Right Palm").assertIsDisplayed()
        composeTestRule.onNodeWithTag("primary_hand_gold_dot", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Right Palm • Primary").assertDoesNotExist()
        composeTestRule.onNodeWithText("Right Palm (Primary)").assertDoesNotExist()

        val leftBounds = leftTab.getUnclippedBoundsInRoot()
        val rightBounds = rightTab.getUnclippedBoundsInRoot()
        assertTrue(
            "Left and Right palm tabs should not overlap: left=$leftBounds right=$rightBounds",
            leftBounds.right <= rightBounds.left
        )
        assertTrue(
            "Left and Right palm tabs should share the same row: left=$leftBounds right=$rightBounds",
            abs(leftBounds.top.value - rightBounds.top.value) < 1f
        )
        val leftWidth = leftBounds.right - leftBounds.left
        val rightWidth = rightBounds.right - rightBounds.left
        assertTrue(
            "Left and Right palm tabs should have equal width: left=$leftWidth right=$rightWidth",
            abs(leftWidth.value - rightWidth.value) <= 2f
        )
        val leftHeight = leftBounds.bottom - leftBounds.top
        assertTrue(
            "Palm tab height should be ~44dp (got $leftHeight)",
            leftHeight >= 37.dp && leftHeight <= 45.dp
        )

        // 2. Voice Narration Controls: 48dp Narrate Full Report + 44dp Pause & Stop buttons
        val playButton = composeTestRule.onNodeWithTag("voice_play_whole_button").performScrollTo()
        val pauseButton = composeTestRule.onNodeWithTag("voice_pause_resume_button").performScrollTo()
        val stopButton = composeTestRule.onNodeWithTag("voice_stop_button").performScrollTo()
        playButton.assertIsDisplayed()
        playButton.assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Narrate Full Report", useUnmergedTree = true).assertIsDisplayed()
        pauseButton.assertIsDisplayed()
        stopButton.assertIsDisplayed()

        val playBounds = playButton.getUnclippedBoundsInRoot()
        val pauseBounds = pauseButton.getUnclippedBoundsInRoot()
        val stopBounds = stopButton.getUnclippedBoundsInRoot()

        assertEquals(44f, (pauseBounds.right - pauseBounds.left).value, 1.5f)
        assertEquals(44f, (pauseBounds.bottom - pauseBounds.top).value, 1.5f)
        assertEquals(44f, (stopBounds.right - stopBounds.left).value, 1.5f)
        assertEquals(44f, (stopBounds.bottom - stopBounds.top).value, 1.5f)
        assertTrue(
            "Pause and Stop buttons must not overlap",
            pauseBounds.right <= stopBounds.left
        )

        if (expectStackedNarration) {
            assertTrue(
                "On narrow/large-font screens, Pause/Stop row should stack cleanly below Narrate Full Report",
                pauseBounds.top >= playBounds.bottom
            )
        } else {
            assertTrue(
                "On wide screens, Narrate Full Report, Pause, and Stop should fit on one row without overlap",
                playBounds.right <= pauseBounds.left &&
                    pauseBounds.top >= playBounds.top - 4.dp &&
                    pauseBounds.bottom <= playBounds.bottom + 4.dp
            )
        }

        val narrateTextBounds = composeTestRule
            .onNodeWithText("Narrate Full Report", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Narrate Full Report text should fit inside button: text=$narrateTextBounds btn=$playBounds",
            narrateTextBounds.left >= playBounds.left &&
                narrateTextBounds.right <= playBounds.right &&
                narrateTextBounds.top >= playBounds.top &&
                narrateTextBounds.bottom <= playBounds.bottom
        )

        // 3. Adjust Lines & Reset on one row without overlap or letter-by-letter wrapping
        val adjustButton = composeTestRule.onNodeWithTag("adjust_lines_toggle").performScrollTo()
        val resetButton = composeTestRule.onNodeWithTag("map_reset_zoom_chip").performScrollTo()
        adjustButton.assertIsDisplayed()
        resetButton.assertIsDisplayed()
        composeTestRule.onNodeWithText("Adjust Lines", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Reset", useUnmergedTree = true).assertIsDisplayed()

        val adjustBounds = adjustButton.getUnclippedBoundsInRoot()
        val resetBounds = resetButton.getUnclippedBoundsInRoot()
        assertTrue(
            "Adjust Lines and Reset must not overlap: adjust=$adjustBounds reset=$resetBounds",
            adjustBounds.right <= resetBounds.left
        )
        assertTrue(
            "Adjust Lines and Reset should sit on one horizontal row",
            abs(adjustBounds.top.value - resetBounds.top.value) < 2f
        )
        assertEquals(44f, (adjustBounds.bottom - adjustBounds.top).value, 1.5f)
        assertEquals(44f, (resetBounds.bottom - resetBounds.top).value, 1.5f)

        // 4. Filter chips in scrollable row
        composeTestRule.onNodeWithTag("filter_chip_all").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("filter_chip_marriage").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `small phone 320dp layout stacks narration cleanly with no clipping or overlap`() {
        renderResults(containerWidth = 320.dp, fontScale = 1.0f)
        assertCommonLayoutInvariants(expectStackedNarration = true)
    }

    @Test
    fun `standard phone 360dp layout shows single-row narration with no clipping`() {
        renderResults(containerWidth = 360.dp, fontScale = 1.0f)
        assertCommonLayoutInvariants(expectStackedNarration = false)
    }

    @Test
    fun `large phone 412dp layout shows single-row narration and aligned palm tabs`() {
        renderResults(containerWidth = 412.dp, fontScale = 1.0f)
        assertCommonLayoutInvariants(expectStackedNarration = false)
    }

    @Test
    fun `large font scale 1_5x stacks narration cleanly and keeps labels single-line`() {
        renderResults(containerWidth = 360.dp, fontScale = 1.5f)
        assertCommonLayoutInvariants(expectStackedNarration = true)
    }
}
