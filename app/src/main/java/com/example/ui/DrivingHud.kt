package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RvHookup
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraMode
import com.example.data.ControlScheme
import com.example.data.GearMode
import com.example.data.WeatherType
import com.example.engine.RoadSpline
import com.example.narrative.NarrativeCatalog
import com.example.ui.theme.CoastalSlate
import com.example.ui.theme.DashboardCharcoal
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.MutedSand
import com.example.ui.theme.PineSage
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TerracottaRust
import com.example.ui.theme.WarmCream
import com.example.ui.theme.WarmRoseAlert
import com.example.viewmodel.GameUiState
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt

@Composable
fun DrivingHud(
    uiState: GameUiState,
    onSteerChanged: (Float) -> Unit,
    onThrottleChanged: (Float) -> Unit,
    onBrakeChanged: (Float) -> Unit,
    onGearSelected: (GearMode) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onOpenInterior: () -> Unit,
    onStepOutside: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenJournal: () -> Unit,
    onEnterPhotoMode: () -> Unit,
    onOpenPause: () -> Unit,
    onCycleRadio: () -> Unit,
    onEngagePendingEvent: () -> Unit,
    onDismissPendingEvent: () -> Unit,
    onMicPressStart: () -> Unit,
    onMicPressRelease: () -> Unit,
    onAskMayaText: (String) -> Unit,
    onDismissMayaBanner: () -> Unit
) {
    var showQuickAskDialog by remember { mutableStateOf(false) }
    var typedQuestion by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // --- TOP HUD BAR ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Biome, 120-Mile Odometer, Clock & Weather pill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.border(1.dp, WarmCream.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = uiState.currentBiome.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmCream
                            )
                            Text(
                                text = "MILE ${"%.1f".format(uiState.routeMiles)} / ${RoadSpline.TOTAL_MILES.toInt()}.0  ·  DAY ${uiState.dayNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunsetAmber
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(WarmCream.copy(alpha = 0.18f))
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when (uiState.weather) {
                                    WeatherType.RAIN, WeatherType.STORM -> Icons.Default.WaterDrop
                                    WeatherType.MISTY, WeatherType.OVERCAST -> Icons.Default.Cloud
                                    WeatherType.CLEAR -> Icons.Default.WbSunny
                                },
                                contentDescription = uiState.weather.displayName,
                                tint = if (uiState.weather == WeatherType.CLEAR) SunsetAmber else CoastalSlate,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = uiState.formattedClock,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmCream
                                )
                                Text(
                                    text = uiState.weather.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSand
                                )
                            }
                        }
                    }
                }

                // Compact FM Radio Frequency & Broadcast Ticker
                val station = NarrativeCatalog.radioStations.getOrElse(uiState.radioStationIndex) {
                    NarrativeCatalog.radioStations[0]
                }
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.70f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clickable { onCycleRadio() }
                        .testTag("hud_radio_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = "Cycle radio station",
                            tint = SunsetAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${station.frequency} · ${uiState.currentRadioSubtitle}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = MutedSand,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(260.dp)
                        )
                    }
                }
            }

            // Right-side Quick Actions: Map, Journal, Photo Mode, Pause
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudIconChip(
                    icon = Icons.Default.Map,
                    label = "Map",
                    tag = "hud_map_button",
                    onClick = onOpenMap
                )
                HudIconChip(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = "Journal",
                    tag = "hud_journal_button",
                    onClick = onOpenJournal
                )
                HudIconChip(
                    icon = Icons.Default.CameraAlt,
                    label = "Photo",
                    tag = "hud_photo_button",
                    onClick = onEnterPhotoMode
                )
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.80f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, WarmCream.copy(alpha = 0.14f), CircleShape)
                ) {
                    IconButton(
                        onClick = onOpenPause,
                        modifier = Modifier.testTag("hud_pause_button")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause game", tint = WarmCream)
                    }
                }
            }
        }

        // --- MAYA AI CO-DRIVER LIVE CAPTION / VOICE STATUS PILL ---
        val mayaVisible = uiState.mayaListening ||
            uiState.mayaThinking ||
            uiState.mayaSpeaking ||
            uiState.mayaLatestReply != null ||
            uiState.mayaError != null

        AnimatedVisibility(
            visible = mayaVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
        ) {
            val isErr = uiState.mayaError != null
            val badgeLabel = when {
                uiState.mayaListening -> "LISTENING TO ADRIAN"
                uiState.mayaThinking -> "MAYA · THINKING"
                uiState.mayaSpeaking -> "MAYA · CO-DRIVER"
                isErr -> "MAYA · VOICE STATUS"
                else -> "MAYA · CO-DRIVER"
            }
            val bodyText = when {
                uiState.mayaListening && uiState.mayaPartialTranscript.isNotBlank() ->
                    "“${uiState.mayaPartialTranscript}…”"
                uiState.mayaListening ->
                    "Hold the mic button and ask Maya anything about the road…"
                isErr -> uiState.mayaError.orEmpty()
                else -> uiState.mayaLatestReply.orEmpty()
            }
            Surface(
                color = if (isErr) Color(0xFF421E1D).copy(alpha = 0.92f) else DashboardCharcoal.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .border(
                        1.dp,
                        if (uiState.mayaListening || uiState.mayaSpeaking) SunsetAmber else WarmCream.copy(alpha = 0.18f),
                        RoundedCornerShape(16.dp)
                    )
                    .testTag("maya_caption_pill")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.mayaListening) Icons.Default.Mic else Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (isErr) WarmRoseAlert else SunsetAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isErr) WarmRoseAlert else SunsetAmber
                        )
                        Text(
                            text = bodyText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = WarmCream,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismissMayaBanner,
                        modifier = Modifier.size(34.dp).testTag("dismiss_maya_banner")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss Maya caption",
                            tint = MutedSand,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // --- FLOW-FRIENDLY OPTIONAL ROADSIDE EVENT PROMPT BANNER ---
        AnimatedVisibility(
            visible = uiState.pendingRoadsidePrompt != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            val evt = uiState.pendingRoadsidePrompt
            if (evt != null) {
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(1.dp, SunsetAmber.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = SunsetAmber)
                        Column {
                            Text(
                                text = evt.categoryLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = SunsetAmber
                            )
                            Text(
                                text = evt.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmCream
                            )
                        }
                        Button(
                            onClick = onEngagePendingEvent,
                            colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("pull_over_event_button")
                        ) {
                            Text("Pull Over")
                        }
                        TextButton(
                            onClick = onDismissPendingEvent,
                            modifier = Modifier.testTag("dismiss_event_button")
                        ) {
                            Text("Pass", color = MutedSand)
                        }
                    }
                }
            }
        }

        // --- PARKED ACTIONS BANNER (Enter RV Cabin / Step Outside) ---
        AnimatedVisibility(
            visible = uiState.isParked && uiState.pendingRoadsidePrompt == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Surface(
                color = DashboardCharcoal.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, PineSage.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpenInterior,
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("enter_rv_interior_button")
                    ) {
                        Icon(Icons.Default.RvHookup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RV Cabin")
                    }
                    Button(
                        onClick = onStepOutside,
                        colors = ButtonDefaults.buttonColors(containerColor = PineSage, contentColor = MidnightAsphalt),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("step_outside_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Explore On Foot")
                    }
                }
            }
        }

        // --- BOTTOM-LEFT: FIXED NATURAL STEERING + CAMERA/HEADLIGHT CONTROLS ---
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (uiState.controlScheme) {
                ControlScheme.WHEEL -> {
                    RotarySteeringWheel(
                        currentVisualSteer = uiState.steerVisual,
                        onSteerChanged = onSteerChanged
                    )
                }
                ControlScheme.BUTTONS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SteerHoldButton("◀", -1f, onSteerChanged, "steer_left_button")
                        SteerHoldButton("▶", 1f, onSteerChanged, "steer_right_button")
                    }
                }
                ControlScheme.TILT -> {
                    Surface(
                        color = DashboardCharcoal.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("TILT STEER", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                            Text(
                                text = "${(uiState.steerVisual * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmCream
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                SmallToggleChip(
                    icon = Icons.Default.Videocam,
                    label = if (uiState.cameraMode == CameraMode.COCKPIT) "Cockpit" else "3rd Cam",
                    active = uiState.cameraMode == CameraMode.COCKPIT,
                    tag = "toggle_camera_button",
                    onClick = onToggleCamera
                )
                SmallToggleChip(
                    icon = Icons.Default.Highlight,
                    label = if (uiState.headlightsOn) "Beams On" else "Beams",
                    active = uiState.headlightsOn,
                    tag = "toggle_headlights_button",
                    onClick = onToggleHeadlights
                )
            }
        }

        // --- RIGHT-SIDE MAYA HOLD-TO-TALK MIC + QUICK CHAT PILL ABOVE PEDALS ---
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HoldToTalkMicButton(
                isListening = uiState.mayaListening,
                isThinkingOrSpeaking = uiState.mayaThinking || uiState.mayaSpeaking,
                onPressStart = onMicPressStart,
                onPressRelease = onMicPressRelease
            )

            Surface(
                color = DashboardCharcoal.copy(alpha = 0.80f),
                shape = CircleShape,
                modifier = Modifier
                    .size(44.dp)
                    .border(1.dp, WarmCream.copy(alpha = 0.16f), CircleShape)
            ) {
                IconButton(
                    onClick = { showQuickAskDialog = !showQuickAskDialog },
                    modifier = Modifier.testTag("maya_text_ask_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "Type question to Maya",
                        tint = MutedSand,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // --- BOTTOM-RIGHT: TELEMETRY GAUGE + GEAR LEVER + BRAKE/GAS PEDALS ---
        Row(
            modifier = Modifier.align(Alignment.BottomEnd),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = DashboardCharcoal.copy(alpha = 0.82f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, WarmCream.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${uiState.speedMph}",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                            color = WarmCream
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "MPH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSand,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    MiniStatusBar("FUEL", uiState.fuelLevel / 100f, if (uiState.fuelLevel < 20f) WarmRoseAlert else SunsetAmber)
                    Spacer(modifier = Modifier.height(3.dp))
                    MiniStatusBar("RV", uiState.vehicleCondition / 100f, PineSage)
                    Spacer(modifier = Modifier.height(3.dp))
                    MiniStatusBar("TYRE", uiState.tyreCondition / 100f, if (uiState.tyreCondition < 45f) WarmRoseAlert else CoastalSlate)
                }
            }

            Surface(
                color = DashboardCharcoal.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, WarmCream.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GearMode.entries.forEach { gear ->
                        val selected = uiState.gear == gear
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) SunsetAmber else Color.Transparent)
                                .clickable { onGearSelected(gear) }
                                .testTag("gear_${gear.name.lowercase()}_button")
                        ) {
                            Text(
                                text = gear.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MidnightAsphalt else MutedSand
                            )
                        }
                    }
                }
            }

            TouchPedal(
                label = "BRAKE",
                accentColor = TerracottaRust,
                heightDp = 82,
                tag = "brake_pedal",
                onPressedChanged = onBrakeChanged
            )
            TouchPedal(
                label = "GAS",
                accentColor = PineSage,
                heightDp = 112,
                tag = "gas_pedal",
                onPressedChanged = onThrottleChanged
            )
        }

        // --- QUICK TEXT ASK MODAL FOR MAYA (Quiet Room / Keyboard Fallback) ---
        if (showQuickAskDialog) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightAsphalt.copy(alpha = 0.55f))
                    .clickable { showQuickAskDialog = false }
            ) {
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .border(1.dp, SunsetAmber.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Ask Maya (AI Co-Driver)", style = MaterialTheme.typography.titleMedium, color = SunsetAmber)
                            IconButton(onClick = { showQuickAskDialog = false }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "Close ask Maya", tint = WarmCream)
                            }
                        }

                        // One-tap road-trip conversation prompts
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("What's ahead?", "How's our fuel?", "Tell me about Dad").forEach { chip ->
                                Surface(
                                    color = MidnightAsphalt.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .border(1.dp, WarmCream.copy(alpha = 0.2f), RoundedCornerShape(50))
                                        .clickable {
                                            showQuickAskDialog = false
                                            onAskMayaText(chip)
                                        }
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmCream,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = typedQuestion,
                                onValueChange = { if (it.length <= 160) typedQuestion = it },
                                placeholder = { Text("Ask Maya anything…") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("maya_text_input")
                            )
                            Button(
                                onClick = {
                                    val q = typedQuestion.trim()
                                    if (q.isNotEmpty()) {
                                        typedQuestion = ""
                                        showQuickAskDialog = false
                                        onAskMayaText(q)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("maya_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send to Maya")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldToTalkMicButton(
    isListening: Boolean,
    isThinkingOrSpeaking: Boolean,
    onPressStart: () -> Unit,
    onPressRelease: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "micScale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .scale(if (isListening) pulseScale else 1f)
                .clip(CircleShape)
                .background(
                    when {
                        isListening -> SunsetAmber
                        isThinkingOrSpeaking -> PineSage.copy(alpha = 0.88f)
                        else -> DashboardCharcoal.copy(alpha = 0.86f)
                    }
                )
                .border(
                    width = 2.dp,
                    color = if (isListening) WarmCream else SunsetAmber.copy(alpha = 0.78f),
                    shape = CircleShape
                )
                .testTag("maya_hold_mic_button")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        onPressStart()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                onPressRelease()
                                break
                            }
                            change.consume()
                        }
                    }
                }
        ) {
            Icon(
                imageVector = if (isThinkingOrSpeaking && !isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                contentDescription = "Hold to talk to Maya",
                tint = if (isListening || isThinkingOrSpeaking) MidnightAsphalt else SunsetAmber,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = if (isListening) "TALKING" else "HOLD MIC",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
            color = if (isListening) SunsetAmber else WarmCream.copy(alpha = 0.82f)
        )
    }
}

@Composable
private fun RotarySteeringWheel(
    currentVisualSteer: Float,
    onSteerChanged: (Float) -> Unit
) {
    var localAngle by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    // Clockwise (+1) visually rotates wheel right AND turns RV right!
    val displayDegrees = (if (isDragging) localAngle else currentVisualSteer) * 120f

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(148.dp)
            .testTag("rotary_steering_wheel")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var lastX = down.position.x
                    var lastAngle = atan2(down.position.y - cy, down.position.x - cx)
                    var accumRad = localAngle * 1.45f

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            isDragging = false
                            localAngle = 0f
                            onSteerChanged(0f)
                            break
                        }
                        val dxCenter = change.position.x - cx
                        val dyCenter = change.position.y - cy
                        val radiusFromCenter = sqrt(dxCenter * dxCenter + dyCenter * dyCenter)

                        // Guard against erratic 180-deg atan2 flips near hub center
                        val delta = if (radiusFromCenter > 16f) {
                            val curAngle = atan2(dyCenter, dxCenter)
                            var d = curAngle - lastAngle
                            if (d > PI) d -= (2 * PI).toFloat()
                            if (d < -PI) d += (2 * PI).toFloat()
                            lastAngle = curAngle
                            d.coerceIn(-0.45f, 0.45f)
                        } else {
                            // Smooth horizontal steering fallback near center hub
                            val d = ((change.position.x - lastX) / (size.width * 0.35f)).coerceIn(-0.35f, 0.35f)
                            lastAngle = atan2(dyCenter, dxCenter)
                            d
                        }
                        lastX = change.position.x

                        accumRad = (accumRad + delta).coerceIn(-1.45f, 1.45f)
                        val norm = (accumRad / 1.45f).coerceIn(-1f, 1f)
                        localAngle = norm
                        onSteerChanged(norm)
                        change.consume()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.43f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = DashboardCharcoal.copy(alpha = 0.65f),
                radius = radius + 8f,
                center = center
            )

            rotate(degrees = displayDegrees, pivot = center) {
                drawCircle(
                    color = Color(0xFF4A3525),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 16f)
                )
                drawCircle(
                    color = SunsetAmber.copy(alpha = 0.72f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 3f)
                )
                drawLine(
                    color = SunsetAmber,
                    start = Offset(center.x, center.y - radius - 7f),
                    end = Offset(center.x, center.y - radius + 7f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = WarmCream.copy(alpha = 0.55f),
                    start = Offset(center.x - radius + 10f, center.y),
                    end = Offset(center.x + radius - 10f, center.y),
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = WarmCream.copy(alpha = 0.55f),
                    start = center,
                    end = Offset(center.x, center.y + radius - 10f),
                    strokeWidth = 8f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = DashboardCharcoal,
                    radius = 19f,
                    center = center
                )
                drawCircle(
                    color = SunsetAmber.copy(alpha = 0.7f),
                    radius = 19f,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
            }
        }
    }
}

@Composable
private fun SteerHoldButton(
    symbol: String,
    value: Float,
    onSteerChanged: (Float) -> Unit,
    tag: String
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(66.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) SunsetAmber.copy(alpha = 0.85f) else DashboardCharcoal.copy(alpha = 0.78f))
            .border(1.dp, WarmCream.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .testTag(tag)
            .pointerInput(value) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onSteerChanged(value)
                    while (true) {
                        val evt = awaitPointerEvent()
                        val ch = evt.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            pressed = false
                            onSteerChanged(0f)
                            break
                        }
                        ch.consume()
                    }
                }
            }
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.headlineMedium,
            color = if (pressed) MidnightAsphalt else WarmCream
        )
    }
}

@Composable
private fun TouchPedal(
    label: String,
    accentColor: Color,
    heightDp: Int,
    tag: String,
    onPressedChanged: (Float) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(64.dp)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) accentColor.copy(alpha = 0.88f)
                else DashboardCharcoal.copy(alpha = 0.80f)
            )
            .border(
                width = 1.5.dp,
                color = if (pressed) WarmCream else accentColor.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChanged(1f)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            pressed = false
                            onPressedChanged(0f)
                            break
                        }
                        change.consume()
                    }
                }
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(2.5.dp)
                        .background(
                            if (pressed) MidnightAsphalt.copy(alpha = 0.7f) else WarmCream.copy(alpha = 0.35f),
                            RoundedCornerShape(2.dp)
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (pressed) MidnightAsphalt else WarmCream
            )
        }
    }
}

@Composable
private fun MiniStatusBar(label: String, progress: Float, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MutedSand,
            modifier = Modifier.width(28.dp)
        )
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(WarmCream.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(5.dp)
                    .background(color, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun HudIconChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = DashboardCharcoal.copy(alpha = 0.80f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, WarmCream.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = SunsetAmber, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = WarmCream)
        }
    }
}

@Composable
private fun SmallToggleChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) SunsetAmber.copy(alpha = 0.90f) else DashboardCharcoal.copy(alpha = 0.78f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(44.dp)
            .border(1.dp, WarmCream.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) MidnightAsphalt else WarmCream,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) MidnightAsphalt else WarmCream
            )
        }
    }
}
