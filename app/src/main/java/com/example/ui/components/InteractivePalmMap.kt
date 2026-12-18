package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NormalizedPoint
import com.example.data.model.PalmLineReading
import com.example.data.model.PalmLineType
import com.example.data.model.PalmSide
import com.example.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot

@Composable
fun InteractivePalmMap(
    photoPath: String,
    palmSide: PalmSide,
    lines: List<PalmLineReading>,
    selectedLineKey: String?,
    activeNarrationId: String?,
    onSelectLine: (PalmLineReading?) -> Unit,
    onPlayLineNarration: (PalmLineReading) -> Unit,
    onStopNarration: () -> Unit,
    onUpdateLinePoints: (lineKey: String, newPoints: List<NormalizedPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val bitmap by produceState<Bitmap?>(initialValue = null, photoPath) {
        value = withContext(Dispatchers.IO) {
            ImageUtils.loadBitmapForDisplay(context, photoPath, maxDim = 1600)
        }
    }

    var activeFilters by remember { mutableStateOf(setOf<String>()) } // empty = All
    var isAdjustMode by remember(palmSide) { mutableStateOf(false) }

    // Draft editable points while dragging in Adjust Mode
    var workingLines by remember(lines, palmSide) { mutableStateOf(lines) }
    LaunchedEffect(lines) {
        workingLines = lines
    }

    var scale by remember(palmSide) { mutableFloatStateOf(1f) }
    var panOffset by remember(palmSide) { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val visibleLines = remember(workingLines, activeFilters) {
        if (activeFilters.isEmpty()) workingLines
        else workingLines.filter { it.lineKey in activeFilters }
    }

    val selectedLine = remember(workingLines, selectedLineKey) {
        workingLines.firstOrNull { it.lineKey == selectedLineKey }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact single-line action row: Adjust Lines & Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { isAdjustMode = !isAdjustMode },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                colors = if (isAdjustMode) {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                },
                modifier = Modifier
                    .height(44.dp)
                    .testTag("adjust_lines_toggle")
            ) {
                Icon(
                    imageVector = if (isAdjustMode) Icons.Outlined.Tune else Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Adjust Lines",
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = {
                    scale = 1f
                    panOffset = Offset.Zero
                },
                enabled = scale > 1.02f || panOffset != Offset.Zero,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("map_reset_zoom_chip")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CenterFocusStrong,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset",
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Scrollable Row for Filter Chips: All, Marriage, Money, Career, Life, Head, Heart
        val filterOrder = listOf(
            PalmLineType.MARRIAGE,
            PalmLineType.SUN,
            PalmLineType.FATE,
            PalmLineType.LIFE,
            PalmLineType.HEAD,
            PalmLineType.HEART
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeFilters.isEmpty(),
                onClick = { activeFilters = emptySet() },
                label = {
                    Text(
                        text = "All Lines",
                        maxLines = 1,
                        softWrap = false
                    )
                },
                modifier = Modifier.testTag("filter_chip_all")
            )
            filterOrder.forEach { type ->
                val isSelected = type.key in activeFilters
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        activeFilters = if (isSelected) {
                            activeFilters - type.key
                        } else {
                            activeFilters + type.key
                        }
                        workingLines.firstOrNull { it.lineKey == type.key }?.let { onSelectLine(it) }
                    },
                    label = {
                        Text(
                            text = type.filterCategory,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(type.color)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = type.color.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.testTag("filter_chip_${type.filterCategory.lowercase()}")
                )
            }
        }

        if (isAdjustMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Adjust Lines Mode: Drag any circular point handle on the photo to align the line with your palm crease. Filter chips narrow down handles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Zoomable, Pannable Palm Canvas
        val loadedBitmap = bitmap
        val imgAspect = remember(loadedBitmap) {
            if (loadedBitmap != null && loadedBitmap.height > 0) {
                loadedBitmap.width.toFloat() / loadedBitmap.height.toFloat()
            } else {
                3f / 4f
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(imgAspect.coerceIn(0.55f, 1.35f))
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF0E122B))
                .onSizeChanged { viewportSize = it }
        ) {
            val boxW = viewportSize.width.toFloat().coerceAtLeast(1f)
            val boxH = viewportSize.height.toFloat().coerceAtLeast(1f)
            val hitThresholdPx = with(density) { 26.dp.toPx() }
            val handleGrabPx = with(density) { 28.dp.toPx() }

            // Unified zoom/pan + tap + adjust gesture layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(visibleLines, isAdjustMode, boxW, boxH) {
                        if (isAdjustMode) {
                            // Drag handle points in Adjust mode, or pinch/pan if not touching a handle
                            awaitPointerEventScope {
                                while (true) {
                                    val downEvent = awaitPointerEvent()
                                    val downChange = downEvent.changes.firstOrNull { it.pressed } ?: continue
                                    val pointerPos = downChange.position
                                    val localPos = screenToLocal(pointerPos, boxW, boxH, scale, panOffset)

                                    // Find nearest point handle among visible lines
                                    var targetLineKey: String? = null
                                    var targetPointIdx = -1
                                    var bestDist = handleGrabPx / scale

                                    for (line in visibleLines) {
                                        if (!line.isVisible) continue
                                        line.points.forEachIndexed { idx, pt ->
                                            val px = pt.x * boxW
                                            val py = pt.y * boxH
                                            val dist = hypot(localPos.x - px, localPos.y - py)
                                            if (dist < bestDist) {
                                                bestDist = dist
                                                targetLineKey = line.lineKey
                                                targetPointIdx = idx
                                            }
                                        }
                                    }

                                    if (targetLineKey != null && targetPointIdx >= 0) {
                                        downChange.consume()
                                        var dragging = true
                                        while (dragging) {
                                            val moveEvent = awaitPointerEvent()
                                            val moveChange = moveEvent.changes.firstOrNull { it.id == downChange.id }
                                            if (moveChange == null || !moveChange.pressed) {
                                                dragging = false
                                                val committed = workingLines.firstOrNull { it.lineKey == targetLineKey }
                                                if (committed != null) {
                                                    onUpdateLinePoints(committed.lineKey, committed.points)
                                                }
                                            } else {
                                                moveChange.consume()
                                                val movedLocal = screenToLocal(moveChange.position, boxW, boxH, scale, panOffset)
                                                val newNormX = (movedLocal.x / boxW).coerceIn(0.02f, 0.98f)
                                                val newNormY = (movedLocal.y / boxH).coerceIn(0.02f, 0.98f)
                                                workingLines = workingLines.map { line ->
                                                    if (line.lineKey == targetLineKey) {
                                                        val updatedPts = line.points.toMutableList()
                                                        updatedPts[targetPointIdx] = NormalizedPoint(newNormX, newNormY)
                                                        line.copy(points = updatedPts)
                                                    } else line
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(visibleLines, isAdjustMode, boxW, boxH) {
                        if (!isAdjustMode) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                                val maxOffsetX = (boxW * (newScale - 1f)) / 2f
                                val maxOffsetY = (boxH * (newScale - 1f)) / 2f
                                val candidateOffset = panOffset + pan
                                scale = newScale
                                panOffset = Offset(
                                    x = candidateOffset.x.coerceIn(-maxOffsetX, maxOffsetX),
                                    y = candidateOffset.y.coerceIn(-maxOffsetY, maxOffsetY)
                                )
                            }
                        }
                    }
                    .pointerInput(visibleLines, isAdjustMode, boxW, boxH) {
                        if (!isAdjustMode) {
                            detectTapGestures(
                                onDoubleTap = {
                                    scale = 1f
                                    panOffset = Offset.Zero
                                },
                                onTap = { tapScreen ->
                                    val local = screenToLocal(tapScreen, boxW, boxH, scale, panOffset)
                                    val tapped = findNearestLine(
                                        localPoint = local,
                                        lines = visibleLines,
                                        boxW = boxW,
                                        boxH = boxH,
                                        maxDistPx = hitThresholdPx / scale
                                    )
                                    onSelectLine(tapped)
                                }
                            )
                        }
                    }
            ) {
                // Single unified transformed layer holding BOTH photo and vector lines
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = panOffset.x,
                            translationY = panOffset.y
                        )
                ) {
                    if (loadedBitmap != null) {
                        Image(
                            bitmap = loadedBitmap.asImageBitmap(),
                            contentDescription = "${palmSide.label} interactive palmistry map",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        visibleLines.forEach { line ->
                            if (!line.isVisible || line.points.size < 2) return@forEach
                            val type = PalmLineType.fromKey(line.lineKey)
                            val lineColor = type?.color ?: Color(0xFFE8C252)
                            val isLineSelected = line.lineKey == selectedLineKey

                            val path = buildSmoothPath(line.points, w, h)

                            // Contrast shadow stroke so line is readable over any skin tone
                            drawPath(
                                path = path,
                                color = Color.Black.copy(alpha = if (isLineSelected) 0.72f else 0.48f),
                                style = Stroke(
                                    width = ((if (isLineSelected) 7.5f else 5.5f).dp.toPx()) / scale,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Primary colored line stroke
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(
                                    width = ((if (isLineSelected) 4.4f else 2.8f).dp.toPx()) / scale,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )

                            // Draw draggable handles in Adjust Mode
                            if (isAdjustMode) {
                                line.points.forEach { pt ->
                                    val center = Offset(pt.x * w, pt.y * h)
                                    drawCircle(
                                        color = Color.White,
                                        radius = 8.dp.toPx() / scale,
                                        center = center
                                    )
                                    drawCircle(
                                        color = lineColor,
                                        radius = 5.5.dp.toPx() / scale,
                                        center = center
                                    )
                                }
                            }
                        }
                    }
                }

                // Helper hint pill at bottom of map
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = if (isAdjustMode) {
                            "Drag dots to adjust • Tap Done Adjusting when ready"
                        } else {
                            "Pinch to zoom • Drag to pan • Double-tap reset • Tap a line"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF7F2E8),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Selected Line Meaning Card + Play Button
        AnimatedVisibility(visible = selectedLine != null) {
            selectedLine?.let { line ->
                val type = PalmLineType.fromKey(line.lineKey)
                val accent = type?.color ?: MaterialTheme.colorScheme.secondary
                val narrationId = "line_${palmSide.name}_${line.lineKey}"
                val isPlaying = activeNarrationId == narrationId

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("selected_line_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${line.displayName}${if (line.sanskritName.isNotBlank()) " • ${line.sanskritName}" else ""}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (line.isVisible) {
                                        "Visibility confidence: ${(line.visibilityConfidence * 100).toInt()}%"
                                    } else {
                                        "Not clearly visible in this photo"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    if (isPlaying) onStopNarration() else onPlayLineNarration(line)
                                },
                                modifier = Modifier.testTag("selected_line_play_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop narration" else "Play line reading"
                                )
                            }

                            IconButton(
                                onClick = { onSelectLine(null) },
                                modifier = Modifier.testTag("selected_line_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close line card"
                                )
                            }
                        }

                        if (!line.isVisible) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.VisibilityOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = line.observed.ifBlank { "This line was too faint to trace reliably." },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else {
                            Text(
                                text = "Observed: ${line.observed}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = line.traditionalMeaning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun screenToLocal(
    screenPos: Offset,
    boxW: Float,
    boxH: Float,
    scale: Float,
    panOffset: Offset
): Offset {
    val cx = boxW / 2f
    val cy = boxH / 2f
    val localX = (screenPos.x - panOffset.x - cx) / scale + cx
    val localY = (screenPos.y - panOffset.y - cy) / scale + cy
    return Offset(localX, localY)
}

private fun buildSmoothPath(points: List<NormalizedPoint>, w: Float, h: Float): Path {
    val path = Path()
    val first = points.first()
    path.moveTo(first.x * w, first.y * h)
    if (points.size == 2) {
        path.lineTo(points[1].x * w, points[1].y * h)
        return path
    }
    for (i in 0 until points.size - 1) {
        val p0 = Offset(points[i].x * w, points[i].y * h)
        val p1 = Offset(points[i + 1].x * w, points[i + 1].y * h)
        val mid = Offset((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
        if (i == 0) {
            path.lineTo(mid.x, mid.y)
        } else {
            path.quadraticTo(p0.x, p0.y, mid.x, mid.y)
        }
    }
    val last = points.last()
    path.lineTo(last.x * w, last.y * h)
    return path
}

private fun findNearestLine(
    localPoint: Offset,
    lines: List<PalmLineReading>,
    boxW: Float,
    boxH: Float,
    maxDistPx: Float
): PalmLineReading? {
    var bestLine: PalmLineReading? = null
    var bestDist = maxDistPx

    for (line in lines) {
        if (!line.isVisible || line.points.size < 2) continue
        for (i in 0 until line.points.size - 1) {
            val a = Offset(line.points[i].x * boxW, line.points[i].y * boxH)
            val b = Offset(line.points[i + 1].x * boxW, line.points[i + 1].y * boxH)
            val d = distancePointToSegment(localPoint, a, b)
            if (d < bestDist) {
                bestDist = d
                bestLine = line
            }
        }
    }
    return bestLine
}

private fun distancePointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val abX = b.x - a.x
    val abY = b.y - a.y
    val lenSq = abX * abX + abY * abY
    if (lenSq == 0f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abX + (p.y - a.y) * abY) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * abX
    val projY = a.y + t * abY
    return hypot(p.x - projX, p.y - projY)
}
