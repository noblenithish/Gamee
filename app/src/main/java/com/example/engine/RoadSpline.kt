package com.example.engine

import com.example.data.BiomeRegion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object RoadSpline {
    const val UNITS_PER_MILE = 100f
    const val TOTAL_MILES = 120f
    const val MAX_Z = TOTAL_MILES * UNITS_PER_MILE
    const val ROAD_HALF_WIDTH = 4.8f
    const val SHOULDER_HALF_WIDTH = 7.8f

    // Scenic bridge spans (in miles) where the highway crosses rivers and canyons
    private val bridgeMileSpans = listOf(
        15.2f..16.1f,
        38.4f..39.3f,
        61.5f..62.4f,
        84.8f..85.7f,
        107.2f..108.0f
    )

    // Scenic pull-off mile locations where the right shoulder widens into a gravel turnout
    private val pullOffMiles = listOf(
        11.5f, 21.0f, 34.5f, 44.0f, 56.5f, 67.0f, 80.5f, 91.5f, 104.0f, 117.5f
    )

    fun mileFromZ(z: Float): Float = (z / UNITS_PER_MILE).coerceIn(0f, TOTAL_MILES)
    fun zFromMile(mile: Float): Float = (mile.coerceIn(0f, TOTAL_MILES)) * UNITS_PER_MILE

    fun biomeAtZ(z: Float): BiomeRegion = BiomeRegion.fromMile(mileFromZ(z))

    fun isBridgeSection(z: Float): Boolean {
        val mile = mileFromZ(z)
        return bridgeMileSpans.any { mile in it }
    }

    fun pullOffExtraRightWidth(z: Float): Float {
        val mile = mileFromZ(z)
        var extra = 0f
        for (pm in pullOffMiles) {
            val d = abs(mile - pm)
            if (d < 0.7f) {
                val t = 1f - (d / 0.7f)
                val smooth = t * t * (3f - 2f * t)
                if (smooth * 4.5f > extra) extra = smooth * 4.5f
            }
        }
        return extra
    }

    /**
     * Smooth winding horizontal curve X(z) with realistic highway geometry across 120 miles.
     * Note: OpenGL right-handed (+Z forward, +Y up) -> +X is screen-left, -X is screen-right.
     */
    fun roadCenterX(z: Float): Float {
        val mile = mileFromZ(z)
        val mountainFactor = smoothRange(mile, 22f, 27f, 45f, 50f)
        val coastFactor = smoothRange(mile, 46f, 51f, 69f, 74f)
        val desertFactor = smoothRange(mile, 72f, 77f, 93f, 98f)

        val baseCurve = sin(z * 0.0055f) * 20f + cos(z * 0.0024f) * 32f
        val switchbacks = sin(z * 0.0165f) * (14f * mountainFactor)
        val coastalSweep = sin(z * 0.0105f + 1.1f) * (11f * coastFactor)
        val canyonS = cos(z * 0.0072f + 0.4f) * (12f * desertFactor)
        return baseCurve + switchbacks + coastalSweep + canyonS
    }

    /**
     * Smooth elevation profile Y(z): climbs through Suncrest Pass (24-48 mi),
     * descends to Amber Coast (48-72 mi), rises to Red Mesa (72-96 mi),
     * and glides gently down into Homeward Hollow (96-120 mi).
     */
    fun roadElevationY(z: Float): Float {
        val mile = mileFromZ(z)
        val mountainClimb = smoothRange(mile, 21f, 32f, 44f, 52f) * 34f
        val coastalShelf = smoothRange(mile, 49f, 54f, 69f, 73f) * 6.5f
        val desertPlateau = smoothRange(mile, 71f, 78f, 92f, 99f) * 14f
        val rollingHills = sin(z * 0.0062f) * 2.4f + cos(z * 0.0031f) * 2.1f
        return (mountainClimb + coastalShelf + desertPlateau + rollingHills + 2.5f).coerceAtLeast(1.8f)
    }

    fun roadHeadingRad(z: Float): Float {
        val dz = 1.6f
        val dx = roadCenterX(z + dz) - roadCenterX(z - dz)
        return atan2(dx, dz * 2f)
    }

    fun roadSlope(z: Float): Float {
        val dz = 1.6f
        val dy = roadElevationY(z + dz) - roadElevationY(z - dz)
        return dy / (dz * 2f)
    }

    /**
     * Terrain height at world (x, z).
     * Because +Z is forward and +Y is up:
     *   lateral < 0 => RIGHT side of highway (ocean cliffs, lakeside shore, pull-offs)
     *   lateral > 0 => LEFT side of highway (mountain walls, coastal bluffs, forest ridges)
     */
    fun terrainHeight(x: Float, z: Float): Float {
        val cx = roadCenterX(z)
        val cy = roadElevationY(z)
        val lateral = x - cx
        val absLat = abs(lateral)

        val extraRight = if (lateral < 0f) pullOffExtraRightWidth(z) else 0f
        val effectiveShoulder = SHOULDER_HALF_WIDTH + extraRight

        // Under bridge spans, carve a scenic gorge/river beneath the highway deck
        if (isBridgeSection(z)) {
            if (absLat <= ROAD_HALF_WIDTH + 0.6f) {
                return cy - 0.15f
            }
            val gorgeBlend = ((absLat - (ROAD_HALF_WIDTH + 0.6f)) / 9f).coerceIn(0f, 1f)
            val smoothG = gorgeBlend * gorgeBlend * (3f - 2f * gorgeBlend)
            return cy - 0.15f - 8.5f * smoothG
        }

        // Flat roadbed + soft gravel shoulder + wider scenic pull-offs on right (-X)
        if (absLat <= effectiveShoulder) {
            val shoulderT = ((absLat - ROAD_HALF_WIDTH) / (effectiveShoulder - ROAD_HALF_WIDTH))
                .coerceIn(0f, 1f)
            return cy - shoulderT * 0.34f
        }

        val mile = mileFromZ(z)
        val distFromShoulder = absLat - effectiveShoulder
        val blend = (distFromShoulder / 20f).coerceIn(0f, 1f)
        val smoothBlend = blend * blend * (3f - 2f * blend)

        val undulation =
            sin(x * 0.048f + z * 0.028f) * 4.2f +
                cos(x * 0.022f - z * 0.017f) * 5.8f +
                sin(x * 0.011f + z * 0.009f) * 3.5f

        val biomeOffset = when (BiomeRegion.fromMile(mile)) {
            BiomeRegion.PINEWOOD_VALLEY -> {
                // Alpine lake basin on the RIGHT (-X) around miles 7..18, forested hills on left
                if (lateral < 0f && mile in 7.0f..18.5f) {
                    -3.8f * smoothBlend
                } else {
                    (distFromShoulder * 0.26f + undulation * 0.72f) * smoothBlend
                }
            }
            BiomeRegion.SUNCREST_PASS -> {
                // Dramatic alpine granite ridge rising on LEFT (+X), deep valley vista on RIGHT (-X)
                val ridge = if (lateral > 0f) {
                    distFromShoulder * 0.68f
                } else {
                    -distFromShoulder * 0.22f + 1.5f
                }
                (ridge + abs(undulation) * 1.1f) * smoothBlend
            }
            BiomeRegion.AMBER_COAST -> {
                // Ocean cliff drop on the RIGHT (-X), tall pine coastal bluff on LEFT (+X)
                if (lateral < 0f) {
                    -distFromShoulder * 0.44f * smoothBlend
                } else {
                    (distFromShoulder * 0.48f + undulation * 0.65f) * smoothBlend
                }
            }
            BiomeRegion.RED_MESA -> {
                // Wide desert floor with stepped sandstone mesas further out
                val mesaStep = if (distFromShoulder > 22f) 13.5f else if (distFromShoulder > 13f) 4.2f else 0f
                (mesaStep + undulation * 0.32f) * smoothBlend
            }
            BiomeRegion.HOMEWARD_HOLLOW -> {
                // Gentle rolling pastoral hills & meadows
                (distFromShoulder * 0.16f + undulation * 0.58f) * smoothBlend
            }
        }

        return cy - 0.34f + biomeOffset
    }

    private fun smoothRange(v: Float, inStart: Float, inEnd: Float, outStart: Float, outEnd: Float): Float {
        val up = ((v - inStart) / (inEnd - inStart)).coerceIn(0f, 1f)
        val down = 1f - ((v - outStart) / (outEnd - outStart)).coerceIn(0f, 1f)
        val sUp = up * up * (3f - 2f * up)
        val sDown = down * down * (3f - 2f * down)
        return (sUp * sDown).coerceIn(0f, 1f)
    }

    fun skySunAngleRad(timeOfDayHours: Float): Float {
        // 6:00 = sunrise (0 rad), 12:00 = zenith (PI/2), 18:00 = sunset (PI)
        return ((timeOfDayHours - 6f) / 12f) * PI.toFloat()
    }
}
