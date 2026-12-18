package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NormalizedPoint
import com.example.data.model.PalmLineReading
import com.example.data.model.PalmMountReading
import com.example.data.model.PalmReadingReport
import com.example.data.model.PalmSide
import com.example.ui.components.InteractivePalmMap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    report: PalmReadingReport?,
    activeNarrationId: String? = null,
    onPlaySectionNarration: (sectionId: String, englishText: String, hindiText: String) -> Unit = { _, _, _ -> },
    onStopNarration: () -> Unit = {},
    onUpdateLinePoints: (side: PalmSide, lineKey: String, newPoints: List<NormalizedPoint>) -> Unit = { _, _, _ -> },
    onShareClick: (() -> Unit)? = null,
    voiceBarContent: (@Composable () -> Unit)? = null,
    onBack: () -> Unit
) {
    if (report == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            topBar = {
                TopAppBar(
                    title = { Text("Palm Reading") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No reading selected.", style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    var activeSide by remember(report.id) { mutableStateOf(report.primaryHand) }
    var selectedLineKey by remember(report.id, activeSide) { mutableStateOf<String?>(null) }

    val handDetail = if (activeSide == PalmSide.LEFT) report.leftHand else report.rightHand
    val photoPath = if (activeSide == PalmSide.LEFT) report.leftHandPhotoPath else report.rightHandPhotoPath

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = report.profile.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (report.isSample) "Sample Hasta Samudrika Reading" else "Hasta Samudrika Reading",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("results_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onShareClick != null) {
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("results_share_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share reading")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Entertainment disclaimer pill
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Traditional palmistry insights for self-reflection & entertainment only—not medical, financial, or legal advice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Voice narration bar slot (populated in Stage 4)
                voiceBarContent?.invoke()

                // Compact equal-width segmented control for Left Palm / Right Palm
                CompactPalmSegmentedControl(
                    activeSide = activeSide,
                    primarySide = report.primaryHand,
                    onSelectSide = { activeSide = it }
                )

                // Interactive Palm Map
                InteractivePalmMap(
                    photoPath = photoPath,
                    palmSide = activeSide,
                    lines = handDetail.lines,
                    selectedLineKey = selectedLineKey,
                    activeNarrationId = activeNarrationId,
                    onSelectLine = { line -> selectedLineKey = line?.lineKey },
                    onPlayLineNarration = { line ->
                        val text = "${line.displayName}. ${line.observed} ${line.traditionalMeaning}"
                        onPlaySectionNarration(
                            "line_${activeSide.name}_${line.lineKey}",
                            text,
                            text
                        )
                    },
                    onStopNarration = onStopNarration,
                    onUpdateLinePoints = { lineKey, pts ->
                        onUpdateLinePoints(activeSide, lineKey, pts)
                    }
                )

                // Hand Shape & Finger Features Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${activeSide.label} Structure",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Hand Shape: ${handDetail.handShape}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Finger Features: ${handDetail.fingerFeatures}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Tradition Convention Note
                ReadingSectionCard(
                    id = "tradition",
                    title = "Tradition & Hand Convention",
                    icon = Icons.Outlined.AutoAwesome,
                    englishBody = report.sections.traditionConventionNote,
                    hindiBody = report.hindiSections.overview.ifBlank { report.sections.traditionConventionNote },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )

                // 8 Core Reading Sections
                ReadingSectionCard(
                    id = "personality",
                    title = "Personality & Temperament",
                    icon = Icons.Outlined.PersonOutline,
                    englishBody = report.sections.personality,
                    hindiBody = report.hindiSections.personality.ifBlank { report.sections.personality },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "career",
                    title = "Career & Dharma",
                    icon = Icons.Outlined.WorkOutline,
                    englishBody = report.sections.career,
                    hindiBody = report.hindiSections.career.ifBlank { report.sections.career },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "money",
                    title = "Money & Stewardship",
                    icon = Icons.Outlined.Paid,
                    englishBody = report.sections.money,
                    hindiBody = report.hindiSections.money.ifBlank { report.sections.money },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "marriage",
                    title = "Marriage & Relationships",
                    icon = Icons.Outlined.FavoriteBorder,
                    englishBody = report.sections.marriageAndRelationships,
                    hindiBody = report.hindiSections.marriageAndRelationships.ifBlank { report.sections.marriageAndRelationships },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "vitality",
                    title = "General Vitality",
                    icon = Icons.Outlined.Spa,
                    englishBody = report.sections.generalVitality,
                    hindiBody = report.hindiSections.generalVitality.ifBlank { report.sections.generalVitality },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "strengths",
                    title = "Natural Strengths",
                    icon = Icons.Outlined.Verified,
                    englishBody = report.sections.strengths,
                    hindiBody = report.hindiSections.strengths.ifBlank { report.sections.strengths },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "cautions",
                    title = "Gentle Cautions",
                    icon = Icons.Outlined.WarningAmber,
                    englishBody = report.sections.cautions,
                    hindiBody = report.hindiSections.cautions.ifBlank { report.sections.cautions },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )
                ReadingSectionCard(
                    id = "comparison",
                    title = "Left vs Right Comparison",
                    icon = Icons.Outlined.CompareArrows,
                    englishBody = report.sections.leftVsRightComparison,
                    hindiBody = report.hindiSections.leftVsRightComparison.ifBlank { report.sections.leftVsRightComparison },
                    activeNarrationId = activeNarrationId,
                    onPlay = onPlaySectionNarration,
                    onStop = onStopNarration
                )

                // Mounts (Parvat) Section
                if (handDetail.mounts.isNotEmpty()) {
                    Text(
                        text = "${activeSide.label} Mounts (Parvat)",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    handDetail.mounts.forEach { mount ->
                        MountCard(mount)
                    }
                }

                // Line-by-line summary list
                Text(
                    text = "${activeSide.label} Lines Summary",
                    style = MaterialTheme.typography.headlineSmall
                )
                handDetail.lines.forEach { line ->
                    LineSummaryCard(
                        line = line,
                        onInspectOnMap = { selectedLineKey = line.lineKey }
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun ReadingSectionCard(
    id: String,
    title: String,
    icon: ImageVector,
    englishBody: String,
    hindiBody: String,
    activeNarrationId: String?,
    onPlay: (String, String, String) -> Unit,
    onStop: () -> Unit
) {
    val isPlaying = activeNarrationId == id
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (isPlaying) onStop() else onPlay(id, "$title. $englishBody", hindiBody)
                    },
                    modifier = Modifier.testTag("play_section_$id")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Stop reading $title" else "Listen to $title"
                    )
                }
            }
            Text(
                text = englishBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MountCard(mount: PalmMountReading) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = mount.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = mount.prominence,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (mount.observed.isNotBlank()) {
                Text(
                    text = mount.observed,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = mount.meaning,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun LineSummaryCard(
    line: PalmLineReading,
    onInspectOnMap: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${line.displayName}${if (line.sanskritName.isNotBlank()) " (${line.sanskritName})" else ""}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (line.isVisible) {
                            "Confidence: ${(line.visibilityConfidence * 100).toInt()}%"
                        } else {
                            "Not clearly visible"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (line.isVisible) {
                    FilledTonalButton(onClick = onInspectOnMap) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Locate")
                    }
                }
            }
            Text(text = line.observed, style = MaterialTheme.typography.bodyMedium)
            if (line.isVisible && line.traditionalMeaning.isNotBlank()) {
                Text(
                    text = line.traditionalMeaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactPalmSegmentedControl(
    activeSide: PalmSide,
    primarySide: PalmSide,
    onSelectSide: (PalmSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val goldDotColor = Color(0xFFE8C252)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PalmSide.entries.forEach { side ->
                val isSelected = activeSide == side
                val isPrimary = side == primarySide
                val tabBg = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                }
                val tabTextColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .background(tabBg)
                        .clickable(role = Role.Tab) { onSelectSide(side) }
                        .semantics {
                            contentDescription = if (isPrimary) {
                                "${side.label}, Primary"
                            } else {
                                side.label
                            }
                        }
                        .testTag("hand_switch_${side.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = side.label,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tabTextColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isPrimary) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(goldDotColor)
                                    .testTag("primary_hand_gold_dot")
                            )
                        }
                    }
                }
            }
        }
    }
}
