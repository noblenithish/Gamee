package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.VoiceBridge
import com.example.ai.configureAppCheck
import com.example.auth.signOutUser
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.JourneyRepository
import com.example.engine.World3DRenderer
import com.example.export.JourneyZipExporter
import com.example.ui.AuthScreen
import com.example.ui.ChapterCutsceneOverlay
import com.example.ui.DrivingHud
import com.example.ui.EpilogueOverlay
import com.example.ui.EventOutcomeOverlay
import com.example.ui.JournalOverlay
import com.example.ui.OnFootExplorationHud
import com.example.ui.PauseOverlay
import com.example.ui.PhotoModeHud
import com.example.ui.RoadsideEventOverlay
import com.example.ui.RouteMapOverlay
import com.example.ui.RvInteriorOverlay
import com.example.ui.SettingsOverlay
import com.example.ui.TitleOverlayScreen
import com.example.ui.theme.DashboardCharcoal
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TheLastMileTheme
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute before setContent, ViewModels, or any Firebase.ai call
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            TheLastMileTheme {
                TheLastMileRoot()
            }
        }

        window.decorView.post {
            runCatching { hideSystemBarsForImmersion() }
        }
    }

    private fun hideSystemBarsForImmersion() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun TheLastMileRoot() {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }

    var currentUser by remember(firebaseReady) {
        mutableStateOf(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var localOfflineActive by remember { mutableStateOf(false) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            authInstance?.addAuthStateListener(listener)
            onDispose { authInstance?.removeAuthStateListener(listener) }
        }
    }

    if (currentUser == null && !localOfflineActive) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            },
            firebaseAvailable = firebaseReady,
            onPlayOffline = { localOfflineActive = true }
        )
    } else {
        val uid = currentUser?.uid ?: "local_driver"
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")
            ?: if (firebaseReady) "Traveler" else "Local Traveler"
        key(uid, firebaseReady) {
            AuthenticatedGameHost(
                userId = uid,
                userDisplayName = displayName,
                useCloudRepository = firebaseReady && currentUser != null,
                onSignedOut = {
                    currentUser = null
                    localOfflineActive = false
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    userId: String,
    userDisplayName: String,
    useCloudRepository: Boolean,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    val viewModel: GameViewModel = viewModel(
        key = "${userId}_$useCloudRepository",
        factory = viewModelFactory {
            initializer {
                val repo = if (useCloudRepository) {
                    runCatching { JourneyRepository(context.applicationContext) }.getOrNull()
                } else {
                    null
                }
                GameViewModel(
                    repository = repo,
                    userId = userId
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val postcards by viewModel.postcardsState.collectAsStateWithLifecycle()

    var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }

    // VoiceBridge for Maya AI Co-Driver hold-to-talk SpeechRecognizer + TextToSpeech
    val voiceBridge = remember(context, viewModel) {
        VoiceBridge(
            context = context,
            onListeningChanged = { viewModel.onMicListeningChanged(it) },
            onPartialTranscript = { viewModel.onMicPartialTranscript(it) },
            onFinalTranscript = { spoken -> viewModel.askMaya(spoken) },
            onVoiceError = { err -> viewModel.onVoiceError(err) },
            onSpeakingChanged = { speaking -> viewModel.onMayaSpeakingChanged(speaking) }
        )
    }

    DisposableEffect(voiceBridge, viewModel) {
        viewModel.onSpeakRequested = { text, pitch, rate ->
            voiceBridge.speak(text, pitch = pitch, rate = rate)
        }
        viewModel.onStopSpeakingRequested = {
            voiceBridge.stopSpeaking()
        }
        onDispose {
            viewModel.onSpeakRequested = null
            viewModel.onStopSpeakingRequested = null
            voiceBridge.release()
        }
    }

    // Runtime RECORD_AUDIO permission launcher for hold-to-talk Maya mic
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onVoiceError("Mic ready! Hold the Mic button to ask Maya anything.")
        } else {
            viewModel.onVoiceError("Microphone permission denied. Tap the chat icon beside the mic to type to Maya.")
        }
    }

    // Real Android ZIP Archive Export via Storage Access Framework (zero storage permissions needed)
    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            viewModel.setExportingState(exporting = true)
            try {
                val payload = viewModel.buildExportPayload(BuildConfig.VERSION_NAME)
                val result = JourneyZipExporter.exportToSafUri(context, uri, payload)
                viewModel.setExportingState(
                    exporting = false,
                    summary = "Exported ${result.fileName} (${result.entryCount} files, ${result.totalBytes / 1024} KB)."
                )
            } catch (e: Exception) {
                viewModel.setExportingState(
                    exporting = false,
                    error = "ZIP export failed: ${e.localizedMessage ?: "unable to write file"}"
                )
            }
        }
    }

    fun launchShareZipArchive() {
        scope.launch {
            viewModel.setExportingState(exporting = true)
            try {
                val payload = viewModel.buildExportPayload(BuildConfig.VERSION_NAME)
                val result = JourneyZipExporter.exportToShareableCacheZip(context, payload)
                val shareUri = result.shareUri ?: throw IllegalStateException("Missing archive URI")
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(Intent.EXTRA_SUBJECT, "The Last Mile — Android Test Archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Test Archive (.zip)"))
                viewModel.setExportingState(
                    exporting = false,
                    summary = "Prepared ${result.fileName} (${result.entryCount} files) for sharing."
                )
            } catch (e: Exception) {
                viewModel.setExportingState(
                    exporting = false,
                    error = "Could not share ZIP archive: ${e.localizedMessage ?: "unknown error"}"
                )
            }
        }
    }

    // Lifecycle sync for GL surface, audio engine, and cloud auto-save
    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    runCatching { glViewRef?.onResume() }
                    viewModel.onActivityResumed()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onActivityPaused()
                    runCatching { glViewRef?.onPause() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Optional Tilt Steering via Android Accelerometer (aligned with right-handed steering fix)
    DisposableEffect(uiState.controlScheme) {
        if (uiState.controlScheme != ControlScheme.TILT) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent?) {
                    val values = event?.values ?: return
                    val tiltSteer = (values[1] / 5.5f).coerceIn(-1f, 1f)
                    viewModel.steerInputTarget = tiltSteer
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (accel != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
                viewModel.steerInputTarget = 0f
            }
        }
    }

    // Auto-clear transient toasts cleanly
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(3400L)
            viewModel.clearToast()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        if (uiState.errorMessage != null) {
            delay(4400L)
            viewModel.clearError()
        }
    }

    // System Back button handling across overlays, cutscenes & camera modes
    BackHandler(
        enabled = uiState.activeOverlay != ActiveOverlay.TITLE &&
            (uiState.activeCutscene != null ||
                uiState.activeOverlay != ActiveOverlay.NONE ||
                uiState.cameraMode == CameraMode.PHOTO ||
                uiState.cameraMode == CameraMode.ON_FOOT)
    ) {
        when {
            uiState.activeCutscene != null -> viewModel.dismissChapterCutscene()
            uiState.activeOverlay != ActiveOverlay.NONE -> viewModel.setOverlay(ActiveOverlay.NONE)
            uiState.cameraMode == CameraMode.PHOTO -> viewModel.exitPhotoMode()
            uiState.cameraMode == CameraMode.ON_FOOT -> viewModel.returnToDriverSeat()
            else -> viewModel.setOverlay(ActiveOverlay.PAUSE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt)
    ) {
        // 1. Live Textured OpenGL ES 3D Road-Trip World
        if (uiState.activeOverlay != ActiveOverlay.TITLE) {
            AndroidView(
                factory = { ctx ->
                    GLSurfaceView(ctx).apply {
                        setEGLContextClientVersion(2)
                        setRenderer(World3DRenderer { viewModel.renderSnapshotRef.get() })
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                        glViewRef = this
                    }
                },
                onRelease = { view ->
                    runCatching { view.onPause() }
                    if (glViewRef === view) glViewRef = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Active Gameplay HUD (Driving / On-Foot / Photo Mode)
        if (uiState.activeOverlay == ActiveOverlay.NONE &&
            uiState.activeEvent == null &&
            uiState.eventOutcomeText == null &&
            uiState.activeCutscene == null
        ) {
            when (uiState.cameraMode) {
                CameraMode.CHASE, CameraMode.COCKPIT -> {
                    DrivingHud(
                        uiState = uiState,
                        onSteerChanged = { viewModel.steerInputTarget = it },
                        onThrottleChanged = { viewModel.throttleInput = it },
                        onBrakeChanged = { viewModel.brakeInput = it },
                        onGearSelected = { viewModel.setGear(it) },
                        onToggleCamera = { viewModel.toggleDrivingCamera() },
                        onToggleHeadlights = { viewModel.toggleHeadlights() },
                        onOpenInterior = { viewModel.openRvInterior() },
                        onStepOutside = { viewModel.stepOutsideRv() },
                        onOpenMap = { viewModel.setOverlay(ActiveOverlay.MAP) },
                        onOpenJournal = { viewModel.setOverlay(ActiveOverlay.JOURNAL) },
                        onEnterPhotoMode = { viewModel.enterPhotoMode() },
                        onOpenPause = { viewModel.setOverlay(ActiveOverlay.PAUSE) },
                        onCycleRadio = { viewModel.cycleRadioStation() },
                        onEngagePendingEvent = { viewModel.engagePendingEvent() },
                        onDismissPendingEvent = { viewModel.dismissPendingEvent() },
                        onMicPressStart = {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                voiceBridge.startHoldToTalk()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onMicPressRelease = {
                            voiceBridge.stopHoldToTalk()
                        },
                        onAskMayaText = { question ->
                            viewModel.askMaya(question)
                        },
                        onDismissMayaBanner = {
                            voiceBridge.stopSpeaking()
                            viewModel.clearMayaReplyBanner()
                        }
                    )
                }
                CameraMode.ON_FOOT -> {
                    OnFootExplorationHud(
                        uiState = uiState,
                        onMoveChanged = { mx, my ->
                            viewModel.footMoveX = mx
                            viewModel.footMoveY = my
                        },
                        onLookDelta = { dx, dy ->
                            viewModel.footLookDeltaX += dx
                            viewModel.footLookDeltaY += dy
                        },
                        onInspectArea = { viewModel.inspectNearbyArea() },
                        onReturnToRv = { viewModel.returnToDriverSeat() },
                        onOpenInterior = { viewModel.openRvInterior() },
                        onEnterPhotoMode = { viewModel.enterPhotoMode() }
                    )
                }
                CameraMode.PHOTO -> {
                    PhotoModeHud(
                        uiState = uiState,
                        onOrbit = { dx, dy, z -> viewModel.orbitPhotoCamera(dx, dy, z) },
                        onSelectFilter = { viewModel.setPhotoFilter(it) },
                        onCapture = { title, cap -> viewModel.capturePostcard(title, cap) },
                        onOpenAlbum = { viewModel.setOverlay(ActiveOverlay.JOURNAL) },
                        onExit = { viewModel.exitPhotoMode() }
                    )
                }
                CameraMode.CUTSCENE -> Unit
            }
        }

        // 3. Dad's Diary Cinematic Chapter Cutscene Overlay
        uiState.activeCutscene?.let { entry ->
            ChapterCutsceneOverlay(
                entry = entry,
                onContinue = { viewModel.dismissChapterCutscene() }
            )
        }

        // 4. Full Overlays (Title, RV Interior, Map, Journal, Settings, Pause, Epilogue)
        when (uiState.activeOverlay) {
            ActiveOverlay.TITLE -> {
                TitleOverlayScreen(
                    uiState = uiState,
                    userDisplayName = userDisplayName,
                    onContinueJourney = { viewModel.startOrResumeJourney() },
                    onNewJourney = { viewModel.startNewJourney() },
                    onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
                    onSignOut = {
                        if (useCloudRepository && credentialManager != null) {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        } else {
                            onSignedOut()
                        }
                    }
                )
            }
            ActiveOverlay.RV_INTERIOR -> {
                RvInteriorOverlay(
                    uiState = uiState,
                    onReturnToDriverSeat = { viewModel.returnToDriverSeat() },
                    onCycleRadio = { viewModel.cycleRadioStation() },
                    onSleepInBed = { viewModel.sleepInBed() },
                    onUseKitchen = { viewModel.useKitchen() },
                    onRepairFromStorage = { viewModel.repairFromStorage() },
                    onToggleInteriorLights = { viewModel.toggleInteriorLights() },
                    onStepOutside = { viewModel.stepOutsideRv() },
                    onLookOutWindow = { viewModel.lookOutWindow() },
                    onToggleCampfire = { viewModel.toggleCampfireSetup() }
                )
            }
            ActiveOverlay.MAP -> {
                RouteMapOverlay(
                    uiState = uiState,
                    onTravelToBiome = { viewModel.travelToBiomeStart(it) },
                    onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
                )
            }
            ActiveOverlay.JOURNAL, ActiveOverlay.PHOTO_GALLERY -> {
                JournalOverlay(
                    uiState = uiState,
                    postcards = postcards,
                    onReplayCutscene = { entry -> viewModel.startChapterCutscene(entry) },
                    onDeletePostcard = { viewModel.deletePostcard(it) },
                    onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
                )
            }
            ActiveOverlay.SETTINGS -> {
                SettingsOverlay(
                    uiState = uiState,
                    onQualityChange = { viewModel.setGraphicsQuality(it) },
                    onControlSchemeChange = { viewModel.setControlScheme(it) },
                    onMasterVolChange = { viewModel.setMasterVolume(it) },
                    onMusicVolChange = { viewModel.setMusicVolume(it) },
                    onToggleMute = { viewModel.toggleMute() },
                    onExportZipToDevice = {
                        exportZipLauncher.launch(JourneyZipExporter.suggestedFileName())
                    },
                    onShareZipArchive = { launchShareZipArchive() },
                    onClose = {
                        viewModel.setOverlay(
                            if (uiState.routeMiles <= 0.3f && !uiState.hasCloudSave) ActiveOverlay.TITLE else ActiveOverlay.NONE
                        )
                    }
                )
            }
            ActiveOverlay.PAUSE -> {
                PauseOverlay(
                    uiState = uiState,
                    onResume = { viewModel.setOverlay(ActiveOverlay.NONE) },
                    onSaveNow = { viewModel.saveJourneyToCloud(silent = false) },
                    onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
                    onReturnToTitle = {
                        viewModel.saveJourneyToCloud(silent = true)
                        viewModel.setOverlay(ActiveOverlay.TITLE)
                    }
                )
            }
            ActiveOverlay.EPILOGUE -> {
                EpilogueOverlay(
                    uiState = uiState,
                    onKeepExploring = { viewModel.setOverlay(ActiveOverlay.NONE) },
                    onReturnToTitle = { viewModel.setOverlay(ActiveOverlay.TITLE) }
                )
            }
            ActiveOverlay.NONE -> Unit
        }

        // 5. Dynamic Roadside Event Modal & Outcome Reflection
        uiState.activeEvent?.let { evt ->
            RoadsideEventOverlay(
                event = evt,
                onSelectChoice = { viewModel.selectEventChoice(it) }
            )
        }
        uiState.eventOutcomeText?.let { outcome ->
            EventOutcomeOverlay(
                outcomeText = outcome,
                onContinue = { viewModel.closeEventOutcome() }
            )
        }

        // 6. Atmospheric Floating Toast / Error Banner
        val bannerText = uiState.errorMessage ?: uiState.toastMessage
        val isError = uiState.errorMessage != null
        AnimatedVisibility(
            visible = bannerText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
        ) {
            if (bannerText != null) {
                Surface(
                    color = if (isError) MaterialTheme.colorScheme.error else DashboardCharcoal.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isError) MidnightAsphalt else SunsetAmber,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
