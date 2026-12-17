package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.voice.NarrationLanguage
import com.example.ui.voice.PlaybackState
import com.example.ui.voice.VoiceUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceNarrationBar(
    voiceState: VoiceUiState,
    onSelectLanguage: (NarrationLanguage) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onPlayWholeReport: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    val isActive = voiceState.playbackState != PlaybackState.STOPPED

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.RecordVoiceOver,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Narration",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (isActive && voiceState.activeTitle.isNotBlank()) {
                        Text(
                            text = "${if (voiceState.playbackState == PlaybackState.PAUSED) "Paused" else "Speaking"}: ${voiceState.activeTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Language & Speed Controls
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NarrationLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = voiceState.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.label) },
                        modifier = Modifier.testTag("voice_lang_${lang.name.lowercase()}")
                    )
                }

                speedOptions.forEach { spd ->
                    val label = if (spd == 1.0f) "1x" else "${spd}x"
                    FilterChip(
                        selected = kotlin.math.abs(voiceState.speed - spd) < 0.05f,
                        onClick = { onSelectSpeed(spd) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("voice_speed_${label.replace(".", "_")}")
                    )
                }
            }

            if (isActive && voiceState.totalChunks > 0) {
                LinearProgressIndicator(
                    progress = {
                        ((voiceState.currentChunkIndex + 1).toFloat() / voiceState.totalChunks.toFloat())
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!voiceState.noticeMessage.isNullOrBlank()) {
                Text(
                    text = voiceState.noticeMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayWholeReport,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_play_whole_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Narrate Full Report")
                }

                if (isActive) {
                    FilledTonalIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("voice_pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (voiceState.playbackState == PlaybackState.PLAYING) {
                                Icons.Outlined.Pause
                            } else {
                                Icons.Outlined.PlayArrow
                            },
                            contentDescription = if (voiceState.playbackState == PlaybackState.PLAYING) {
                                "Pause narration"
                            } else {
                                "Resume narration"
                            }
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onStop,
                        modifier = Modifier.testTag("voice_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Stop,
                            contentDescription = "Stop narration"
                        )
                    }
                }
            }
        }
    }
}
