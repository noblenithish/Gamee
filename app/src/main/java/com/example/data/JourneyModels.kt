package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BiomeRegion(
    val displayName: String,
    val subtitle: String,
    val startMile: Float,
    val endMile: Float,
    val gripMultiplier: Float,
    val elevationScale: Float
) {
    PINEWOOD_VALLEY(
        displayName = "Pinewood Valley",
        subtitle = "Dense evergreen canopy & lakeside camp",
        startMile = 0f,
        endMile = 24f,
        gripMultiplier = 1.0f,
        elevationScale = 0.65f
    ),
    SUNCREST_PASS(
        displayName = "Suncrest Pass",
        subtitle = "Winding alpine ridge & scenic overlook",
        startMile = 24f,
        endMile = 48f,
        gripMultiplier = 0.88f,
        elevationScale = 1.55f
    ),
    AMBER_COAST(
        displayName = "Amber Coast Highway",
        subtitle = "Cliffside ocean road & drifting mist",
        startMile = 48f,
        endMile = 72f,
        gripMultiplier = 0.90f,
        elevationScale = 0.78f
    ),
    RED_MESA(
        displayName = "Red Mesa Flats",
        subtitle = "Quiet desert expanse & red canyon arches",
        startMile = 72f,
        endMile = 96f,
        gripMultiplier = 0.94f,
        elevationScale = 0.48f
    ),
    HOMEWARD_HOLLOW(
        displayName = "Homeward Hollow",
        subtitle = "Countryside lanes & the road back home",
        startMile = 96f,
        endMile = 120f,
        gripMultiplier = 1.0f,
        elevationScale = 0.58f
    );

    companion object {
        fun fromMile(mile: Float): BiomeRegion {
            return entries.firstOrNull { mile < it.endMile } ?: HOMEWARD_HOLLOW
        }

        fun fromRaw(raw: String?): BiomeRegion {
            return entries.firstOrNull { it.name == raw } ?: PINEWOOD_VALLEY
        }
    }
}

enum class WeatherType(
    val displayName: String,
    val rainIntensity: Float,
    val fogDensity: Float,
    val gripPenalty: Float
) {
    CLEAR("Clear Skies", 0f, 0.0068f, 1.0f),
    MISTY("Valley Mist", 0f, 0.0155f, 0.96f),
    OVERCAST("Overcast", 0.05f, 0.0115f, 0.95f),
    RAIN("Steady Rain", 0.68f, 0.0175f, 0.80f),
    STORM("Mountain Storm", 1.0f, 0.023f, 0.70f);

    companion object {
        fun fromRaw(raw: String?): WeatherType {
            return entries.firstOrNull { it.name == raw } ?: CLEAR
        }
    }
}

enum class GearMode(val label: String) {
    DRIVE("D"),
    REVERSE("R"),
    PARK("P")
}

enum class CameraMode(val label: String) {
    CHASE("3rd Person"),
    COCKPIT("Cockpit"),
    ON_FOOT("On Foot"),
    PHOTO("Photo"),
    CUTSCENE("Cutscene")
}

enum class GraphicsQuality(
    val label: String,
    val drawDistanceSegments: Int,
    val propDensity: Int,
    val rainCount: Int,
    val targetFrameMs: Long
) {
    LOW("Battery Saver", 52, 1, 70, 33L),
    MEDIUM("Balanced", 76, 2, 150, 20L),
    HIGH("Cinematic", 104, 3, 260, 16L);

    companion object {
        fun fromRaw(raw: String?): GraphicsQuality {
            return entries.firstOrNull { it.name == raw } ?: MEDIUM
        }
    }
}

enum class ControlScheme(val label: String) {
    WHEEL("Steering Wheel"),
    BUTTONS("Steer Buttons"),
    TILT("Tilt Steer");

    companion object {
        fun fromRaw(raw: String?): ControlScheme {
            return entries.firstOrNull { it.name == raw } ?: WHEEL
        }
    }
}

enum class PhotoFilterStyle(val label: String) {
    NATURAL("Natural"),
    GOLDEN_FILM("Golden Film"),
    VINTAGE_35MM("35mm Fade"),
    DUSK_MONO("Dusk Mono");

    companion object {
        fun fromRaw(raw: String?): PhotoFilterStyle {
            return entries.firstOrNull { it.name == raw } ?: GOLDEN_FILM
        }
    }
}

@Keep
@IgnoreExtraProperties
data class JourneySave(
    @DocumentId val id: String = "",
    val userId: String = "",
    val routeProgressMiles: Double = 0.0,
    val currentBiomeId: String = BiomeRegion.PINEWOOD_VALLEY.name,
    val fuelLevel: Double = 92.0,
    val vehicleCondition: Double = 96.0,
    val tyreCondition: Double = 98.0,
    val adrianCalm: Double = 68.0,
    val timeOfDayHours: Double = 16.75,
    val dayNumber: Long = 1L,
    val weatherType: String = WeatherType.CLEAR.name,
    val interiorLightsOn: Boolean = true,
    val headlightsOn: Boolean = false,
    val radioStationIndex: Long = 0L,
    val discoveredJournalIds: List<String> = listOf("entry_01"),
    val completedEventIds: List<String> = emptyList(),
    val collectedKeepsakes: List<String> = listOf("fathers_journal"),
    val graphicsQuality: String = GraphicsQuality.MEDIUM.name,
    val controlScheme: String = ControlScheme.WHEEL.name,
    val journeyCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JourneyPostcard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val caption: String = "",
    val biomeId: String = BiomeRegion.PINEWOOD_VALLEY.name,
    val timeOfDayLabel: String = "Golden Hour",
    val weatherLabel: String = "Clear Skies",
    val filterStyle: String = PhotoFilterStyle.GOLDEN_FILM.name,
    val mileMarker: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)
