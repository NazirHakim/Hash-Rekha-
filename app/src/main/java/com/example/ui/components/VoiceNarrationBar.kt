package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.voice.NarrationLanguage
import com.example.ui.voice.PlaybackState
import com.example.ui.voice.VoiceUiState
import kotlin.math.abs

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
    val fontScale = LocalDensity.current.fontScale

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

            // Scrollable row for Language & Speed Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NarrationLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = voiceState.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = lang.label,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("voice_lang_${lang.name.lowercase()}")
                    )
                }

                speedOptions.forEach { spd ->
                    val label = if (spd == 1.0f) "1x" else "${spd}x"
                    FilterChip(
                        selected = abs(voiceState.speed - spd) < 0.05f,
                        onClick = { onSelectSpeed(spd) },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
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

            // Responsive Narration Controls: one row when wide enough, stacked in two rows when narrow or large font
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val minNarrateWidth = (180f * fontScale.coerceAtLeast(1f)).dp
                val iconControlsWidth = 44.dp + 44.dp + 16.dp
                val fitsSingleRow = maxWidth >= (minNarrateWidth + iconControlsWidth)

                if (fitsSingleRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NarrateFullReportButton(
                            onClick = onPlayWholeReport,
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = minNarrateWidth)
                        )
                        PauseIconButton(
                            isPlaying = voiceState.playbackState == PlaybackState.PLAYING,
                            enabled = isActive,
                            onClick = onTogglePlayPause
                        )
                        StopIconButton(
                            enabled = isActive,
                            onClick = onStop
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NarrateFullReportButton(
                            onClick = onPlayWholeReport,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PauseIconButton(
                                isPlaying = voiceState.playbackState == PlaybackState.PLAYING,
                                enabled = isActive,
                                onClick = onTogglePlayPause
                            )
                            StopIconButton(
                                enabled = isActive,
                                onClick = onStop
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NarrateFullReportButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = modifier
            .height(48.dp)
            .testTag("voice_play_whole_button")
    ) {
        Icon(
            imageVector = Icons.Outlined.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Narrate Full Report",
            fontSize = 14.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PauseIconButton(
    isPlaying: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .testTag("voice_pause_resume_button")
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
            contentDescription = if (isPlaying) "Pause narration" else "Resume narration",
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StopIconButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .testTag("voice_stop_button")
    ) {
        Icon(
            imageVector = Icons.Outlined.Stop,
            contentDescription = "Stop narration",
            modifier = Modifier.size(20.dp)
        )
    }
}
