package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.AnalysisUiState

@Composable
fun AnalysisScreen(
    analysisState: AnalysisUiState,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onBackToCapture: () -> Unit,
    onAnalysisComplete: () -> Unit
) {
    LaunchedEffect(analysisState) {
        if (analysisState is AnalysisUiState.Success) {
            onAnalysisComplete()
        }
    }

    Scaffold(contentWindowInsets = WindowInsets(0)) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                when (analysisState) {
                    is AnalysisUiState.Analyzing, AnalysisUiState.Idle -> {
                        SacredMandalaLoader()
                        Text(
                            text = "Reading Your Palms",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tracing Life, Head, Heart, Fate, Sun & Marriage lines, evaluating mounts, and comparing Left vs Right palms...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AnalysisUiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = analysisState.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = analysisState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (analysisState.isMissingKey || analysisState.isInvalidKey) {
                            Button(
                                onClick = onOpenSettings,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("analysis_settings_button")
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Update Gemini API Key")
                            }
                        } else {
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("analysis_retry_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Try Again")
                            }
                        }

                        OutlinedButton(
                            onClick = onBackToCapture,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("analysis_back_button")
                        ) {
                            Text("Back to Palm Photos")
                        }
                    }

                    is AnalysisUiState.Success -> {
                        Text("Reading ready!", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SacredMandalaLoader() {
    val transition = rememberInfiniteTransition(label = "mandala_spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    val gold = MaterialTheme.colorScheme.secondary
    val indigo = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.size(150.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2.2f

        drawCircle(
            color = indigo.copy(alpha = 0.25f),
            radius = radius,
            style = Stroke(width = 3.dp.toPx())
        )
        rotate(angle, pivot = center) {
            for (i in 0 until 8) {
                rotate(i * 45f, pivot = center) {
                    drawRect(
                        color = gold.copy(alpha = 0.7f),
                        topLeft = Offset(center.x - radius * 0.55f, center.y - radius * 0.55f),
                        size = androidx.compose.ui.geometry.Size(radius * 1.1f, radius * 1.1f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
        drawCircle(
            color = gold,
            radius = radius * 0.22f
        )
    }
}
