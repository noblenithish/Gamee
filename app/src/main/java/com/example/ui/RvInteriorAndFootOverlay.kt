package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.narrative.NarrativeCatalog
import com.example.ui.theme.CabinWalnut
import com.example.ui.theme.DashboardCharcoal
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.MutedSand
import com.example.ui.theme.PineSage
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.WarmAmberGlow
import com.example.ui.theme.WarmCream
import com.example.viewmodel.GameUiState
import kotlin.math.sqrt

@Composable
fun RvInteriorOverlay(
    uiState: GameUiState,
    onReturnToDriverSeat: () -> Unit,
    onCycleRadio: () -> Unit,
    onSleepInBed: () -> Unit,
    onUseKitchen: () -> Unit,
    onRepairFromStorage: () -> Unit,
    onToggleInteriorLights: () -> Unit,
    onStepOutside: () -> Unit,
    onLookOutWindow: () -> Unit,
    onToggleCampfire: () -> Unit
) {
    val station = NarrativeCatalog.radioStations.getOrElse(uiState.radioStationIndex) {
        NarrativeCatalog.radioStations[0]
    }
    val glowAlpha = if (uiState.interiorLightsOn) 0.24f else 0.04f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Surface(
            color = CabinWalnut.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.5.dp,
                    color = if (uiState.interiorLightsOn) WarmAmberGlow.copy(alpha = 0.55f) else WarmCream.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Cabin Window & Atmosphere Column
                Box(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_journal_banner_1796975537580),
                        contentDescription = "Inside Adrian's camper RV looking out the window",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        SunsetAmber.copy(alpha = glowAlpha),
                                        MidnightAsphalt.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CAMPER CABIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunsetAmber
                            )
                            Text(
                                text = "Adrian's Rolling Home",
                                style = MaterialTheme.typography.headlineMedium,
                                color = WarmCream
                            )
                            Text(
                                text = "${uiState.currentBiome.displayName} · ${uiState.formattedClock} · Day ${uiState.dayNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSand
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.cabinActionNote != null) {
                                Surface(
                                    color = DashboardCharcoal.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.border(1.dp, SunsetAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                ) {
                                    Text(
                                        text = uiState.cabinActionNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarmCream,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CabinStatPill("CALM", "${uiState.adrianCalm.toInt()}%")
                                CabinStatPill("FUEL", "${uiState.fuelLevel.toInt()}%")
                                CabinStatPill("RV", "${uiState.vehicleCondition.toInt()}%")
                            }

                            Button(
                                onClick = onToggleCampfire,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.isCampingActive) PineSage else DashboardCharcoal,
                                    contentColor = if (uiState.isCampingActive) MidnightAsphalt else WarmCream
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("cabin_campfire_button")
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.isCampingActive) "Campfire Lit Outside" else "Pitch Campfire Outside")
                            }
                        }
                    }
                }

                // Right Interactive 8-Station Grid
                Column(
                    modifier = Modifier
                        .weight(0.62f)
                        .fillMaxHeight()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Interact With Your RV",
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmCream
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            CabinStationCard(
                                icon = Icons.Default.DirectionsCar,
                                title = "Steering & Dashboard",
                                subtitle = "Return to driver's seat",
                                highlighted = true,
                                tag = "cabin_dashboard_button",
                                onClick = onReturnToDriverSeat
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Radio,
                                title = "Cabin Radio (${station.frequency})",
                                subtitle = station.name,
                                tag = "cabin_radio_button",
                                onClick = onCycleRadio
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Bedtime,
                                title = "Bunk Bed",
                                subtitle = "Sleep till dawn & cloud save",
                                tag = "cabin_bed_button",
                                onClick = onSleepInBed
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Coffee,
                                title = "Propane Kitchen",
                                subtitle = "Brew coffee & restore calm",
                                tag = "cabin_kitchen_button",
                                onClick = onUseKitchen
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Build,
                                title = "Storage & Tool Chest",
                                subtitle = "Repair RV, tyres & keepsakes (${uiState.collectedKeepsakes.size})",
                                tag = "cabin_storage_button",
                                onClick = onRepairFromStorage
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Lightbulb,
                                title = "Interior Lights",
                                subtitle = if (uiState.interiorLightsOn) "Warm amber ON" else "Dimmed OFF",
                                highlighted = uiState.interiorLightsOn,
                                tag = "cabin_lights_button",
                                onClick = onToggleInteriorLights
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.DoorFront,
                                title = "Camper Door",
                                subtitle = "Step outside & explore area",
                                tag = "cabin_door_button",
                                onClick = onStepOutside
                            )
                        }
                        item {
                            CabinStationCard(
                                icon = Icons.Default.Window,
                                title = "Side Windows",
                                subtitle = "Watch ${uiState.weather.displayName.lowercase()} outside",
                                tag = "cabin_window_button",
                                onClick = onLookOutWindow
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CabinStatPill(label: String, value: String) {
    Surface(
        color = DashboardCharcoal.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSand)
            Text(value, style = MaterialTheme.typography.labelMedium, color = SunsetAmber)
        }
    }
}

@Composable
private fun CabinStationCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean = false,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) SunsetAmber.copy(alpha = 0.18f) else DashboardCharcoal.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (highlighted) SunsetAmber.copy(alpha = 0.65f) else WarmCream.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SunsetAmber.copy(alpha = 0.18f))
            ) {
                Icon(icon, contentDescription = title, tint = SunsetAmber, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = WarmCream, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSand, maxLines = 1)
            }
        }
    }
}

@Composable
fun OnFootExplorationHud(
    uiState: GameUiState,
    onMoveChanged: (Float, Float) -> Unit,
    onLookDelta: (Float, Float) -> Unit,
    onInspectArea: () -> Unit,
    onReturnToRv: () -> Unit,
    onOpenInterior: () -> Unit,
    onEnterPhotoMode: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    // Right half of screen rotates 1st-person look camera
                    if (change.position.x > size.width * 0.36f) {
                        onLookDelta(dragAmount.x, dragAmount.y)
                        change.consume()
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Top Exploration Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = DashboardCharcoal.copy(alpha = 0.80f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.border(1.dp, PineSage.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = PineSage)
                    Column {
                        Text("EXPLORING ON FOOT", style = MaterialTheme.typography.labelSmall, color = PineSage)
                        Text(
                            text = uiState.nearbyPoi?.name ?: uiState.currentBiome.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmCream
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEnterPhotoMode,
                    colors = ButtonDefaults.buttonColors(containerColor = DashboardCharcoal.copy(alpha = 0.85f), contentColor = WarmCream),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("foot_photo_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Photo mode", tint = SunsetAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Photo")
                }

                Button(
                    onClick = onOpenInterior,
                    colors = ButtonDefaults.buttonColors(containerColor = DashboardCharcoal.copy(alpha = 0.85f), contentColor = WarmCream),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("foot_cabin_button")
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = "Enter RV Cabin", tint = SunsetAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RV Cabin")
                }

                Button(
                    onClick = onReturnToRv,
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("return_to_rv_button")
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = "Drive RV", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Drive RV")
                }
            }
        }

        // Bottom-left Virtual Walk Stick
        VirtualWalkPad(
            onMoveChanged = onMoveChanged,
            modifier = Modifier.align(Alignment.BottomStart)
        )

        // Bottom-right Inspect & Look Hint
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Drag right side to look around",
                style = MaterialTheme.typography.labelSmall,
                color = WarmCream.copy(alpha = 0.72f)
            )
            Button(
                onClick = onInspectArea,
                colors = ButtonDefaults.buttonColors(containerColor = PineSage, contentColor = MidnightAsphalt),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("inspect_area_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.nearbyPoi != null) "Inspect ${uiState.nearbyPoi.kind.label}" else "Observe Surroundings",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun VirtualWalkPad(
    onMoveChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(134.dp)
            .testTag("walk_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.width * 0.36f
                    while (true) {
                        val evt = awaitPointerEvent()
                        val ch = evt.changes.firstOrNull { it.id == down.id }
                        if (ch == null || !ch.pressed) {
                            knobOffset = Offset.Zero
                            onMoveChanged(0f, 0f)
                            break
                        }
                        val dx = ch.position.x - cx
                        val dy = ch.position.y - cy
                        val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                        val clamped = dist.coerceAtMost(maxR)
                        val nx = (dx / dist) * (clamped / maxR)
                        val ny = (dy / dist) * (clamped / maxR)
                        knobOffset = Offset(nx * maxR, ny * maxR)
                        // Screen up (-ny) moves forward (+Y in walk engine)
                        onMoveChanged(nx, -ny)
                        ch.consume()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = DashboardCharcoal.copy(alpha = 0.65f),
                radius = size.minDimension * 0.45f,
                center = center
            )
            drawCircle(
                color = WarmCream.copy(alpha = 0.25f),
                radius = size.minDimension * 0.45f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )
            drawCircle(
                color = SunsetAmber.copy(alpha = 0.90f),
                radius = 24f,
                center = center + knobOffset
            )
        }
    }
}
