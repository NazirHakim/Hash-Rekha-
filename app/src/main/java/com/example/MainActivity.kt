package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.PalmSide
import com.example.ui.HastRekhaViewModel
import com.example.ui.components.VoiceNarrationBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PalmCaptureScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.HastRekhaTheme
import com.example.ui.voice.PalmVoiceController
import com.example.util.ReadingExporter
import kotlinx.coroutines.launch

object HastRekhaRoutes {
    const val WELCOME = "welcome"
    const val PROFILE = "profile"
    const val CAPTURE = "capture"
    const val ANALYSIS = "analysis"
    const val RESULTS = "results"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HastRekhaApp()
        }
    }
}

@Composable
fun HastRekhaApp(viewModel: HastRekhaViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedReadings by viewModel.savedReadings.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val voiceController = remember { PalmVoiceController(context) }
    val voiceState by voiceController.state.collectAsStateWithLifecycle()
    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var showShareDialog by remember { mutableStateOf(false) }

    HastRekhaTheme(themeMode = uiState.themeMode) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            NavHost(
                navController = navController,
                startDestination = HastRekhaRoutes.WELCOME
            ) {
                composable(HastRekhaRoutes.WELCOME) {
                    WelcomeScreen(
                        consentAccepted = uiState.consentAccepted,
                        hasApiKey = uiState.hasApiKey,
                        savedCount = savedReadings.size,
                        onConsentChange = viewModel::setConsentAccepted,
                        onBeginReading = { navController.navigate(HastRekhaRoutes.PROFILE) },
                        onTrySample = {
                            viewModel.openSampleReading()
                            navController.navigate(HastRekhaRoutes.RESULTS)
                        },
                        onOpenHistory = { navController.navigate(HastRekhaRoutes.HISTORY) },
                        onOpenAbout = { navController.navigate(HastRekhaRoutes.ABOUT) },
                        onOpenSettings = {
                            viewModel.clearBanner()
                            navController.navigate(HastRekhaRoutes.SETTINGS)
                        }
                    )
                }

                composable(HastRekhaRoutes.PROFILE) {
                    ProfileScreen(
                        profile = uiState.profile,
                        onUpdateProfile = viewModel::updateProfile,
                        onBack = { navController.popBackStack() },
                        onContinueToCapture = {
                            viewModel.startNewCaptureFlow()
                            navController.navigate(HastRekhaRoutes.CAPTURE)
                        }
                    )
                }

                composable(HastRekhaRoutes.CAPTURE) {
                    PalmCaptureScreen(
                        activeSide = uiState.activeCaptureSide,
                        leftValidation = uiState.leftValidation,
                        rightValidation = uiState.rightValidation,
                        hasApiKey = uiState.hasApiKey,
                        onSelectSide = viewModel::setActiveCaptureSide,
                        onPhotoFromGallery = viewModel::onPhotoFromGallery,
                        onPhotoCapturedFile = viewModel::onPhotoCapturedFile,
                        onRetake = viewModel::retakeActiveSide,
                        onAnalyzeBothPalms = {
                            viewModel.startAnalysis()
                            navController.navigate(HastRekhaRoutes.ANALYSIS)
                        },
                        onOpenSettings = {
                            viewModel.clearBanner()
                            navController.navigate(HastRekhaRoutes.SETTINGS)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(HastRekhaRoutes.ANALYSIS) {
                    AnalysisScreen(
                        analysisState = uiState.analysisState,
                        onRetry = viewModel::startAnalysis,
                        onOpenSettings = {
                            viewModel.clearBanner()
                            navController.navigate(HastRekhaRoutes.SETTINGS)
                        },
                        onBackToCapture = { navController.popBackStack() },
                        onAnalysisComplete = {
                            navController.navigate(HastRekhaRoutes.RESULTS) {
                                popUpTo(HastRekhaRoutes.WELCOME)
                            }
                        }
                    )
                }

                composable(HastRekhaRoutes.RESULTS) {
                    val report = uiState.currentReport
                    ResultsScreen(
                        report = report,
                        activeNarrationId = voiceState.activeNarrationId,
                        onPlaySectionNarration = { sectionId, englishText, hindiText ->
                            voiceController.speakSection(
                                sectionId = sectionId,
                                title = sectionId.replaceFirstChar { it.uppercase() },
                                englishText = englishText,
                                hindiText = hindiText
                            )
                        },
                        onStopNarration = voiceController::stop,
                        onUpdateLinePoints = viewModel::updateLinePoints,
                        onShareClick = { showShareDialog = true },
                        voiceBarContent = {
                            if (report != null) {
                                VoiceNarrationBar(
                                    voiceState = voiceState,
                                    onSelectLanguage = voiceController::setLanguage,
                                    onSelectSpeed = voiceController::setSpeed,
                                    onPlayWholeReport = { voiceController.speakWholeReport(report) },
                                    onTogglePlayPause = voiceController::togglePlayPause,
                                    onStop = voiceController::stop
                                )
                            }
                        },
                        onBack = {
                            voiceController.stop()
                            navController.popBackStack()
                        }
                    )
                }

                composable(HastRekhaRoutes.HISTORY) {
                    HistoryScreen(
                        readings = savedReadings,
                        onOpenReading = { report ->
                            viewModel.openSavedReading(report)
                            navController.navigate(HastRekhaRoutes.RESULTS)
                        },
                        onDeleteReading = viewModel::deleteReading,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(HastRekhaRoutes.SETTINGS) {
                    SettingsScreen(
                        currentApiKey = viewModel.getDecryptedApiKey(),
                        hasApiKey = uiState.hasApiKey,
                        apiKeyMasked = uiState.apiKeyMasked,
                        currentModelId = uiState.modelId,
                        themeMode = uiState.themeMode,
                        statusMessage = uiState.statusBannerMessage,
                        onSaveApiKey = viewModel::saveApiKey,
                        onSaveModelId = viewModel::saveModelId,
                        onSelectTheme = viewModel::setThemeMode,
                        onDeleteAllData = {
                            voiceController.stop()
                            viewModel.deleteAllData()
                        },
                        onOpenAbout = { navController.navigate(HastRekhaRoutes.ABOUT) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(HastRekhaRoutes.ABOUT) {
                    AboutScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }

        val currentReport = uiState.currentReport
        if (showShareDialog && currentReport != null) {
            AlertDialog(
                onDismissRequest = { showShareDialog = false },
                title = { Text("Share Reading") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Export your annotated palm map or complete reading report:")
                        Button(
                            onClick = {
                                showShareDialog = false
                                scope.launch {
                                    runCatching {
                                        val uri = ReadingExporter.exportAnnotatedPalmImage(
                                            context,
                                            currentReport,
                                            currentReport.primaryHand
                                        )
                                        ReadingExporter.launchShareIntent(
                                            context,
                                            uri,
                                            "image/png",
                                            "Share Annotated Palm Image"
                                        )
                                    }.onFailure { err ->
                                        android.widget.Toast.makeText(
                                            context,
                                            err.message ?: "Unable to export image.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Share Annotated Palm Image (PNG)")
                        }
                        OutlinedButton(
                            onClick = {
                                showShareDialog = false
                                scope.launch {
                                    runCatching {
                                        val uri = ReadingExporter.exportReportPdf(context, currentReport)
                                        ReadingExporter.launchShareIntent(
                                            context,
                                            uri,
                                            "application/pdf",
                                            "Share Hast Rekha PDF Report"
                                        )
                                    }.onFailure { err ->
                                        android.widget.Toast.makeText(
                                            context,
                                            err.message ?: "Unable to export PDF.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Share Full Report (PDF)")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showShareDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
