package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MayaCoDriverEngine
import com.example.ai.MayaRoadContext
import com.example.ai.MayaTurn
import com.example.audio.AmbientAudioEngine
import com.example.data.BiomeRegion
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.GearMode
import com.example.data.GraphicsQuality
import com.example.data.JourneyPostcard
import com.example.data.JourneyRepository
import com.example.data.JourneySave
import com.example.data.PhotoFilterStyle
import com.example.data.WeatherType
import com.example.engine.RenderSnapshot
import com.example.engine.RoadSpline
import com.example.engine.RvPhysicsEngine
import com.example.engine.RvPhysicsState
import com.example.export.ExportArchivePayload
import com.example.narrative.EventChoice
import com.example.narrative.JournalEntry
import com.example.narrative.MapPointOfInterest
import com.example.narrative.NarrativeCatalog
import com.example.narrative.PoiKind
import com.example.narrative.RoadsideEvent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.random.Random

enum class ActiveOverlay {
    NONE,
    TITLE,
    RV_INTERIOR,
    MAP,
    JOURNAL,
    SETTINGS,
    PAUSE,
    PHOTO_GALLERY,
    EPILOGUE
}

data class GameUiState(
    val hasCloudSave: Boolean = false,
    val isLoadingSave: Boolean = true,
    val cloudStatusText: String? = null,
    val errorMessage: String? = null,
    val activeOverlay: ActiveOverlay = ActiveOverlay.TITLE,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val speedMph: Int = 0,
    val gear: GearMode = GearMode.DRIVE,
    val routeMiles: Float = 0.25f,
    val currentBiome: BiomeRegion = BiomeRegion.PINEWOOD_VALLEY,
    val fuelLevel: Float = 92f,
    val vehicleCondition: Float = 96f,
    val tyreCondition: Float = 98f,
    val adrianCalm: Float = 68f,
    val timeOfDayHours: Float = 16.75f,
    val dayNumber: Int = 1,
    val weather: WeatherType = WeatherType.CLEAR,
    val interiorLightsOn: Boolean = true,
    val headlightsOn: Boolean = false,
    val engineRunning: Boolean = true,
    val isCampingActive: Boolean = false,
    val radioStationIndex: Int = 0,
    val currentRadioSubtitle: String = NarrativeCatalog.radioStations[0].broadcasts[0],
    val discoveredJournalIds: List<String> = listOf("entry_01"),
    val completedEventIds: List<String> = emptyList(),
    val collectedKeepsakes: List<String> = listOf("fathers_journal"),
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val controlScheme: ControlScheme = ControlScheme.WHEEL,
    val masterVolume: Float = 0.78f,
    val musicVolume: Float = 0.52f,
    val isMuted: Boolean = false,
    val photoFilter: PhotoFilterStyle = PhotoFilterStyle.GOLDEN_FILM,
    val activeEvent: RoadsideEvent? = null,
    val pendingRoadsidePrompt: RoadsideEvent? = null,
    val eventOutcomeText: String? = null,
    val activeCutscene: JournalEntry? = null,
    val nearbyPoi: MapPointOfInterest? = null,
    val nearRvDoor: Boolean = true,
    val toastMessage: String? = null,
    val cabinActionNote: String? = null,
    val steerVisual: Float = 0f,
    val journeyCompleted: Boolean = false,
    val isSavingToCloud: Boolean = false,
    // Maya AI Co-Driver live state
    val mayaListening: Boolean = false,
    val mayaThinking: Boolean = false,
    val mayaSpeaking: Boolean = false,
    val mayaPartialTranscript: String = "",
    val mayaLatestReply: String? = null,
    val mayaError: String? = null,
    val mayaHistory: List<MayaTurn> = emptyList(),
    // ZIP archive exporter state
    val isExportingZip: Boolean = false,
    val lastExportSummary: String? = null
) {
    val isParked: Boolean get() = gear == GearMode.PARK && speedMph == 0

    val formattedClock: String
        get() {
            val totalMin = (timeOfDayHours * 60).toInt()
            val h24 = (totalMin / 60) % 24
            val m = totalMin % 60
            val amPm = if (h24 < 12) "AM" else "PM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return "%d:%02d %s".format(h12, m, amPm)
        }

    val timeOfDayLabel: String
        get() = when {
            timeOfDayHours < 5.5f -> "Starry Night"
            timeOfDayHours < 8.0f -> "Early Dawn"
            timeOfDayHours < 11.5f -> "Morning Light"
            timeOfDayHours < 15.5f -> "Afternoon Sun"
            timeOfDayHours < 18.8f -> "Golden Hour"
            timeOfDayHours < 20.8f -> "Amber Dusk"
            else -> "Quiet Night"
        }
}

class GameViewModel(
    private val repository: JourneyRepository?,
    private val userId: String
) : ViewModel() {

    private val physicsEngine = RvPhysicsEngine()
    private val audioEngine = AmbientAudioEngine()
    private val mayaEngine = MayaCoDriverEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val localPostcards = MutableStateFlow<List<JourneyPostcard>>(emptyList())

    val postcardsState: StateFlow<List<JourneyPostcard>> = if (repository != null) {
        repository.observePostcards(userId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                _uiState.update { it.copy(errorMessage = firestoreError?.message ?: "Unable to sync postcards.") }
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )
    } else {
        localPostcards.asStateFlow()
    }

    private var physicsState = RvPhysicsState()
    val renderSnapshotRef = AtomicReference(RenderSnapshot())

    // Optional voice playback hook wired by MainActivity's VoiceBridge
    @Volatile var onSpeakRequested: ((text: String, pitch: Float, rate: Float) -> Unit)? = null
    @Volatile var onStopSpeakingRequested: (() -> Unit)? = null

    // Live touch/sensor controls updated directly without recomposition jitter
    @Volatile var steerInputTarget = 0f
    @Volatile var throttleInput = 0f
    @Volatile var brakeInput = 0f
    @Volatile var footMoveX = 0f
    @Volatile var footMoveY = 0f
    @Volatile var footLookDeltaX = 0f
    @Volatile var footLookDeltaY = 0f

    private var lastEventMile = 0.0f
    private var weatherTimerSec = 55f
    private var radioTimerSec = 18f
    private var autoSaveMilesAccumulator = 0f
    private var isLifecyclePaused = false
    private var loadedInitialCloudSave = false
    private var lightningFlash = 0f
    private var cameraBeforeCutscene = CameraMode.CHASE
    private var pendingCutsceneAfterOutcome: JournalEntry? = null
    private var mayaJob: Job? = null
    private var mayaTurnCounter = 0L

    init {
        observeCloudSave()
        startSimulationLoop()
    }

    private fun observeCloudSave() {
        val repo = repository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    hasCloudSave = false,
                    isLoadingSave = false,
                    cloudStatusText = "Local Session"
                )
            }
            return
        }
        viewModelScope.launch {
            repo.observeJourneySave(userId)
                .map<JourneySave?, Result<JourneySave?>> { Result.success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(Result.failure(firestoreError ?: error))
                }
                .collect { result ->
                    result.onSuccess { save ->
                        if (save != null && !loadedInitialCloudSave) {
                            loadedInitialCloudSave = true
                            applyCloudSave(save)
                        } else if (save == null) {
                            _uiState.update {
                                it.copy(hasCloudSave = false, isLoadingSave = false)
                            }
                        } else {
                            _uiState.update { it.copy(hasCloudSave = true, isLoadingSave = false) }
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                isLoadingSave = false,
                                errorMessage = err.localizedMessage ?: "Cloud Save sync interrupted."
                            )
                        }
                    }
                }
        }
    }

    private fun applyCloudSave(save: JourneySave) {
        val z = RoadSpline.zFromMile(save.routeProgressMiles.toFloat()).coerceAtLeast(25f)
        // Right-hand lane default is -1.75f in OpenGL right-handed (+Z forward) coordinates
        physicsState = RvPhysicsState(
            z = z,
            lateralOffset = -1.75f,
            worldX = RoadSpline.roadCenterX(z) - 1.75f,
            worldY = RoadSpline.roadElevationY(z),
            headingRad = RoadSpline.roadHeadingRad(z),
            gear = GearMode.DRIVE,
            engineRunning = true
        )
        lastEventMile = save.routeProgressMiles.toFloat()
        val stationIdx = save.radioStationIndex.toInt().coerceIn(0, NarrativeCatalog.radioStations.lastIndex)
        _uiState.update {
            it.copy(
                hasCloudSave = true,
                isLoadingSave = false,
                routeMiles = save.routeProgressMiles.toFloat(),
                currentBiome = BiomeRegion.fromRaw(save.currentBiomeId),
                fuelLevel = save.fuelLevel.toFloat(),
                vehicleCondition = save.vehicleCondition.toFloat(),
                tyreCondition = save.tyreCondition.toFloat(),
                adrianCalm = save.adrianCalm.toFloat(),
                timeOfDayHours = save.timeOfDayHours.toFloat(),
                dayNumber = save.dayNumber.toInt(),
                weather = WeatherType.fromRaw(save.weatherType),
                interiorLightsOn = save.interiorLightsOn,
                headlightsOn = save.headlightsOn,
                radioStationIndex = stationIdx,
                currentRadioSubtitle = NarrativeCatalog.radioStations[stationIdx].broadcasts.first(),
                discoveredJournalIds = save.discoveredJournalIds.ifEmpty { listOf("entry_01") },
                completedEventIds = save.completedEventIds,
                collectedKeepsakes = save.collectedKeepsakes.ifEmpty { listOf("fathers_journal") },
                graphicsQuality = GraphicsQuality.fromRaw(save.graphicsQuality),
                controlScheme = ControlScheme.fromRaw(save.controlScheme),
                journeyCompleted = save.journeyCompleted
            )
        }
        syncRenderSnapshot()
    }

    private fun startSimulationLoop() {
        audioEngine.start()
        viewModelScope.launch {
            var lastNanos = System.nanoTime()
            var uiSyncAccum = 0f

            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = now

                val state = _uiState.value
                val inCutscene = state.activeCutscene != null
                val simActive = !isLifecyclePaused &&
                    state.activeOverlay == ActiveOverlay.NONE &&
                    state.activeEvent == null &&
                    state.eventOutcomeText == null &&
                    !inCutscene

                if (inCutscene && !isLifecyclePaused) {
                    physicsState = physicsEngine.stepCutscene(physicsState, dt)
                    throttleInput = 0f
                    brakeInput = 0f
                } else if (simActive) {
                    when (state.cameraMode) {
                        CameraMode.CHASE, CameraMode.COCKPIT -> {
                            val (nextPhys, deltas) = physicsEngine.stepDriving(
                                current = physicsState,
                                dt = dt,
                                steerTarget = steerInputTarget,
                                throttle = throttleInput,
                                brake = brakeInput,
                                fuelLevel = state.fuelLevel,
                                vehicleCondition = state.vehicleCondition,
                                tyreCondition = state.tyreCondition,
                                weather = state.weather
                            )
                            physicsState = nextPhys
                            advanceWorldSystems(dt, deltas.milesDelta, deltas.fuelUsed, deltas.tyreWear, deltas.conditionWear)
                        }
                        CameraMode.ON_FOOT -> {
                            val lx = footLookDeltaX
                            val ly = footLookDeltaY
                            footLookDeltaX = 0f
                            footLookDeltaY = 0f
                            physicsState = physicsEngine.stepOnFoot(
                                current = physicsState,
                                dt = dt,
                                moveX = footMoveX,
                                moveY = footMoveY,
                                lookDeltaX = lx,
                                lookDeltaY = ly
                            )
                            advanceWorldSystems(dt, 0f, 0f, 0f, 0f)
                        }
                        CameraMode.PHOTO, CameraMode.CUTSCENE -> {
                            // Calmly held frame
                        }
                    }
                } else {
                    throttleInput = 0f
                    brakeInput = 0f
                }

                if (lightningFlash > 0f) {
                    lightningFlash = (lightningFlash - dt * 3.5f).coerceAtLeast(0f)
                } else if (simActive && state.weather == WeatherType.STORM && Random.nextFloat() < dt * 0.08f) {
                    lightningFlash = 0.85f
                }

                syncRenderSnapshot()

                uiSyncAccum += dt
                if (uiSyncAccum >= 0.05f) {
                    uiSyncAccum = 0f
                    pushTelemetryToUi()
                }

                delay(16L)
            }
        }
    }

    private fun advanceWorldSystems(
        dt: Float,
        milesDelta: Float,
        fuelUsed: Float,
        tyreWear: Float,
        conditionWear: Float
    ) {
        val state = _uiState.value
        val newMile = RoadSpline.mileFromZ(physicsState.z)
        val newBiome = BiomeRegion.fromMile(newMile)

        // Gentle day-night cycle (~1 in-game hour every 48 real seconds)
        var newHour = state.timeOfDayHours + (dt / 48f)
        var newDay = state.dayNumber
        if (newHour >= 24f) {
            newHour -= 24f
            newDay += 1
        }

        // Dynamic weather transitions
        weatherTimerSec -= dt
        var newWeather = state.weather
        if (weatherTimerSec <= 0f) {
            weatherTimerSec = 54f + Random.nextFloat() * 48f
            newWeather = pickBiomeWeather(newBiome)
        }

        // Radio broadcast narrative rotation
        radioTimerSec -= dt
        var radioText = state.currentRadioSubtitle
        if (radioTimerSec <= 0f) {
            radioTimerSec = 24f + Random.nextFloat() * 14f
            val station = NarrativeCatalog.radioStations.getOrNull(state.radioStationIndex)
            if (station != null && station.broadcasts.isNotEmpty()) {
                radioText = station.broadcasts[Random.nextInt(station.broadcasts.size)]
            }
        }

        val newFuel = (state.fuelLevel - fuelUsed).coerceIn(0f, 100f)
        val newTyre = (state.tyreCondition - tyreWear).coerceIn(15f, 100f)
        val newCond = (state.vehicleCondition - conditionWear).coerceIn(25f, 100f)
        val calmDrift = if (physicsState.speedMph in 10..56 && !physicsState.onShoulder) dt * 0.08f else 0f
        val newCalm = (state.adrianCalm + calmDrift).coerceIn(10f, 100f)

        // Nearby Point of Interest detection
        val nearPoi = NarrativeCatalog.pointsOfInterest.firstOrNull {
            abs(it.mile - newMile) < 0.85f
        }

        // Flow-friendly Event Director: never forcibly interrupts driving!
        // Spawns a gentle floating Pull-Over banner + Maya comment with 5+ quiet miles between events.
        var pendingPrompt = state.pendingRoadsidePrompt
        var mayaNotice = state.mayaLatestReply
        if (pendingPrompt == null &&
            state.activeEvent == null &&
            abs(newMile - lastEventMile) >= 4.5f &&
            physicsState.speedMph > 6
        ) {
            val candidate = NarrativeCatalog.roadsideEvents.firstOrNull { evt ->
                evt.id !in state.completedEventIds &&
                    newMile in evt.minMile..evt.maxMile &&
                    (evt.biome == null || evt.biome == newBiome)
            }
            if (candidate != null) {
                lastEventMile = newMile
                pendingPrompt = candidate
                mayaNotice = candidate.mayaCallout
            }
        } else if (pendingPrompt != null && newMile > pendingPrompt.maxMile + 1.8f) {
            pendingPrompt = null
        }

        // Auto-discover Dad's Diary chapter cutscene when passing its milestone milepost
        var triggeredCutscene: JournalEntry? = null
        var journals = state.discoveredJournalIds
        for (entry in NarrativeCatalog.journalEntries) {
            if (entry.triggerMile > 0f && newMile >= entry.triggerMile && entry.id !in journals) {
                journals = journals + entry.id
                triggeredCutscene = entry
                break
            }
        }

        // Check Homeward Hollow 120-mile journey completion
        val reachedHome = newMile >= 117.6f && !state.journeyCompleted
        val nextOverlay = if (reachedHome) ActiveOverlay.EPILOGUE else state.activeOverlay

        if (reachedHome && "entry_07" !in journals) {
            journals = journals + "entry_07"
        }

        _uiState.update {
            it.copy(
                routeMiles = newMile,
                currentBiome = newBiome,
                fuelLevel = newFuel,
                tyreCondition = newTyre,
                vehicleCondition = newCond,
                adrianCalm = newCalm,
                timeOfDayHours = newHour,
                dayNumber = newDay,
                weather = newWeather,
                currentRadioSubtitle = radioText,
                nearbyPoi = nearPoi,
                pendingRoadsidePrompt = pendingPrompt,
                mayaLatestReply = mayaNotice,
                discoveredJournalIds = journals,
                journeyCompleted = it.journeyCompleted || reachedHome,
                activeOverlay = nextOverlay
            )
        }

        if (triggeredCutscene != null && !reachedHome) {
            startChapterCutscene(triggeredCutscene)
        }

        // Quiet cloud auto-save every 4 miles
        autoSaveMilesAccumulator += milesDelta
        if (autoSaveMilesAccumulator >= 4.0f || reachedHome) {
            autoSaveMilesAccumulator = 0f
            saveJourneyToCloud(silent = !reachedHome)
        }
    }

    // --- Dad's Diary Chapter Cutscenes ---

    fun startChapterCutscene(entry: JournalEntry) {
        val currentCam = _uiState.value.cameraMode
        if (currentCam != CameraMode.CUTSCENE) {
            cameraBeforeCutscene = if (currentCam == CameraMode.PHOTO) CameraMode.CHASE else currentCam
        }
        physicsState = physicsState.copy(speedMs = 0f, cutscenePhase = 0f)
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                activeCutscene = entry,
                cameraMode = CameraMode.CUTSCENE,
                pendingRoadsidePrompt = null
            )
        }
        syncRenderSnapshot()
        // Speak father's diary excerpt warmly with slightly deeper calm pacing
        onSpeakRequested?.invoke(
            "Chapter ${entry.chapterNumber}, ${entry.title}. ${entry.fatherExcerpt}",
            0.92f,
            0.90f
        )
    }

    fun dismissChapterCutscene() {
        onStopSpeakingRequested?.invoke()
        _uiState.update {
            it.copy(
                activeCutscene = null,
                cameraMode = cameraBeforeCutscene
            )
        }
        syncRenderSnapshot()
    }

    // --- Maya AI Co-Driver Voice & Text Interaction ---

    fun onMicListeningChanged(listening: Boolean) {
        _uiState.update {
            it.copy(
                mayaListening = listening,
                mayaError = if (listening) null else it.mayaError,
                mayaPartialTranscript = if (listening) "" else it.mayaPartialTranscript
            )
        }
    }

    fun onMicPartialTranscript(partial: String) {
        _uiState.update { it.copy(mayaPartialTranscript = partial) }
    }

    fun onVoiceError(message: String) {
        _uiState.update {
            it.copy(
                mayaListening = false,
                mayaError = message
            )
        }
    }

    fun onMayaSpeakingChanged(speaking: Boolean) {
        _uiState.update { it.copy(mayaSpeaking = speaking) }
    }

    fun clearMayaReplyBanner() {
        _uiState.update { it.copy(mayaLatestReply = null, mayaError = null, mayaPartialTranscript = "") }
    }

    fun askMaya(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return

        mayaJob?.cancel()
        onStopSpeakingRequested?.invoke()

        val s = _uiState.value
        val playerTurn = MayaTurn(
            id = ++mayaTurnCounter,
            isFromPlayer = true,
            text = clean,
            mileStamp = s.routeMiles
        )
        _uiState.update {
            it.copy(
                mayaListening = false,
                mayaThinking = true,
                mayaError = null,
                mayaPartialTranscript = "",
                mayaLatestReply = "Maya is thinking…",
                mayaHistory = (it.mayaHistory + playerTurn).takeLast(30)
            )
        }

        val nextPoi = NarrativeCatalog.pointsOfInterest.firstOrNull { it.mile >= s.routeMiles }
            ?: NarrativeCatalog.pointsOfInterest.last()
        val station = NarrativeCatalog.radioStations.getOrElse(s.radioStationIndex) {
            NarrativeCatalog.radioStations[0]
        }
        val context = MayaRoadContext(
            biomeName = s.currentBiome.displayName,
            mile = s.routeMiles,
            totalMiles = RoadSpline.TOTAL_MILES,
            speedMph = s.speedMph,
            fuelPercent = s.fuelLevel.toInt(),
            vehicleConditionPercent = s.vehicleCondition.toInt(),
            tyrePercent = s.tyreCondition.toInt(),
            weatherName = s.weather.displayName,
            timeLabel = "${s.formattedClock} (${s.timeOfDayLabel})",
            gearLabel = s.gear.name,
            radioStationName = "${station.frequency} ${station.name}",
            nextLandmarkLabel = "${nextPoi.name} at mile ${"%.1f".format(nextPoi.mile)}",
            unlockedChaptersCount = s.discoveredJournalIds.size,
            totalChaptersCount = NarrativeCatalog.journalEntries.size
        )

        mayaJob = viewModelScope.launch {
            try {
                val finalReply = mayaEngine.askMayaStreaming(
                    playerQuestion = clean,
                    context = context,
                    onPartialText = { partial ->
                        if (partial.isNotEmpty()) {
                            _uiState.update { it.copy(mayaLatestReply = partial) }
                        }
                    }
                )
                val mayaTurn = MayaTurn(
                    id = ++mayaTurnCounter,
                    isFromPlayer = false,
                    text = finalReply,
                    mileStamp = _uiState.value.routeMiles
                )
                _uiState.update {
                    it.copy(
                        mayaThinking = false,
                        mayaLatestReply = finalReply,
                        mayaHistory = (it.mayaHistory + mayaTurn).takeLast(30)
                    )
                }
                onSpeakRequested?.invoke(finalReply, 1.06f, 0.99f)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        mayaThinking = false,
                        mayaLatestReply = null,
                        mayaError = "Maya couldn't reach AI Logic: ${e.localizedMessage ?: "Check connection & try again."}"
                    )
                }
            }
        }
    }

    // --- Real ZIP Export Payload ---

    fun setExportingState(exporting: Boolean, summary: String? = null, error: String? = null) {
        _uiState.update {
            it.copy(
                isExportingZip = exporting,
                lastExportSummary = summary ?: it.lastExportSummary,
                toastMessage = if (!exporting && summary != null) summary else it.toastMessage,
                errorMessage = error ?: it.errorMessage
            )
        }
    }

    fun buildExportPayload(appVersionName: String): ExportArchivePayload {
        val s = _uiState.value
        val saveSnapshot = JourneySave(
            userId = userId,
            routeProgressMiles = s.routeMiles.toDouble(),
            currentBiomeId = s.currentBiome.name,
            fuelLevel = s.fuelLevel.toDouble(),
            vehicleCondition = s.vehicleCondition.toDouble(),
            tyreCondition = s.tyreCondition.toDouble(),
            adrianCalm = s.adrianCalm.toDouble(),
            timeOfDayHours = s.timeOfDayHours.toDouble(),
            dayNumber = s.dayNumber.toLong(),
            weatherType = s.weather.name,
            interiorLightsOn = s.interiorLightsOn,
            headlightsOn = s.headlightsOn,
            radioStationIndex = s.radioStationIndex.toLong(),
            discoveredJournalIds = s.discoveredJournalIds,
            completedEventIds = s.completedEventIds,
            collectedKeepsakes = s.collectedKeepsakes,
            graphicsQuality = s.graphicsQuality.name,
            controlScheme = s.controlScheme.name,
            journeyCompleted = s.journeyCompleted
        )
        return ExportArchivePayload(
            journeySave = saveSnapshot,
            postcards = postcardsState.value,
            mayaHistory = s.mayaHistory,
            currentSpeedMph = s.speedMph,
            currentMile = s.routeMiles,
            currentGearLabel = s.gear.name,
            graphicsQualityLabel = s.graphicsQuality.label,
            controlSchemeLabel = s.controlScheme.label,
            appVersionName = appVersionName
        )
    }

    private fun pickBiomeWeather(biome: BiomeRegion): WeatherType {
        val r = Random.nextFloat()
        return when (biome) {
            BiomeRegion.PINEWOOD_VALLEY -> when {
                r < 0.45f -> WeatherType.CLEAR
                r < 0.78f -> WeatherType.MISTY
                else -> WeatherType.RAIN
            }
            BiomeRegion.SUNCREST_PASS -> when {
                r < 0.42f -> WeatherType.CLEAR
                r < 0.68f -> WeatherType.MISTY
                r < 0.88f -> WeatherType.OVERCAST
                else -> WeatherType.STORM
            }
            BiomeRegion.AMBER_COAST -> when {
                r < 0.30f -> WeatherType.MISTY
                r < 0.65f -> WeatherType.RAIN
                r < 0.85f -> WeatherType.OVERCAST
                else -> WeatherType.CLEAR
            }
            BiomeRegion.RED_MESA -> when {
                r < 0.82f -> WeatherType.CLEAR
                else -> WeatherType.OVERCAST
            }
            BiomeRegion.HOMEWARD_HOLLOW -> when {
                r < 0.62f -> WeatherType.CLEAR
                r < 0.85f -> WeatherType.MISTY
                else -> WeatherType.RAIN
            }
        }
    }

    private fun pushTelemetryToUi() {
        val state = _uiState.value
        val nearDoor = physicsEngine.distanceToRvDoor(physicsState) < 5.5f
        _uiState.update {
            it.copy(
                speedMph = physicsState.speedMph,
                gear = physicsState.gear,
                engineRunning = physicsState.engineRunning,
                steerVisual = physicsState.steerInput,
                nearRvDoor = nearDoor
            )
        }

        val station = NarrativeCatalog.radioStations.getOrNull(state.radioStationIndex)
        audioEngine.updateParams(
            AmbientAudioEngine.AudioParams(
                speedMph = physicsState.speedMph.toFloat(),
                rpmNormalized = physicsState.rpmNormalized,
                throttleInput = physicsState.throttleInput,
                engineRunning = physicsState.engineRunning && state.activeOverlay != ActiveOverlay.TITLE,
                onShoulder = physicsState.onShoulder,
                weather = state.weather,
                biome = state.currentBiome,
                timeOfDayHours = state.timeOfDayHours,
                radioPlaysMusic = station?.playsMusic == true && state.activeOverlay != ActiveOverlay.TITLE,
                isParkedCamping = state.isCampingActive,
                masterVolume = state.masterVolume,
                musicVolume = state.musicVolume,
                isMuted = state.isMuted,
                isVoiceDucking = state.mayaListening || state.mayaSpeaking || state.activeCutscene != null
            )
        )
    }

    private fun syncRenderSnapshot() {
        val s = _uiState.value
        renderSnapshotRef.set(
            RenderSnapshot(
                physics = physicsState,
                cameraMode = s.cameraMode,
                timeOfDayHours = s.timeOfDayHours,
                weather = s.weather,
                headlightsOn = s.headlightsOn,
                interiorLightsOn = s.interiorLightsOn,
                graphicsQuality = s.graphicsQuality,
                photoFilter = s.photoFilter,
                isPhotoMode = s.cameraMode == CameraMode.PHOTO,
                isCampingActive = s.isCampingActive,
                lightningFlash = lightningFlash
            )
        )
    }

    // --- Player Controls & Actions ---

    fun startOrResumeJourney() {
        _uiState.update { it.copy(activeOverlay = ActiveOverlay.NONE) }
        if (!_uiState.value.hasCloudSave) {
            saveJourneyToCloud(silent = true)
            // Introduce Chapter 1 opening diary moment on brand-new trip
            NarrativeCatalog.journalEntries.firstOrNull()?.let { startChapterCutscene(it) }
        }
    }

    fun startNewJourney() {
        val currentQuality = _uiState.value.graphicsQuality
        val currentControl = _uiState.value.controlScheme
        physicsState = RvPhysicsState()
        lastEventMile = 0f
        mayaEngine.clearHistory()
        _uiState.update {
            GameUiState(
                hasCloudSave = true,
                isLoadingSave = false,
                activeOverlay = ActiveOverlay.NONE,
                graphicsQuality = currentQuality,
                controlScheme = currentControl,
                toastMessage = "A fresh 120-mile road opens ahead."
            )
        }
        syncRenderSnapshot()
        NarrativeCatalog.journalEntries.firstOrNull()?.let { startChapterCutscene(it) }
        viewModelScope.launch {
            repository?.resetJourney(currentQuality, currentControl)
        }
    }

    fun setGear(gear: GearMode) {
        if (gear == GearMode.PARK) {
            physicsState = physicsState.copy(gear = GearMode.PARK, speedMs = 0f)
        } else {
            physicsState = physicsState.copy(gear = gear, engineRunning = true)
            _uiState.update { it.copy(isCampingActive = false) }
        }
        pushTelemetryToUi()
    }

    fun toggleDrivingCamera() {
        _uiState.update {
            val next = if (it.cameraMode == CameraMode.CHASE) CameraMode.COCKPIT else CameraMode.CHASE
            it.copy(cameraMode = next)
        }
        syncRenderSnapshot()
    }

    fun toggleHeadlights() {
        _uiState.update { it.copy(headlightsOn = !it.headlightsOn) }
        syncRenderSnapshot()
    }

    fun toggleInteriorLights() {
        _uiState.update {
            val next = !it.interiorLightsOn
            it.copy(
                interiorLightsOn = next,
                cabinActionNote = if (next) "Warm amber cabin lamps switched on." else "Cabin lights dimmed to twilight."
            )
        }
        syncRenderSnapshot()
    }

    fun openRvInterior() {
        physicsState = physicsState.copy(gear = GearMode.PARK, speedMs = 0f)
        _uiState.update {
            it.copy(
                gear = GearMode.PARK,
                speedMph = 0,
                activeOverlay = ActiveOverlay.RV_INTERIOR,
                cabinActionNote = null
            )
        }
        syncRenderSnapshot()
    }

    fun returnToDriverSeat() {
        physicsState = physicsState.copy(engineRunning = true)
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                cameraMode = if (it.cameraMode == CameraMode.ON_FOOT || it.cameraMode == CameraMode.PHOTO || it.cameraMode == CameraMode.CUTSCENE) {
                    CameraMode.CHASE
                } else it.cameraMode,
                isCampingActive = false,
                cabinActionNote = null
            )
        }
        syncRenderSnapshot()
    }

    fun stepOutsideRv() {
        physicsState = physicsEngine.enterOnFoot(physicsState.copy(engineRunning = false))
        _uiState.update {
            it.copy(
                activeOverlay = ActiveOverlay.NONE,
                cameraMode = CameraMode.ON_FOOT,
                gear = GearMode.PARK,
                speedMph = 0,
                toastMessage = "Stepped outside. Drag right to look, left pad to walk."
            )
        }
        syncRenderSnapshot()
    }

    fun inspectNearbyArea() {
        val poi = _uiState.value.nearbyPoi
        val message = if (poi != null) {
            if (poi.kind == PoiKind.FUEL_STOP) {
                _uiState.update { it.copy(fuelLevel = 100f) }
                "${poi.inspectionNote} (Tank refilled to 100%)"
            } else {
                _uiState.update { it.copy(adrianCalm = (it.adrianCalm + 8f).coerceAtMost(100f)) }
                poi.inspectionNote
            }
        } else {
            val biome = _uiState.value.currentBiome
            "You breathe in the quiet air of ${biome.displayName}. The old camper ticks softly as its engine cools."
        }
        _uiState.update { it.copy(toastMessage = message) }
    }

    // --- RV Interior Interactive Stations ---

    fun sleepInBed() {
        val state = _uiState.value
        val nextDay = if (state.timeOfDayHours >= 6.5f) state.dayNumber + 1 else state.dayNumber
        physicsState = physicsState.copy(engineRunning = false, gear = GearMode.PARK, speedMs = 0f)
        _uiState.update {
            it.copy(
                timeOfDayHours = 6.5f,
                dayNumber = nextDay,
                adrianCalm = 100f,
                isCampingActive = true,
                weather = pickBiomeWeather(it.currentBiome),
                cabinActionNote = "You slept deeply until golden dawn. Day $nextDay begins with clear thoughts."
            )
        }
        syncRenderSnapshot()
        saveJourneyToCloud(silent = false)
    }

    fun useKitchen() {
        _uiState.update {
            val newHour = (it.timeOfDayHours + 0.35f) % 24f
            it.copy(
                timeOfDayHours = newHour,
                adrianCalm = (it.adrianCalm + 18f).coerceAtMost(100f),
                isCampingActive = true,
                cabinActionNote = "Fresh coffee steams in your father's enamel mug. The little camper smells like cedar and warmth."
            )
        }
        syncRenderSnapshot()
    }

    fun repairFromStorage() {
        _uiState.update {
            val newHour = (it.timeOfDayHours + 0.5f) % 24f
            it.copy(
                timeOfDayHours = newHour,
                vehicleCondition = (it.vehicleCondition + 28f).coerceAtMost(100f),
                tyreCondition = (it.tyreCondition + 35f).coerceAtMost(100f),
                fuelLevel = (it.fuelLevel + 18f).coerceAtMost(100f),
                cabinActionNote = "Checked oil, tightened belts, patched tyres, and poured the reserve jerrycan into the tank."
            )
        }
        saveJourneyToCloud(silent = true)
    }

    fun lookOutWindow() {
        val s = _uiState.value
        val note = when (s.weather) {
            WeatherType.RAIN, WeatherType.STORM ->
                "Silver raindrops trace slow paths across the glass overlooking ${s.currentBiome.displayName}."
            WeatherType.MISTY ->
                "Soft valley mist drifts past the pines outside. Everything feels unhurried."
            else ->
                "${s.timeOfDayLabel} settles across ${s.currentBiome.displayName}. The open road waits whenever you're ready."
        }
        _uiState.update { it.copy(cabinActionNote = note) }
    }

    fun cycleRadioStation() {
        audioEngine.triggerRadioStatic()
        val stations = NarrativeCatalog.radioStations
        val nextIndex = (_uiState.value.radioStationIndex + 1) % stations.size
        val station = stations[nextIndex]
        val line = station.broadcasts.first()
        _uiState.update {
            it.copy(
                radioStationIndex = nextIndex,
                currentRadioSubtitle = line,
                cabinActionNote = "Tuned radio to ${station.frequency} · ${station.name}"
            )
        }
    }

    fun toggleCampfireSetup() {
        val next = !_uiState.value.isCampingActive
        physicsState = physicsState.copy(gear = GearMode.PARK, speedMs = 0f, engineRunning = !next)
        _uiState.update {
            it.copy(
                isCampingActive = next,
                gear = GearMode.PARK,
                toastMessage = if (next) "Camp pitched beside the RV. Warm embers crackle." else "Camp packed away neatly."
            )
        }
        syncRenderSnapshot()
    }

    // --- Dynamic Roadside Events ---

    fun engagePendingEvent() {
        val pending = _uiState.value.pendingRoadsidePrompt ?: return
        physicsState = physicsState.copy(speedMs = 0f, gear = GearMode.PARK)
        _uiState.update {
            it.copy(
                activeEvent = pending,
                pendingRoadsidePrompt = null
            )
        }
    }

    fun dismissPendingEvent() {
        _uiState.update { it.copy(pendingRoadsidePrompt = null) }
    }

    fun selectEventChoice(choice: EventChoice) {
        val evt = _uiState.value.activeEvent ?: return
        var newlyUnlockedEntry: JournalEntry? = null
        _uiState.update { state ->
            var newHour = state.timeOfDayHours + choice.timeAdvanceHours
            var newDay = state.dayNumber
            if (newHour >= 24f) {
                newHour -= 24f
                newDay += 1
            }
            val updatedJournals = if (choice.unlockJournalId != null && choice.unlockJournalId !in state.discoveredJournalIds) {
                newlyUnlockedEntry = NarrativeCatalog.journalEntries.firstOrNull { it.id == choice.unlockJournalId }
                state.discoveredJournalIds + choice.unlockJournalId
            } else state.discoveredJournalIds

            val updatedKeepsakes = if (choice.grantKeepsakeId != null && choice.grantKeepsakeId !in state.collectedKeepsakes) {
                state.collectedKeepsakes + choice.grantKeepsakeId
            } else state.collectedKeepsakes

            val updatedEvents = if (evt.id !in state.completedEventIds) {
                state.completedEventIds + evt.id
            } else state.completedEventIds

            state.copy(
                fuelLevel = (state.fuelLevel + choice.fuelDelta).coerceIn(0f, 100f),
                vehicleCondition = (state.vehicleCondition + choice.conditionDelta).coerceIn(20f, 100f),
                tyreCondition = (state.tyreCondition + choice.tyreDelta).coerceIn(15f, 100f),
                adrianCalm = (state.adrianCalm + choice.calmDelta).coerceIn(0f, 100f),
                timeOfDayHours = newHour,
                dayNumber = newDay,
                weather = choice.triggerWeather ?: state.weather,
                discoveredJournalIds = updatedJournals,
                collectedKeepsakes = updatedKeepsakes,
                completedEventIds = updatedEvents,
                activeEvent = null,
                eventOutcomeText = choice.outcomeText
            )
        }
        pendingCutsceneAfterOutcome = newlyUnlockedEntry
        syncRenderSnapshot()
        saveJourneyToCloud(silent = true)
    }

    fun closeEventOutcome() {
        _uiState.update { it.copy(eventOutcomeText = null) }
        val cutscene = pendingCutsceneAfterOutcome
        pendingCutsceneAfterOutcome = null
        if (cutscene != null) {
            startChapterCutscene(cutscene)
        }
    }

    // --- Map Fast-Travel / Route Inspection ---

    fun travelToBiomeStart(biome: BiomeRegion) {
        val z = RoadSpline.zFromMile(biome.startMile + 0.35f).coerceAtLeast(25f)
        physicsState = RvPhysicsState(
            z = z,
            lateralOffset = -1.75f,
            worldX = RoadSpline.roadCenterX(z) - 1.75f,
            worldY = RoadSpline.roadElevationY(z),
            headingRad = RoadSpline.roadHeadingRad(z),
            gear = GearMode.DRIVE,
            engineRunning = true
        )
        lastEventMile = biome.startMile
        _uiState.update {
            it.copy(
                routeMiles = RoadSpline.mileFromZ(z),
                currentBiome = biome,
                activeOverlay = ActiveOverlay.NONE,
                cameraMode = CameraMode.CHASE,
                toastMessage = "Arrived at ${biome.displayName}"
            )
        }
        syncRenderSnapshot()
        saveJourneyToCloud(silent = true)
    }

    // --- Photography Mode ---

    fun enterPhotoMode() {
        physicsState = physicsState.copy(speedMs = 0f)
        _uiState.update {
            it.copy(
                cameraMode = CameraMode.PHOTO,
                activeOverlay = ActiveOverlay.NONE
            )
        }
        syncRenderSnapshot()
    }

    fun exitPhotoMode() {
        _uiState.update { it.copy(cameraMode = CameraMode.CHASE) }
        syncRenderSnapshot()
    }

    fun orbitPhotoCamera(dx: Float, dy: Float, zoomDelta: Float = 0f) {
        physicsState = physicsEngine.orbitPhotoCamera(physicsState, dx, dy, zoomDelta)
        syncRenderSnapshot()
    }

    fun setPhotoFilter(filter: PhotoFilterStyle) {
        _uiState.update { it.copy(photoFilter = filter) }
        syncRenderSnapshot()
    }

    fun capturePostcard(customTitle: String, customCaption: String) {
        val s = _uiState.value
        val title = customTitle.trim().ifBlank { "${s.currentBiome.displayName} · Mile ${"%.1f".format(s.routeMiles)}" }
        val caption = customCaption.trim().ifBlank { "${s.timeOfDayLabel} under ${s.weather.displayName.lowercase()}." }
        val repo = repository
        if (repo == null) {
            val localCard = JourneyPostcard(
                id = "local_${System.currentTimeMillis()}",
                userId = userId,
                title = title,
                caption = caption,
                biomeId = s.currentBiome.name,
                timeOfDayLabel = s.timeOfDayLabel,
                weatherLabel = s.weather.displayName,
                filterStyle = s.photoFilter.name,
                mileMarker = s.routeMiles.toDouble()
            )
            localPostcards.update { listOf(localCard) + it }
            _uiState.update { it.copy(toastMessage = "Postcard saved to session album.") }
            return
        }
        viewModelScope.launch {
            val res = repo.addPostcard(
                title = title,
                caption = caption,
                biome = s.currentBiome,
                timeOfDayLabel = s.timeOfDayLabel,
                weatherLabel = s.weather.displayName,
                filterStyle = s.photoFilter,
                mileMarker = s.routeMiles.toDouble()
            )
            res.onSuccess {
                _uiState.update { it.copy(toastMessage = "Postcard saved to Cloud Album.") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save postcard.") }
            }
        }
    }

    fun deletePostcard(postcardId: String) {
        val repo = repository
        if (repo == null) {
            localPostcards.update { list -> list.filterNot { it.id == postcardId } }
            return
        }
        viewModelScope.launch {
            repo.deletePostcard(postcardId).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to remove postcard.") }
            }
        }
    }

    // --- Overlays, Settings & Cloud Save ---

    fun setOverlay(overlay: ActiveOverlay) {
        _uiState.update { it.copy(activeOverlay = overlay) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        _uiState.update { it.copy(graphicsQuality = quality) }
        syncRenderSnapshot()
    }

    fun setControlScheme(scheme: ControlScheme) {
        _uiState.update { it.copy(controlScheme = scheme) }
    }

    fun setMasterVolume(vol: Float) {
        _uiState.update { it.copy(masterVolume = vol.coerceIn(0f, 1f)) }
    }

    fun setMusicVolume(vol: Float) {
        _uiState.update { it.copy(musicVolume = vol.coerceIn(0f, 1f)) }
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun saveJourneyToCloud(silent: Boolean = false) {
        val repo = repository
        if (repo == null) {
            if (!silent) {
                _uiState.update { it.copy(toastMessage = "Local session active — export ZIP in Settings to keep a copy.") }
            }
            return
        }
        val s = _uiState.value
        val payload = JourneySave(
            userId = userId,
            routeProgressMiles = s.routeMiles.toDouble(),
            currentBiomeId = s.currentBiome.name,
            fuelLevel = s.fuelLevel.toDouble(),
            vehicleCondition = s.vehicleCondition.toDouble(),
            tyreCondition = s.tyreCondition.toDouble(),
            adrianCalm = s.adrianCalm.toDouble(),
            timeOfDayHours = s.timeOfDayHours.toDouble(),
            dayNumber = s.dayNumber.toLong(),
            weatherType = s.weather.name,
            interiorLightsOn = s.interiorLightsOn,
            headlightsOn = s.headlightsOn,
            radioStationIndex = s.radioStationIndex.toLong(),
            discoveredJournalIds = s.discoveredJournalIds,
            completedEventIds = s.completedEventIds,
            collectedKeepsakes = s.collectedKeepsakes,
            graphicsQuality = s.graphicsQuality.name,
            controlScheme = s.controlScheme.name,
            journeyCompleted = s.journeyCompleted
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingToCloud = true) }
            val result = repo.saveJourney(payload)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isSavingToCloud = false,
                        hasCloudSave = true,
                        cloudStatusText = "Synced to Cloud",
                        toastMessage = if (!silent) "Journey saved to Cloud." else it.toastMessage
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSavingToCloud = false,
                        errorMessage = if (!silent) err.localizedMessage ?: "Could not save progress." else null
                    )
                }
            }
        }
    }

    fun onActivityPaused() {
        isLifecyclePaused = true
        audioEngine.setPaused(true)
        onStopSpeakingRequested?.invoke()
        if (_uiState.value.activeOverlay == ActiveOverlay.NONE) {
            saveJourneyToCloud(silent = true)
        }
    }

    fun onActivityResumed() {
        isLifecyclePaused = false
        audioEngine.setPaused(false)
    }

    override fun onCleared() {
        mayaJob?.cancel()
        audioEngine.stop()
        super.onCleared()
    }
}
