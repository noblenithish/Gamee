package com.example.engine

import com.example.data.GearMode
import com.example.data.WeatherType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class RvPhysicsState(
    val z: Float = 25f,
    // OpenGL right-handed (+Z forward, +Y up): -X is SCREEN-RIGHT, +X is SCREEN-LEFT.
    // Right-hand driving lane therefore sits at lateralOffset = -1.75f.
    val lateralOffset: Float = -1.75f,
    val worldX: Float = RoadSpline.roadCenterX(25f) - 1.75f,
    val worldY: Float = RoadSpline.roadElevationY(25f),
    val headingRad: Float = RoadSpline.roadHeadingRad(25f),
    val speedMs: Float = 0f,
    val rpmNormalized: Float = 0.14f,
    val gearStep: Int = 1,
    val steerInput: Float = 0f,
    val frontWheelSteerDeg: Float = 0f,
    val throttleInput: Float = 0f,
    val brakeInput: Float = 0f,
    val chassisRollDeg: Float = 0f,
    val chassisPitchDeg: Float = 0f,
    val suspensionBounce: Float = 0f,
    val wheelSpinRad: Float = 0f,
    val gear: GearMode = GearMode.DRIVE,
    val onShoulder: Boolean = false,
    val engineRunning: Boolean = true,
    // On-foot exploration coordinates relative to world
    val footX: Float = 0f,
    val footZ: Float = 0f,
    val footYawRad: Float = 0f,
    val footPitchRad: Float = 0f,
    val footWalkPhase: Float = 0f,
    // Photo mode & cutscene orbit controls
    val photoOrbitYaw: Float = 0.55f,
    val photoOrbitPitch: Float = 0.18f,
    val photoOrbitDistance: Float = 13.5f,
    val cutscenePhase: Float = 0f
) {
    val speedMph: Int get() = (abs(speedMs) * 2.237f).toInt()
    val mile: Float get() = RoadSpline.mileFromZ(z)
}

class RvPhysicsEngine {

    private var bounceClock = 0f

    fun stepDriving(
        current: RvPhysicsState,
        dt: Float,
        steerTarget: Float,
        throttle: Float,
        brake: Float,
        fuelLevel: Float,
        vehicleCondition: Float,
        tyreCondition: Float,
        weather: WeatherType
    ): Pair<RvPhysicsState, PhysicsStepDeltas> {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        val biome = RoadSpline.biomeAtZ(current.z)
        val slope = RoadSpline.roadSlope(current.z)

        val effectiveThrottle = if (fuelLevel > 0.2f && current.gear != GearMode.PARK) {
            throttle.coerceIn(0f, 1f)
        } else 0f
        val effectiveBrake = brake.coerceIn(0f, 1f)

        // Smooth progressive steering response: snappy return-to-center, gentle micro-adjustments
        val clampedTarget = steerTarget.coerceIn(-1f, 1f)
        val steerBlendRate = if (abs(clampedTarget) < 0.03f) 9.5f else 8.2f
        val smoothedSteer = current.steerInput +
            (clampedTarget - current.steerInput) * (safeDt * steerBlendRate).coerceAtMost(1f)

        // Progressive non-linear curve: fine lane precision near center, confident lock at full turn
        val shapedSteer = sign(smoothedSteer) *
            (0.48f * abs(smoothedSteer) + 0.52f * smoothedSteer * smoothedSteer)

        val conditionFactor = (0.58f + 0.42f * (vehicleCondition / 100f)).coerceIn(0.45f, 1f)
        val tyreFactor = (0.48f + 0.52f * (tyreCondition / 100f)).coerceIn(0.4f, 1f)
        val grip = biome.gripMultiplier * weather.gripPenalty * tyreFactor

        val maxForwardMs = 27.5f * conditionFactor * tyreFactor // ~61 mph smooth RV highway cruise
        val maxReverseMs = -7.0f

        val onShoulder = abs(current.lateralOffset) > RoadSpline.ROAD_HALF_WIDTH - 0.55f

        var speed = current.speedMs
        if (current.gear == GearMode.PARK) {
            speed *= (1f - (safeDt * 6.8f).coerceAtMost(1f))
            if (abs(speed) < 0.05f) speed = 0f
        } else {
            val engineAccel = when (current.gear) {
                GearMode.DRIVE -> effectiveThrottle * 8.6f * conditionFactor * grip
                GearMode.REVERSE -> -effectiveThrottle * 5.0f * grip
                GearMode.PARK -> 0f
            }

            // Gravity along road grade
            val gravityAccel = -slope * 5.2f

            // Aerodynamic & rolling drag (heavier on gravel shoulder)
            val shoulderDrag = if (onShoulder) 3.2f else 0.68f
            val dragAccel = -speed * (0.13f + shoulderDrag * 0.075f) - speed * abs(speed) * 0.0048f

            // Braking force
            val brakeDecel = if (abs(speed) > 0.05f) {
                -sign(speed) * effectiveBrake * 16.5f * grip
            } else 0f

            val totalAccel = engineAccel + gravityAccel + dragAccel + brakeDecel
            val prevSign = sign(speed)
            speed += totalAccel * safeDt

            if (effectiveBrake > 0.1f && effectiveThrottle < 0.05f && prevSign != 0f && sign(speed) != prevSign) {
                speed = 0f
            }

            speed = when (current.gear) {
                GearMode.DRIVE -> speed.coerceIn(0f, maxForwardMs)
                GearMode.REVERSE -> speed.coerceIn(maxReverseMs, 0f)
                GearMode.PARK -> 0f
            }
        }

        // Advance along the road spline (+Z forward)
        val newZ = (current.z + speed * safeDt).coerceIn(10f, RoadSpline.MAX_Z - 12f)

        // FIXED RIGHT-HANDED COORDINATE STEERING:
        // Facing +Z with +Y up -> Screen-RIGHT is -X and Screen-LEFT is +X.
        // Therefore steerInput > 0 (turn right) MUST decrease X (negative lateral velocity),
        // and steerInput < 0 (turn left) MUST increase X (positive lateral velocity).
        val speedTurnAuthority = (abs(speed) / 5.2f).coerceIn(0f, 1.0f)
        val reverseDir = if (speed < -0.1f) -1f else 1f
        val lateralVelocity = -shapedSteer * 6.4f * speedTurnAuthority * grip * reverseDir

        val extraRightShoulder = RoadSpline.pullOffExtraRightWidth(newZ)
        val minLateralRight = -(RoadSpline.SHOULDER_HALF_WIDTH + extraRightShoulder - 1.1f)
        val maxLateralLeft = RoadSpline.SHOULDER_HALF_WIDTH - 1.1f
        // Keep safely inside bridge guardrails during river/canyon crossings
        val bridgeClamp = if (RoadSpline.isBridgeSection(newZ)) RoadSpline.ROAD_HALF_WIDTH - 0.9f else null
        val newLateral = if (bridgeClamp != null) {
            (current.lateralOffset + lateralVelocity * safeDt).coerceIn(-bridgeClamp, bridgeClamp)
        } else {
            (current.lateralOffset + lateralVelocity * safeDt).coerceIn(minLateralRight, maxLateralLeft)
        }

        // Visual RV nose heading:
        // In OpenGL right-handed Y-up rotation, negative Y angle rotates nose from +Z toward -X (SCREEN-RIGHT).
        val newRoadHeading = RoadSpline.roadHeadingRad(newZ)
        val steerVisualYaw = -shapedSteer * 0.24f * speedTurnAuthority * reverseDir
        val finalHeading = newRoadHeading + steerVisualYaw

        val newWorldX = RoadSpline.roadCenterX(newZ) + newLateral
        val newWorldY = RoadSpline.roadElevationY(newZ)

        // Chassis roll & pitch dynamics:
        // Turning right (shapedSteer > 0) leans RV roof left (+X), which is negative Z rotation.
        val targetRoll = -shapedSteer * (abs(speed) / 14f).coerceAtMost(1.2f) * 3.6f
        // Acceleration lifts nose (negative X rotation); braking dips nose (positive X rotation).
        val targetPitch = (-effectiveThrottle * 1.35f + effectiveBrake * 2.5f) *
            (if (current.gear == GearMode.REVERSE) -0.5f else 1f)
        val newRoll = current.chassisRollDeg + (targetRoll - current.chassisRollDeg) * (safeDt * 5.8f).coerceAtMost(1f)
        val newPitch = current.chassisPitchDeg + (targetPitch - current.chassisPitchDeg) * (safeDt * 6.2f).coerceAtMost(1f)

        bounceClock += safeDt * (2.6f + abs(speed) * 0.62f)
        val roughFactor = (if (onShoulder) 0.12f else 0.028f) + (if (tyreCondition < 45f) 0.08f else 0f)
        val bounce = sin(bounceClock) * roughFactor * (abs(speed) / 8f).coerceIn(0f, 1f)

        val wheelSpin = current.wheelSpinRad + (speed * safeDt / 0.44f)
        val frontWheelAngle = -shapedSteer * 28f

        // Realistic 4-speed automatic RV transmission cadence
        val absSpeed = abs(speed)
        val computedGearStep = when {
            current.gear != GearMode.DRIVE -> 1
            absSpeed < 6.5f -> 1
            absSpeed < 13.0f -> 2
            absSpeed < 19.5f -> 3
            else -> 4
        }
        val gearSpeedFrac = when (computedGearStep) {
            1 -> (absSpeed / 7.2f).coerceIn(0f, 1f)
            2 -> ((absSpeed - 5.0f) / 8.8f).coerceIn(0.15f, 1f)
            3 -> ((absSpeed - 11.2f) / 9.2f).coerceIn(0.20f, 1f)
            else -> ((absSpeed - 17.5f) / 11.0f).coerceIn(0.24f, 1f)
        }

        val targetRpm = if (!current.engineRunning) {
            0f
        } else if (current.gear == GearMode.PARK) {
            0.14f
        } else {
            (0.16f + gearSpeedFrac * 0.62f + effectiveThrottle * 0.20f).coerceIn(0.14f, 1f)
        }
        val rpm = current.rpmNormalized + (targetRpm - current.rpmNormalized) * (safeDt * 5.2f).coerceAtMost(1f)

        val distanceMoved = abs(newZ - current.z)
        val milesDelta = distanceMoved / RoadSpline.UNITS_PER_MILE
        // Calibrated for a 120-mile road trip (~55 miles per full tank with friendly roadside refuels)
        val fuelUsed = milesDelta * (0.95f + effectiveThrottle * 0.48f + slope.coerceAtLeast(0f) * 1.1f)
        val tyreWear = milesDelta * (if (onShoulder) 0.62f else 0.16f)
        val conditionWear = milesDelta * (if (onShoulder) 0.30f else 0.08f)

        val updated = current.copy(
            z = newZ,
            lateralOffset = newLateral,
            worldX = newWorldX,
            worldY = newWorldY,
            headingRad = finalHeading,
            speedMs = speed,
            rpmNormalized = rpm,
            gearStep = computedGearStep,
            steerInput = smoothedSteer,
            frontWheelSteerDeg = frontWheelAngle,
            throttleInput = effectiveThrottle,
            brakeInput = effectiveBrake,
            chassisRollDeg = newRoll,
            chassisPitchDeg = newPitch,
            suspensionBounce = bounce,
            wheelSpinRad = wheelSpin,
            onShoulder = onShoulder
        )

        return updated to PhysicsStepDeltas(
            milesDelta = milesDelta,
            fuelUsed = fuelUsed,
            tyreWear = tyreWear,
            conditionWear = conditionWear
        )
    }

    fun enterOnFoot(current: RvPhysicsState): RvPhysicsState {
        // Place Adrian right outside the curbside (right) cabin door.
        // Screen-right unit vector for heading h is (-cos(h), 0, sin(h)).
        val rightX = -cos(current.headingRad)
        val rightZ = sin(current.headingRad)
        val startX = current.worldX + rightX * 3.2f
        val startZ = current.z + rightZ * 3.2f
        return current.copy(
            speedMs = 0f,
            gear = GearMode.PARK,
            footX = startX,
            footZ = startZ,
            // Angled gently toward the roadside scenery on the right
            footYawRad = current.headingRad - 0.32f,
            footPitchRad = 0f,
            footWalkPhase = 0f
        )
    }

    fun stepOnFoot(
        current: RvPhysicsState,
        dt: Float,
        moveX: Float,
        moveY: Float,
        lookDeltaX: Float,
        lookDeltaY: Float
    ): RvPhysicsState {
        val safeDt = dt.coerceIn(0.001f, 0.05f)

        // FIXED ON-FOOT LOOK & STRAFE AXES:
        // Dragging finger RIGHT (lookDeltaX > 0) rotates view RIGHT (decreases yaw).
        // Dragging finger UP (lookDeltaY < 0) pitches view UP.
        val newYaw = current.footYawRad - lookDeltaX * 0.0052f
        val newPitch = (current.footPitchRad - lookDeltaY * 0.0042f).coerceIn(-0.48f, 0.55f)

        val walkSpeed = 4.4f
        val forwardX = sin(newYaw)
        val forwardZ = cos(newYaw)
        // Right vector = cross(forward, up) = (-cos(yaw), 0, sin(yaw))
        val rightX = -cos(newYaw)
        val rightZ = sin(newYaw)

        // Smooth progressive stick curve so gentle thumb input walks naturally
        val mx = sign(moveX) * (0.5f * abs(moveX) + 0.5f * moveX * moveX)
        val my = sign(moveY) * (0.5f * abs(moveY) + 0.5f * moveY * moveY)

        var nextX = current.footX + (forwardX * my + rightX * mx) * walkSpeed * safeDt
        var nextZ = current.footZ + (forwardZ * my + rightZ * mx) * walkSpeed * safeDt

        // Keep exploration within a generous 34-meter radius of the parked RV
        val dxRv = nextX - current.worldX
        val dzRv = nextZ - current.z
        val distRv = sqrt(dxRv * dxRv + dzRv * dzRv)
        if (distRv > 34f) {
            val scale = 34f / distRv
            nextX = current.worldX + dxRv * scale
            nextZ = current.z + dzRv * scale
        }

        // Prevent walking straight through the solid RV hull
        if (distRv < 2.4f && distRv > 0.01f) {
            val push = 2.4f / distRv
            nextX = current.worldX + dxRv * push
            nextZ = current.z + dzRv * push
        }

        val movingMag = sqrt(moveX * moveX + moveY * moveY).coerceIn(0f, 1f)
        val walkPhase = if (movingMag > 0.08f) current.footWalkPhase + safeDt * 7.8f * movingMag else current.footWalkPhase

        return current.copy(
            footX = nextX,
            footZ = nextZ,
            footYawRad = newYaw,
            footPitchRad = newPitch,
            footWalkPhase = walkPhase
        )
    }

    fun stepCutscene(current: RvPhysicsState, dt: Float): RvPhysicsState {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        return current.copy(cutscenePhase = current.cutscenePhase + safeDt * 0.24f)
    }

    fun distanceToRvDoor(state: RvPhysicsState): Float {
        val dx = state.footX - state.worldX
        val dz = state.footZ - state.z
        return sqrt(dx * dx + dz * dz)
    }

    fun orbitPhotoCamera(
        current: RvPhysicsState,
        deltaX: Float,
        deltaY: Float,
        zoomDelta: Float = 0f
    ): RvPhysicsState {
        return current.copy(
            photoOrbitYaw = current.photoOrbitYaw - deltaX * 0.0068f,
            photoOrbitPitch = (current.photoOrbitPitch + deltaY * 0.0048f).coerceIn(0.05f, 0.72f),
            photoOrbitDistance = (current.photoOrbitDistance + zoomDelta).coerceIn(7.5f, 22f)
        )
    }
}

data class PhysicsStepDeltas(
    val milesDelta: Float = 0f,
    val fuelUsed: Float = 0f,
    val tyreWear: Float = 0f,
    val conditionWear: Float = 0f
)
