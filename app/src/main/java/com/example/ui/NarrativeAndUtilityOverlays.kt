package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.data.BiomeRegion
import com.example.data.ControlScheme
import com.example.data.GraphicsQuality
import com.example.data.JourneyPostcard
import com.example.data.PhotoFilterStyle
import com.example.engine.RoadSpline
import com.example.narrative.EventChoice
import com.example.narrative.JournalEntry
import com.example.narrative.NarrativeCatalog
import com.example.narrative.RoadsideEvent
import com.example.ui.theme.DashboardCharcoal
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.MutedSand
import com.example.ui.theme.ParchmentEdge
import com.example.ui.theme.ParchmentPaper
import com.example.ui.theme.PineSage
import com.example.ui.theme.SepiaInk
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.WarmCream
import com.example.viewmodel.GameUiState

/**
 * Cinematic 2.35:1 letterbox chapter cutscene for Dad's Diary moments.
 * Reveals the live sweeping 3D OpenGL camera orbiting Adrian's RV & vista behind translucent framing.
 */
@Composable
fun ChapterCutsceneOverlay(
    entry: JournalEntry,
    onContinue: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top cinematic letterbox bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.90f))
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAD'S DIARY  ·  CHAPTER ${entry.chapterNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SunsetAmber
                )
                Text(
                    text = "${entry.locationLabel}  ·  ${entry.fatherDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSand
                )
            }
        }

        // Bottom cinematic letterbox & warm parchment diary excerpt
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.84f),
                            Color.Black.copy(alpha = 0.96f)
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = WarmCream
                    )
                    Text(
                        text = "“${entry.fatherExcerpt}”",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = ParchmentPaper
                    )
                    Text(
                        text = "Adrian: ${entry.adrianReflection}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSand
                    )
                }

                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cutscene_continue_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Continue Road Trip")
                }
            }
        }
    }
}

@Composable
fun RoadsideEventOverlay(
    event: RoadsideEvent,
    onSelectChoice: (EventChoice) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Surface(
            color = DashboardCharcoal.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 580.dp)
                .border(1.5.dp, SunsetAmber.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = event.categoryLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = SunsetAmber
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = WarmCream
                )
                Text(
                    text = event.promptText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = WarmCream.copy(alpha = 0.92f)
                )
                Text(
                    text = event.atmosphericNote,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = MutedSand
                )
                Spacer(modifier = Modifier.height(6.dp))

                event.choices.forEachIndexed { idx, choice ->
                    Button(
                        onClick = { onSelectChoice(choice) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (idx == 0) SunsetAmber else DashboardCharcoal,
                            contentColor = if (idx == 0) MidnightAsphalt else WarmCream
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(
                                width = if (idx == 0) 0.dp else 1.dp,
                                color = WarmCream.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .testTag("event_choice_$idx")
                    ) {
                        Text(choice.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun EventOutcomeOverlay(
    outcomeText: String,
    onContinue: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Surface(
            color = ParchmentPaper,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .border(2.dp, ParchmentEdge, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ON THE ROAD",
                    style = MaterialTheme.typography.labelSmall,
                    color = SepiaInk.copy(alpha = 0.65f)
                )
                Text(
                    text = outcomeText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SepiaInk
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = SepiaInk, contentColor = ParchmentPaper),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.End)
                        .height(48.dp)
                        .testTag("event_outcome_continue_button")
                ) {
                    Text("Back to the Road")
                }
            }
        }
    }
}

@Composable
fun RouteMapOverlay(
    uiState: GameUiState,
    onTravelToBiome: (BiomeRegion) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Surface(
            color = DashboardCharcoal.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, WarmCream.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "ROAD ATLAS · ${RoadSpline.TOTAL_MILES.toInt()} MILES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SunsetAmber
                        )
                        Text("Father's Unfinished Route", style = MaterialTheme.typography.headlineMedium, color = WarmCream)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_map_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close map", tint = WarmCream)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1B242F))
                        .border(1.dp, WarmCream.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(0f, h * 0.65f)
                            cubicTo(w * 0.22f, h * 0.15f, w * 0.42f, h * 0.85f, w * 0.62f, h * 0.35f)
                            cubicTo(w * 0.78f, h * 0.05f, w * 0.88f, h * 0.75f, w, h * 0.45f)
                        }
                        drawPath(path, color = WarmCream.copy(alpha = 0.22f), style = Stroke(width = 8f, cap = StrokeCap.Round))

                        val progressFrac = (uiState.routeMiles / RoadSpline.TOTAL_MILES).coerceIn(0f, 1f)
                        val rvX = w * progressFrac
                        val rvY = h * (0.50f - 0.18f * kotlin.math.sin(progressFrac * Math.PI * 2.5).toFloat())

                        BiomeRegion.entries.forEach { biome ->
                            val f = biome.startMile / RoadSpline.TOTAL_MILES
                            val bx = w * f
                            val by = h * (0.50f - 0.18f * kotlin.math.sin(f * Math.PI * 2.5).toFloat())
                            drawCircle(color = PineSage, radius = 7f, center = Offset(bx, by))
                        }

                        drawCircle(color = SunsetAmber.copy(alpha = 0.35f), radius = 16f, center = Offset(rvX, rvY))
                        drawCircle(color = SunsetAmber, radius = 8f, center = Offset(rvX, rvY))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(BiomeRegion.entries) { biome ->
                        val isCurrent = uiState.currentBiome == biome
                        val pois = NarrativeCatalog.pointsOfInterest.filter { it.biome == biome }
                        Surface(
                            color = if (isCurrent) SunsetAmber.copy(alpha = 0.16f) else MidnightAsphalt.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .width(236.dp)
                                .fillMaxHeight()
                                .border(
                                    1.dp,
                                    if (isCurrent) SunsetAmber else WarmCream.copy(alpha = 0.12f),
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp).fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "MILES ${biome.startMile.toInt()}–${biome.endMile.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SunsetAmber
                                    )
                                    Text(biome.displayName, style = MaterialTheme.typography.titleLarge, color = WarmCream)
                                    Text(biome.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSand)
                                    if (pois.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        pois.forEach { poi ->
                                            Text(
                                                text = "• ${poi.name} (Mi ${"%.1f".format(poi.mile)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PineSage
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onTravelToBiome(biome) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("map_travel_${biome.name.lowercase()}")
                                ) {
                                    Text(
                                        text = if (isCurrent) "Current Region" else "Drive Here",
                                        color = if (isCurrent) SunsetAmber else WarmCream
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JournalOverlay(
    uiState: GameUiState,
    postcards: List<JourneyPostcard>,
    onReplayCutscene: (JournalEntry) -> Unit,
    onDeletePostcard: (String) -> Unit,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Surface(
            color = ParchmentPaper,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxSize()
                .border(2.dp, ParchmentEdge, RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Father's Road Journal", style = MaterialTheme.typography.headlineMedium, color = SepiaInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        listOf(
                            "Chapters (${uiState.discoveredJournalIds.size}/${NarrativeCatalog.journalEntries.size})",
                            "Keepsakes (${uiState.collectedKeepsakes.size})",
                            "Postcards (${postcards.size})"
                        ).forEachIndexed { idx, label ->
                            FilterChip(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SepiaInk,
                                    selectedLabelColor = ParchmentPaper,
                                    labelColor = SepiaInk
                                ),
                                modifier = Modifier.testTag("journal_tab_$idx")
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_journal_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close journal", tint = SepiaInk)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedTab) {
                    0 -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(NarrativeCatalog.journalEntries) { entry ->
                                val unlocked = entry.id in uiState.discoveredJournalIds
                                Surface(
                                    color = if (unlocked) Color(0xFFFAF4E8) else ParchmentEdge.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, SepiaInk.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (unlocked) "Chapter ${entry.chapterNumber} · ${entry.title}" else "Chapter ${entry.chapterNumber} · Undiscovered Page",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = SepiaInk
                                                )
                                                Text(
                                                    text = entry.locationLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SepiaInk.copy(alpha = 0.6f)
                                                )
                                            }
                                            if (unlocked) {
                                                OutlinedButton(
                                                    onClick = { onReplayCutscene(entry) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .height(40.dp)
                                                        .testTag("replay_cutscene_${entry.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Default.Movie,
                                                        contentDescription = null,
                                                        tint = SepiaInk,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Play Cutscene", color = SepiaInk)
                                                }
                                            }
                                        }
                                        if (unlocked) {
                                            Text(
                                                text = "Dad (${entry.fatherDate}): “${entry.fatherExcerpt}”",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                                color = SepiaInk
                                            )
                                            Text(
                                                text = "Adrian: ${entry.adrianReflection}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SepiaInk.copy(alpha = 0.8f)
                                            )
                                        } else {
                                            Text(
                                                text = "Drive past mile ${entry.triggerMile.toInt()} or stop at overlooks in this region to unlock this chapter cutscene.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SepiaInk.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val itemsFound = NarrativeCatalog.keepsakes.filter { it.id in uiState.collectedKeepsakes }
                            items(itemsFound) { item ->
                                Surface(
                                    color = Color(0xFFFAF4E8),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, SepiaInk.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleLarge, color = SepiaInk)
                                        Text(item.origin, style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = SepiaInk.copy(alpha = 0.85f))
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (postcards.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = SepiaInk.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                                    Text("No postcards yet. Open Photo Mode along the highway to capture a memory.", style = MaterialTheme.typography.bodyMedium, color = SepiaInk.copy(alpha = 0.7f))
                                }
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(postcards, key = { it.id }) { card ->
                                    Surface(
                                        color = Color(0xFFFAF4E8),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, SepiaInk.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(card.title, style = MaterialTheme.typography.titleLarge, color = SepiaInk)
                                                Text(
                                                    text = "${BiomeRegion.fromRaw(card.biomeId).displayName} · Mile ${"%.1f".format(card.mileMarker)} · ${card.timeOfDayLabel} · ${card.weatherLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SunsetAmber
                                                )
                                                if (card.caption.isNotBlank()) {
                                                    Text(card.caption, style = MaterialTheme.typography.bodyMedium, color = SepiaInk.copy(alpha = 0.82f))
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeletePostcard(card.id) },
                                                modifier = Modifier.testTag("delete_postcard_${card.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete postcard", tint = SepiaInk.copy(alpha = 0.65f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoModeHud(
    uiState: GameUiState,
    onOrbit: (Float, Float, Float) -> Unit,
    onSelectFilter: (PhotoFilterStyle) -> Unit,
    onCapture: (String, String) -> Unit,
    onOpenAlbum: () -> Unit,
    onExit: () -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var hideChrome by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    onOrbit(dragAmount.x, dragAmount.y, 0f)
                    change.consume()
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        if (!hideChrome) {
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DashboardCharcoal.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "PHOTO MODE · Drag to orbit camera · ${uiState.currentBiome.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmCream,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { hideChrome = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("photo_hide_hud_button")
                    ) {
                        Text("Clean View", color = WarmCream)
                    }
                    OutlinedButton(
                        onClick = onOpenAlbum,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("photo_album_button")
                    ) {
                        Text("Album", color = SunsetAmber)
                    }
                    IconButton(onClick = onExit, modifier = Modifier.testTag("photo_exit_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Exit photo mode", tint = WarmCream)
                    }
                }
            }

            Surface(
                color = DashboardCharcoal.copy(alpha = 0.86f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .border(1.dp, WarmCream.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PhotoFilterStyle.entries.forEach { style ->
                            FilterChip(
                                selected = uiState.photoFilter == style,
                                onClick = { onSelectFilter(style) },
                                label = { Text(style.label) },
                                modifier = Modifier.testTag("photo_filter_${style.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 120) caption = it },
                        placeholder = { Text("Add a postcard note…", style = MaterialTheme.typography.bodyMedium) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("photo_caption_input")
                    )

                    Button(
                        onClick = {
                            onCapture(
                                "${uiState.currentBiome.displayName} · Day ${uiState.dayNumber}",
                                caption
                            )
                            caption = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("capture_postcard_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Capture postcard")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Postcard")
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = { hideChrome = false },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("photo_show_hud_button")
            ) {
                Text("Show Controls", color = WarmCream)
            }
        }
    }
}

@Composable
fun SettingsOverlay(
    uiState: GameUiState,
    onQualityChange: (GraphicsQuality) -> Unit,
    onControlSchemeChange: (ControlScheme) -> Unit,
    onMasterVolChange: (Float) -> Unit,
    onMusicVolChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onExportZipToDevice: () -> Unit,
    onShareZipArchive: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(18.dp)
    ) {
        Surface(
            color = DashboardCharcoal.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 620.dp)
                .border(1.dp, WarmCream.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Settings, Performance & Export", style = MaterialTheme.typography.headlineMedium, color = WarmCream)
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close settings", tint = WarmCream)
                    }
                }

                Text("Graphics Quality (Textures, Draw Distance & Battery)", style = MaterialTheme.typography.titleMedium, color = SunsetAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChip(
                            selected = uiState.graphicsQuality == q,
                            onClick = { onQualityChange(q) },
                            label = { Text(q.label) },
                            modifier = Modifier.testTag("quality_${q.name.lowercase()}")
                        )
                    }
                }

                Text("Steering Controls", style = MaterialTheme.typography.titleMedium, color = SunsetAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ControlScheme.entries.forEach { scheme ->
                        FilterChip(
                            selected = uiState.controlScheme == scheme,
                            onClick = { onControlSchemeChange(scheme) },
                            label = { Text(scheme.label) },
                            modifier = Modifier.testTag("control_${scheme.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Engine, Weather & Master Volume", style = MaterialTheme.typography.bodyMedium, color = WarmCream)
                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("mute_audio_button")) {
                        Icon(
                            imageVector = if (uiState.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = "Toggle mute",
                            tint = SunsetAmber
                        )
                    }
                }
                Slider(
                    value = uiState.masterVolume,
                    onValueChange = onMasterVolChange,
                    colors = SliderDefaults.colors(thumbColor = SunsetAmber, activeTrackColor = SunsetAmber)
                )

                Text("FM Radio & Acoustic Volume", style = MaterialTheme.typography.bodyMedium, color = WarmCream)
                Slider(
                    value = uiState.musicVolume,
                    onValueChange = onMusicVolChange,
                    colors = SliderDefaults.colors(thumbColor = PineSage, activeTrackColor = PineSage)
                )

                HorizontalDivider(color = WarmCream.copy(alpha = 0.14f))

                Text("Android Testing & Journey Export (.zip)", style = MaterialTheme.typography.titleMedium, color = SunsetAmber)
                Text(
                    text = "Generate a verified compressed .zip containing your 120-mile save JSON, device/GL diagnostics, Dad's Diary entries, Maya chat log, and postcards.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSand
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onExportZipToDevice,
                        enabled = !uiState.isExportingZip,
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("export_zip_save_button")
                    ) {
                        if (uiState.isExportingZip) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MidnightAsphalt
                            )
                        } else {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save .ZIP Archive")
                    }

                    OutlinedButton(
                        onClick = onShareZipArchive,
                        enabled = !uiState.isExportingZip,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("export_zip_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = PineSage, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share .ZIP", color = WarmCream)
                    }
                }

                if (uiState.lastExportSummary != null) {
                    Text(
                        text = uiState.lastExportSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = PineSage
                    )
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    uiState: GameUiState,
    onResume: () -> Unit,
    onSaveNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Surface(
            color = DashboardCharcoal.copy(alpha = 0.96f),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .border(1.dp, WarmCream.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PAUSED", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                Text(uiState.currentBiome.displayName, style = MaterialTheme.typography.headlineMedium, color = WarmCream)
                Text(
                    text = "Day ${uiState.dayNumber} · Mile ${"%.1f".format(uiState.routeMiles)} / ${RoadSpline.TOTAL_MILES.toInt()} · ${uiState.formattedClock}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSand
                )
                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = MidnightAsphalt),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume Drive")
                }

                OutlinedButton(
                    onClick = onSaveNow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_save_button")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = PineSage)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (uiState.isSavingToCloud) "Saving…" else "Save Journey to Cloud", color = WarmCream)
                }

                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = MutedSand)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Settings & ZIP Export", color = WarmCream)
                }

                OutlinedButton(
                    onClick = onReturnToTitle,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_title_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = MutedSand)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Title Screen", color = MutedSand)
                }
            }
        }
    }
}

@Composable
fun EpilogueOverlay(
    uiState: GameUiState,
    onKeepExploring: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
    ) {
        Surface(
            color = ParchmentPaper,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .border(2.dp, ParchmentEdge, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("THE LAST MILE · 120 MILES COMPLETE", style = MaterialTheme.typography.labelSmall, color = SunsetAmber)
                Text("Homeward Hollow", style = MaterialTheme.typography.displaySmall, color = SepiaInk)
                Text(
                    text = "You pull the old camper onto the gravel lane as warm porch lights flicker on ahead. Beside you, Maya smiles quietly. Inside the glovebox, your father's road journal finally has its closing pages—filled with pine mist, coastal rain, desert quiet, and your own handwriting.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SepiaInk
                )
                Text(
                    text = "Days on the road: ${uiState.dayNumber} · Journal chapters: ${uiState.discoveredJournalIds.size}/${NarrativeCatalog.journalEntries.size} · Keepsakes: ${uiState.collectedKeepsakes.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SepiaInk.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onKeepExploring,
                        colors = ButtonDefaults.buttonColors(containerColor = SepiaInk, contentColor = ParchmentPaper),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("epilogue_explore_button")
                    ) {
                        Text("Keep Exploring")
                    }
                    OutlinedButton(
                        onClick = onReturnToTitle,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("epilogue_title_button")
                    ) {
                        Text("Return to Title", color = SepiaInk)
                    }
                }
            }
        }
    }
}
