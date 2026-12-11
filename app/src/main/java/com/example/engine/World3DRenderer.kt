package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.BiomeRegion
import com.example.data.CameraMode
import com.example.data.GraphicsQuality
import com.example.data.PhotoFilterStyle
import com.example.data.WeatherType
import com.example.narrative.NarrativeCatalog
import com.example.narrative.PoiKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class RenderSnapshot(
    val physics: RvPhysicsState = RvPhysicsState(),
    val cameraMode: CameraMode = CameraMode.CHASE,
    val timeOfDayHours: Float = 16.75f,
    val weather: WeatherType = WeatherType.CLEAR,
    val headlightsOn: Boolean = false,
    val interiorLightsOn: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val photoFilter: PhotoFilterStyle = PhotoFilterStyle.NATURAL,
    val isPhotoMode: Boolean = false,
    val isCampingActive: Boolean = false,
    val lightningFlash: Float = 0f
)

class World3DRenderer(
    private val snapshotProvider: () -> RenderSnapshot
) : GLSurfaceView.Renderer {

    private var worldProgram = 0
    private var skyProgram = 0

    // World shader handles
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uLightDirLoc = 0
    private var uLightColorLoc = 0
    private var uAmbientColorLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uCamPosLoc = 0
    private var uFilterModeLoc = 0
    private var uTexLoc = 0
    private var uUvOffsetLoc = 0
    private var uSpecStrengthLoc = 0
    private var uShininessLoc = 0
    private var uReflectStrengthLoc = 0
    private var uSkyBounceLoc = 0
    private var uAlphaLoc = 0
    private var aPosLoc = 0
    private var aNormalLoc = 0
    private var aUvLoc = 0
    private var aColorLoc = 0

    // Sky shader handles
    private var skyPosLoc = 0
    private var skyZenithLoc = 0
    private var skyHorizonLoc = 0
    private var skySunDirLoc = 0
    private var skySunColorLoc = 0
    private var skyNightFactorLoc = 0
    private var skyFilterModeLoc = 0
    private var skyTimeLoc = 0
    private var skyCloudCoverLoc = 0

    // Procedural mipmapped textures
    private var textures: ProceduralTextureSet? = null

    // Static realistic meshes
    private lateinit var rvBodyMesh: MeshData
    private lateinit var rvWindshieldMesh: MeshData
    private lateinit var rvWheelMesh: MeshData
    private lateinit var rvWindowsLitMesh: MeshData
    private lateinit var rvWindowsDarkMesh: MeshData
    private lateinit var rvShadowMesh: MeshData
    private lateinit var propShadowMesh: MeshData
    private lateinit var headlightMesh: MeshData
    private lateinit var cockpitHoodMesh: MeshData
    private lateinit var pineDarkMesh: MeshData
    private lateinit var pineWarmMesh: MeshData
    private lateinit var cactusMesh: MeshData
    private lateinit var rockSlateMesh: MeshData
    private lateinit var rockMesaMesh: MeshData
    private lateinit var cabinMesh: MeshData
    private lateinit var campfireMesh: MeshData
    private lateinit var markerMesh: MeshData

    // Separate streamed buffers by material (asphalt, terrain/shoulders/bridges, animated water)
    private val asphaltBuilder = MeshBuilder(16000)
    private val terrainBuilder = MeshBuilder(44000)
    private val waterBuilder = MeshBuilder(12000)
    private lateinit var asphaltBuffer: FloatBuffer
    private lateinit var terrainBuffer: FloatBuffer
    private lateinit var waterBuffer: FloatBuffer
    private var asphaltVertexCount = 0
    private var terrainVertexCount = 0
    private var waterVertexCount = 0
    private var lastBuiltSegmentIndex = Int.MIN_VALUE
    private var lastBuiltQuality = GraphicsQuality.MEDIUM

    // Sky full-screen quad buffer
    private lateinit var skyQuadBuffer: FloatBuffer

    // Rain particle buffer
    private val maxRainParticles = 280
    private lateinit var rainBuffer: FloatBuffer
    private val rainPositions = FloatArray(maxRainParticles * 3)
    private var rainClock = 0f
    private var worldClock = 0f

    // Matrices
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val wheelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Smoothed chase camera state
    private var camX = 0f
    private var camY = 5f
    private var camZ = 15f
    private var camInitialized = false
    private var lastFrameNanos = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        worldProgram = createProgram(WORLD_VERTEX_SHADER, WORLD_FRAGMENT_SHADER)
        uMvpLoc = GLES20.glGetUniformLocation(worldProgram, "uMVP")
        uModelLoc = GLES20.glGetUniformLocation(worldProgram, "uModel")
        uLightDirLoc = GLES20.glGetUniformLocation(worldProgram, "uLightDir")
        uLightColorLoc = GLES20.glGetUniformLocation(worldProgram, "uLightColor")
        uAmbientColorLoc = GLES20.glGetUniformLocation(worldProgram, "uAmbientColor")
        uFogColorLoc = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        uCamPosLoc = GLES20.glGetUniformLocation(worldProgram, "uCamPos")
        uFilterModeLoc = GLES20.glGetUniformLocation(worldProgram, "uFilterMode")
        uTexLoc = GLES20.glGetUniformLocation(worldProgram, "uTex")
        uUvOffsetLoc = GLES20.glGetUniformLocation(worldProgram, "uUvOffset")
        uSpecStrengthLoc = GLES20.glGetUniformLocation(worldProgram, "uSpecStrength")
        uShininessLoc = GLES20.glGetUniformLocation(worldProgram, "uShininess")
        uReflectStrengthLoc = GLES20.glGetUniformLocation(worldProgram, "uReflectStrength")
        uSkyBounceLoc = GLES20.glGetUniformLocation(worldProgram, "uSkyBounce")
        uAlphaLoc = GLES20.glGetUniformLocation(worldProgram, "uAlpha")
        aPosLoc = GLES20.glGetAttribLocation(worldProgram, "aPos")
        aNormalLoc = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        aUvLoc = GLES20.glGetAttribLocation(worldProgram, "aUv")
        aColorLoc = GLES20.glGetAttribLocation(worldProgram, "aColor")

        skyProgram = createProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER)
        skyPosLoc = GLES20.glGetAttribLocation(skyProgram, "aPos")
        skyZenithLoc = GLES20.glGetUniformLocation(skyProgram, "uZenith")
        skyHorizonLoc = GLES20.glGetUniformLocation(skyProgram, "uHorizon")
        skySunDirLoc = GLES20.glGetUniformLocation(skyProgram, "uSunPos")
        skySunColorLoc = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyNightFactorLoc = GLES20.glGetUniformLocation(skyProgram, "uNightFactor")
        skyFilterModeLoc = GLES20.glGetUniformLocation(skyProgram, "uFilterMode")
        skyTimeLoc = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyCloudCoverLoc = GLES20.glGetUniformLocation(skyProgram, "uCloudCover")

        textures = ProceduralTextureGenerator.generateAll()

        // Build detailed meshes once
        rvBodyMesh = World3DMeshCatalog.buildRvBody()
        rvWindshieldMesh = World3DMeshCatalog.buildRvWindshield()
        rvWheelMesh = World3DMeshCatalog.buildRvWheel()
        rvWindowsLitMesh = World3DMeshCatalog.buildRvWindows(lit = true)
        rvWindowsDarkMesh = World3DMeshCatalog.buildRvWindows(lit = false)
        rvShadowMesh = World3DMeshCatalog.buildContactShadowQuad(1.68f, 3.65f)
        propShadowMesh = World3DMeshCatalog.buildContactShadowQuad(2.4f, 2.4f)
        headlightMesh = World3DMeshCatalog.buildHeadlightBeams()
        cockpitHoodMesh = World3DMeshCatalog.buildCockpitHood()
        pineDarkMesh = World3DMeshCatalog.buildPineTree(0.16f, 0.36f, 0.22f)
        pineWarmMesh = World3DMeshCatalog.buildPineTree(0.25f, 0.44f, 0.24f)
        cactusMesh = World3DMeshCatalog.buildDesertCactus()
        rockSlateMesh = World3DMeshCatalog.buildRockMesa(0.45f, 0.47f, 0.50f)
        rockMesaMesh = World3DMeshCatalog.buildRockMesa(0.78f, 0.43f, 0.28f)
        cabinMesh = World3DMeshCatalog.buildRoadsideCabin()
        campfireMesh = World3DMeshCatalog.buildCampfire()
        markerMesh = World3DMeshCatalog.buildMemoryMarker()

        asphaltBuffer = allocateFloatBuffer(18000)
        terrainBuffer = allocateFloatBuffer(52000)
        waterBuffer = allocateFloatBuffer(14000)

        val skyVerts = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuadBuffer = allocateFloatBuffer(skyVerts.size).apply {
            put(skyVerts)
            position(0)
        }

        rainBuffer = allocateFloatBuffer(maxRainParticles * 2 * FLOATS_PER_VERTEX)
        for (i in 0 until maxRainParticles) {
            val h1 = hashFloat(i * 17 + 3)
            val h2 = hashFloat(i * 31 + 7)
            val h3 = hashFloat(i * 47 + 11)
            rainPositions[i * 3] = (h1 - 0.5f) * 34f
            rainPositions[i * 3 + 1] = h2 * 18f
            rainPositions[i * 3 + 2] = (h3 - 0.5f) * 34f
        }

        lastBuiltSegmentIndex = Int.MIN_VALUE
        camInitialized = false
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projectionMatrix, 0, 56f, aspect, 0.35f, 380f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val snap = snapshotProvider()
        val tex = textures ?: return
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastFrameNanos = now
        worldClock += dt

        val atmosphere = computeAtmosphere(snap.timeOfDayHours, snap.weather, snap.lightningFlash)
        val filterCode = if (snap.isPhotoMode) snap.photoFilter.ordinal else 0

        GLES20.glClearColor(atmosphere.fogR, atmosphere.fogG, atmosphere.fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Atmospheric Sky Dome with Procedural Clouds & Distant Mountain Silhouettes
        drawSky(atmosphere, filterCode, snap.weather)

        // 2. Compute Active Camera
        val phys = snap.physics
        var eyeX: Float
        var eyeY: Float
        var eyeZ: Float
        var lookX: Float
        var lookY: Float
        var lookZ: Float

        when (snap.cameraMode) {
            CameraMode.CHASE -> {
                val backDist = 10.4f + (abs(phys.speedMs) * 0.075f)
                val targetCamX = phys.worldX - sin(phys.headingRad) * backDist
                val targetCamY = phys.worldY + 4.15f + phys.suspensionBounce * 0.45f
                val targetCamZ = phys.z - cos(phys.headingRad) * backDist
                if (!camInitialized) {
                    camX = targetCamX; camY = targetCamY; camZ = targetCamZ
                    camInitialized = true
                } else {
                    val lerp = (dt * 7.8f).coerceAtMost(1f)
                    camX += (targetCamX - camX) * lerp
                    camY += (targetCamY - camY) * lerp
                    camZ += (targetCamZ - camZ) * lerp
                }
                eyeX = camX; eyeY = camY; eyeZ = camZ
                lookX = phys.worldX + sin(phys.headingRad) * 14f
                lookY = phys.worldY + 1.95f
                lookZ = phys.z + cos(phys.headingRad) * 14f
            }
            CameraMode.COCKPIT -> {
                val sinH = sin(phys.headingRad)
                val cosH = cos(phys.headingRad)
                // Driver sits on the LEFT side (+X in right-handed +Z forward)
                val seatLocalX = 0.46f
                val seatLocalZ = 1.66f
                eyeX = phys.worldX + cosH * seatLocalX + sinH * seatLocalZ
                eyeY = phys.worldY + 2.04f + phys.suspensionBounce * 0.55f
                eyeZ = phys.z - sinH * seatLocalX + cosH * seatLocalZ
                lookX = eyeX + sinH * 28f
                lookY = eyeY - 0.72f - (phys.chassisPitchDeg * 0.055f)
                lookZ = eyeZ + cosH * 28f
                camInitialized = false
            }
            CameraMode.ON_FOOT -> {
                val groundY = RoadSpline.terrainHeight(phys.footX, phys.footZ)
                val bob = sin(phys.footWalkPhase) * 0.055f
                eyeX = phys.footX
                eyeY = groundY + 1.72f + bob
                eyeZ = phys.footZ
                lookX = eyeX + sin(phys.footYawRad) * cos(phys.footPitchRad) * 12f
                lookY = eyeY + sin(phys.footPitchRad) * 12f
                lookZ = eyeZ + cos(phys.footYawRad) * cos(phys.footPitchRad) * 12f
                camInitialized = false
            }
            CameraMode.PHOTO -> {
                val dist = phys.photoOrbitDistance
                val yaw = phys.headingRad + phys.photoOrbitYaw
                val pitch = phys.photoOrbitPitch
                eyeX = phys.worldX + sin(yaw) * cos(pitch) * dist
                eyeY = phys.worldY + 1.8f + sin(pitch) * dist
                eyeZ = phys.z + cos(yaw) * cos(pitch) * dist
                lookX = phys.worldX
                lookY = phys.worldY + 1.55f
                lookZ = phys.z
                camInitialized = false
            }
            CameraMode.CUTSCENE -> {
                // Slow cinematic sweeping dolly orbit around the RV & horizon for Dad's Diary chapters
                val angle = phys.headingRad + 0.65f + sin(phys.cutscenePhase) * 0.85f
                val dist = 11.8f + cos(phys.cutscenePhase * 0.7f) * 2.0f
                eyeX = phys.worldX + sin(angle) * dist
                eyeY = phys.worldY + 3.4f + sin(phys.cutscenePhase * 0.6f) * 0.8f
                eyeZ = phys.z + cos(angle) * dist
                lookX = phys.worldX + sin(phys.headingRad) * 2.5f
                lookY = phys.worldY + 1.75f
                lookZ = phys.z + cos(phys.headingRad) * 2.5f
                camInitialized = false
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        // 3. Rebuild streamed highway, terrain, bridge, and water buffers when RV advances
        val segmentSize = 4f
        val currentSeg = floor(phys.z / segmentSize).toInt()
        if (abs(currentSeg - lastBuiltSegmentIndex) >= 2 || snap.graphicsQuality != lastBuiltQuality) {
            rebuildRoadAndTerrain(currentSeg, segmentSize, snap.graphicsQuality)
            lastBuiltSegmentIndex = currentSeg
            lastBuiltQuality = snap.graphicsQuality
        }

        // 4. Bind World Textured Lit Shader
        GLES20.glUseProgram(worldProgram)
        GLES20.glUniform3f(uLightDirLoc, atmosphere.sunDirX, atmosphere.sunDirY, atmosphere.sunDirZ)
        GLES20.glUniform3f(uLightColorLoc, atmosphere.lightR, atmosphere.lightG, atmosphere.lightB)
        GLES20.glUniform3f(uAmbientColorLoc, atmosphere.ambR, atmosphere.ambG, atmosphere.ambB)
        GLES20.glUniform3f(uFogColorLoc, atmosphere.fogR, atmosphere.fogG, atmosphere.fogB)
        GLES20.glUniform1f(uFogDensityLoc, atmosphere.fogDensity)
        GLES20.glUniform3f(uCamPosLoc, eyeX, eyeY, eyeZ)
        GLES20.glUniform1i(uFilterModeLoc, filterCode)
        GLES20.glUniform3f(uSkyBounceLoc, atmosphere.skyHorizR, atmosphere.skyHorizG, atmosphere.skyHorizB)
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        // 4a. Draw Textured Asphalt Highway (wet specular sheen intensifies during rain!)
        val wetRoadSpec = 0.14f + snap.weather.rainIntensity * 0.58f
        val wetRoadReflect = 0.05f + snap.weather.rainIntensity * 0.22f
        setMaterial(tex.asphaltTex, 0f, 0f, wetRoadSpec, 28f, wetRoadReflect, 1f)
        Matrix.setIdentityM(modelMatrix, 0)
        drawBuffer(asphaltBuffer, asphaltVertexCount, modelMatrix)

        // 4b. Draw Textured Multi-Biome Terrain, Shoulders & Bridges
        setMaterial(tex.terrainTex, 0f, 0f, 0.05f, 8f, 0.02f, 1f)
        drawBuffer(terrainBuffer, terrainVertexCount, modelMatrix)

        // 4c. Draw Animated Reflective Lake / Pacific Ocean Water
        if (waterVertexCount > 0) {
            setMaterial(
                tex.waterTex,
                worldClock * 0.022f,
                worldClock * 0.014f,
                0.78f,
                48f,
                0.42f,
                0.96f
            )
            drawBuffer(waterBuffer, waterVertexCount, modelMatrix)
        }

        // 4d. Draw Textured Biome Scenic Props & POI Landmarks
        setMaterial(tex.detailTex, 0f, 0f, 0.06f, 12f, 0.02f, 1f)
        drawBiomeProps(currentSeg, segmentSize, snap.graphicsQuality)
        drawPointsOfInterest(phys.z, snap.cameraMode == CameraMode.ON_FOOT, now)

        // Draw Campfire right beside parked RV curbside (-X) when camped
        if (snap.isCampingActive) {
            val rightX = -cos(phys.headingRad)
            val rightZ = sin(phys.headingRad)
            val fx = phys.worldX + rightX * 4.4f
            val fz = phys.z + rightZ * 4.4f
            val fy = RoadSpline.terrainHeight(fx, fz)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, fx, fy, fz)
            drawMesh(campfireMesh, modelMatrix)
        }

        // 5. Draw Grounded Contact Shadow directly beneath the RV
        if (snap.cameraMode != CameraMode.COCKPIT) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            setMaterial(tex.shadowTex, 0f, 0f, 0f, 4f, 0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, phys.worldX, phys.worldY, phys.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(phys.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
            drawMesh(rvShadowMesh, modelMatrix)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // 6. Draw the Sculpted Realistic RV + Glossy Windshield + Spinning/Steered Wheels
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, phys.worldX, phys.worldY + phys.suspensionBounce, phys.z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(phys.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, phys.chassisPitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, phys.chassisRollDeg, 0f, 0f, 1f)

        if (snap.cameraMode == CameraMode.COCKPIT) {
            setMaterial(tex.rvPanelTex, 0f, 0f, 0.25f, 24f, 0.10f, 1f)
            drawMesh(cockpitHoodMesh, modelMatrix)
        } else {
            // Fiberglass RV body with glossy automotive clearcoat
            setMaterial(tex.rvPanelTex, 0f, 0f, 0.36f, 34f, 0.14f, 1f)
            drawMesh(rvBodyMesh, modelMatrix)

            // Glossy reflective windshield glass
            setMaterial(tex.whiteTex, 0f, 0f, 0.85f, 64f, 0.45f, 1f)
            drawMesh(rvWindshieldMesh, modelMatrix)

            // Cabin windows (warm amber glow at dusk/rain, tinted reflection by day)
            val showLitWindows = snap.interiorLightsOn &&
                (snap.timeOfDayHours < 7.2f || snap.timeOfDayHours > 17.0f || snap.weather.rainIntensity > 0.3f)
            setMaterial(
                tex.whiteTex, 0f, 0f,
                if (showLitWindows) 0.15f else 0.72f,
                42f,
                if (showLitWindows) 0.05f else 0.38f,
                1f
            )
            drawMesh(if (showLitWindows) rvWindowsLitMesh else rvWindowsDarkMesh, modelMatrix)

            // Four independent rotating 14-segment cylindrical wheels (front pair steers!)
            setMaterial(tex.detailTex, 0f, 0f, 0.22f, 20f, 0.06f, 1f)
            val wheelSpinDeg = Math.toDegrees(phys.wheelSpinRad.toDouble()).toFloat()
            val wheelHubs = listOf(
                Triple(-1.08f, 0.44f, 2.02f) to true,
                Triple(1.08f, 0.44f, 2.02f) to true,
                Triple(-1.08f, 0.44f, -1.62f) to false,
                Triple(1.08f, 0.44f, -1.62f) to false
            )
            for ((hub, isFront) in wheelHubs) {
                Matrix.setIdentityM(wheelMatrix, 0)
                Matrix.translateM(wheelMatrix, 0, phys.worldX, phys.worldY, phys.z)
                Matrix.rotateM(wheelMatrix, 0, Math.toDegrees(phys.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
                Matrix.translateM(wheelMatrix, 0, hub.first, hub.second, hub.third)
                if (isFront) {
                    Matrix.rotateM(wheelMatrix, 0, phys.frontWheelSteerDeg, 0f, 1f, 0f)
                }
                Matrix.rotateM(wheelMatrix, 0, wheelSpinDeg, 1f, 0f, 0f)
                drawMesh(rvWheelMesh, wheelMatrix)
            }
        }

        // Headlight beams projected cleanly onto asphalt at dusk/night
        val autoHeadlights = snap.headlightsOn || snap.timeOfDayHours < 6.2f || snap.timeOfDayHours > 19.0f
        if (autoHeadlights) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            GLES20.glDepthMask(false)
            setMaterial(tex.whiteTex, 0f, 0f, 0f, 4f, 0f, 0.24f)
            drawMesh(headlightMesh, modelMatrix)
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // 7. Dynamic Rain Particle System
        if (snap.weather.rainIntensity > 0.05f) {
            setMaterial(tex.whiteTex, 0f, 0f, 0f, 4f, 0f, 0.65f)
            drawRain(eyeX, eyeY, eyeZ, dt, snap.weather.rainIntensity, snap.graphicsQuality.rainCount)
        }

        // Battery-conscious frame pacing
        val targetMs = snap.graphicsQuality.targetFrameMs
        val elapsedMs = (System.nanoTime() - now) / 1_000_000L
        if (elapsedMs < targetMs) {
            try {
                Thread.sleep((targetMs - elapsedMs).coerceAtMost(24L))
            } catch (_: InterruptedException) {
            }
        }
    }

    private fun setMaterial(
        texId: Int,
        uvOffX: Float,
        uvOffY: Float,
        specStrength: Float,
        shininess: Float,
        reflectStrength: Float,
        alpha: Float
    ) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform2f(uUvOffsetLoc, uvOffX, uvOffY)
        GLES20.glUniform1f(uSpecStrengthLoc, specStrength)
        GLES20.glUniform1f(uShininessLoc, shininess)
        GLES20.glUniform1f(uReflectStrengthLoc, reflectStrength)
        GLES20.glUniform1f(uAlphaLoc, alpha)
    }

    private fun drawSky(atmo: AtmosphereColors, filterCode: Int, weather: WeatherType) {
        val cloudCover = when (weather) {
            WeatherType.CLEAR -> 0.34f
            WeatherType.MISTY -> 0.54f
            WeatherType.OVERCAST -> 0.78f
            WeatherType.RAIN -> 0.88f
            WeatherType.STORM -> 0.96f
        }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyProgram)
        GLES20.glUniform3f(skyZenithLoc, atmo.skyTopR, atmo.skyTopG, atmo.skyTopB)
        GLES20.glUniform3f(skyHorizonLoc, atmo.skyHorizR, atmo.skyHorizG, atmo.skyHorizB)
        GLES20.glUniform2f(skySunDirLoc, atmo.sunScreenX, atmo.sunScreenY)
        GLES20.glUniform3f(skySunColorLoc, atmo.sunDiscR, atmo.sunDiscG, atmo.sunDiscB)
        GLES20.glUniform1f(skyNightFactorLoc, atmo.nightFactor)
        GLES20.glUniform1i(skyFilterModeLoc, filterCode)
        GLES20.glUniform1f(skyTimeLoc, worldClock)
        GLES20.glUniform1f(skyCloudCoverLoc, cloudCover)

        if (skyPosLoc >= 0) {
            GLES20.glEnableVertexAttribArray(skyPosLoc)
            GLES20.glVertexAttribPointer(skyPosLoc, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuffer)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(skyPosLoc)
        }
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun rebuildRoadAndTerrain(centerSeg: Int, segLen: Float, quality: GraphicsQuality) {
        asphaltBuilder.clear()
        terrainBuilder.clear()
        waterBuilder.clear()

        val backSegs = 12
        val forwardSegs = quality.drawDistanceSegments
        val startSeg = (centerSeg - backSegs).coerceAtLeast(0)
        val endSeg = (centerSeg + forwardSegs).coerceAtMost((RoadSpline.MAX_Z / segLen).toInt() - 1)

        val roadHalf = RoadSpline.ROAD_HALF_WIDTH
        val shoulderHalf = RoadSpline.SHOULDER_HALF_WIDTH
        val bankOuter = 54f

        for (s in startSeg until endSeg) {
            val z0 = s * segLen
            val z1 = (s + 1) * segLen
            val cx0 = RoadSpline.roadCenterX(z0)
            val cy0 = RoadSpline.roadElevationY(z0)
            val cx1 = RoadSpline.roadCenterX(z1)
            val cy1 = RoadSpline.roadElevationY(z1)

            val biome = RoadSpline.biomeAtZ(z0)
            val palette = biomePalette(biome)
            val isBridge = RoadSpline.isBridgeSection(z0)
            val extraRight0 = RoadSpline.pullOffExtraRightWidth(z0)
            val extraRight1 = RoadSpline.pullOffExtraRightWidth(z1)
            val rightSh0 = shoulderHalf + extraRight0
            val rightSh1 = shoulderHalf + extraRight1

            // UV coordinates along highway (1.0 repeat every 12m for realistic dashed stripes)
            val v0 = z0 * 0.085f
            val v1 = z1 * 0.085f

            // Textured Asphalt Roadbed (tinted subtly for bridge concrete deck vs dark highway asphalt)
            val roadTint = if (isBridge) 1.15f else 1.0f
            asphaltBuilder.addQuadUv(
                cx0 - roadHalf, cy0, z0, 0f, v0,
                cx0 + roadHalf, cy0, z0, 1f, v0,
                cx1 + roadHalf, cy1, z1, 1f, v1,
                cx1 - roadHalf, cy1, z1, 0f, v1,
                roadTint, roadTint, roadTint
            )

            // Bridge steel/timber guardrails along scenic gorge spans
            if (isBridge) {
                for (side in listOf(-1f, 1f)) {
                    val gx0 = cx0 + side * (roadHalf + 0.18f)
                    val gx1 = cx1 + side * (roadHalf + 0.18f)
                    terrainBuilder.addQuadUv(
                        gx0, cy0, z0, 0f, v0,
                        gx0, cy0 + 1.05f, z0, 0.2f, v0,
                        gx1, cy1 + 1.05f, z1, 0.2f, v1,
                        gx1, cy1, z1, 0f, v1,
                        0.48f, 0.44f, 0.40f
                    )
                }
                // Shimmering river water deep below the bridge
                waterBuilder.addQuadUv(
                    cx0 - 34f, cy0 - 7.8f, z0, 0f, z0 * 0.04f,
                    cx0 + 34f, cy0 - 7.8f, z0, 3f, z0 * 0.04f,
                    cx1 + 34f, cy1 - 7.8f, z1, 3f, z1 * 0.04f,
                    cx1 - 34f, cy1 - 7.8f, z1, 0f, z1 * 0.04f,
                    0.18f, 0.40f, 0.54f
                )
                continue
            }

            // RIGHT (-X) & LEFT (+X) gravel shoulders (right widens smoothly at scenic pull-offs!)
            terrainBuilder.addQuadUv(
                cx0 - rightSh0, cy0 - 0.34f, z0, 0f, z0 * 0.06f,
                cx0 - roadHalf, cy0, z0, 0.6f, z0 * 0.06f,
                cx1 - roadHalf, cy1, z1, 0.6f, z1 * 0.06f,
                cx1 - rightSh1, cy1 - 0.34f, z1, 0f, z1 * 0.06f,
                palette.shoulderR, palette.shoulderG, palette.shoulderB
            )
            terrainBuilder.addQuadUv(
                cx0 + roadHalf, cy0, z0, 0f, z0 * 0.06f,
                cx0 + shoulderHalf, cy0 - 0.34f, z0, 0.6f, z0 * 0.06f,
                cx1 + shoulderHalf, cy1 - 0.34f, z1, 0.6f, z1 * 0.06f,
                cx1 + roadHalf, cy1, z1, 0f, z1 * 0.06f,
                palette.shoulderR, palette.shoulderG, palette.shoulderB
            )

            // Multi-tier rolling terrain banks:
            // Screen-RIGHT is -X (rx), Screen-LEFT is +X (lx)
            val midOut = 21f
            val rxMid0 = cx0 - midOut; val rxMid1 = cx1 - midOut
            val rxFar0 = cx0 - bankOuter; val rxFar1 = cx1 - bankOuter
            val lxMid0 = cx0 + midOut; val lxMid1 = cx1 + midOut
            val lxFar0 = cx0 + bankOuter; val lxFar1 = cx1 + bankOuter

            val ryMid0 = RoadSpline.terrainHeight(rxMid0, z0)
            val ryMid1 = RoadSpline.terrainHeight(rxMid1, z1)
            val ryFar0 = RoadSpline.terrainHeight(rxFar0, z0)
            val ryFar1 = RoadSpline.terrainHeight(rxFar1, z1)

            val lyMid0 = RoadSpline.terrainHeight(lxMid0, z0)
            val lyMid1 = RoadSpline.terrainHeight(lxMid1, z1)
            val lyFar0 = RoadSpline.terrainHeight(lxFar0, z0)
            val lyFar1 = RoadSpline.terrainHeight(lxFar1, z1)

            // LEFT (+X) inner & outer banks
            terrainBuilder.addQuadUv(
                cx0 + shoulderHalf, cy0 - 0.34f, z0, 0f, z0 * 0.045f,
                lxMid0, lyMid0, z0, 1.5f, z0 * 0.045f,
                lxMid1, lyMid1, z1, 1.5f, z1 * 0.045f,
                cx1 + shoulderHalf, cy1 - 0.34f, z1, 0f, z1 * 0.045f,
                palette.groundR, palette.groundG, palette.groundB
            )
            terrainBuilder.addQuadUv(
                lxMid0, lyMid0, z0, 1.5f, z0 * 0.045f,
                lxFar0, lyFar0, z0, 4.0f, z0 * 0.045f,
                lxFar1, lyFar1, z1, 4.0f, z1 * 0.045f,
                lxMid1, lyMid1, z1, 1.5f, z1 * 0.045f,
                palette.hillR, palette.hillG, palette.hillB
            )

            // RIGHT (-X) inner bank & outer ocean/lake/valley
            val mile = RoadSpline.mileFromZ(z0)
            val isWaterRight = biome == BiomeRegion.AMBER_COAST ||
                (biome == BiomeRegion.PINEWOOD_VALLEY && mile in 7.2f..18.2f)

            terrainBuilder.addQuadUv(
                rxMid0, ryMid0, z0, 1.5f, z0 * 0.045f,
                cx0 - rightSh0, cy0 - 0.34f, z0, 0f, z0 * 0.045f,
                cx1 - rightSh1, cy1 - 0.34f, z1, 0f, z1 * 0.045f,
                rxMid1, ryMid1, z1, 1.5f, z1 * 0.045f,
                palette.groundR, palette.groundG, palette.groundB
            )

            if (isWaterRight) {
                val waterY0 = cy0 - 2.9f
                val waterY1 = cy1 - 2.9f
                waterBuilder.addQuadUv(
                    rxFar0 - 52f, waterY0, z0, 0f, z0 * 0.035f,
                    rxMid0 + 4f, waterY0, z0, 4.5f, z0 * 0.035f,
                    rxMid1 + 4f, waterY1, z1, 4.5f, z1 * 0.035f,
                    rxFar1 - 52f, waterY1, z1, 0f, z1 * 0.035f,
                    0.16f, 0.38f, 0.52f
                )
            } else {
                terrainBuilder.addQuadUv(
                    rxFar0, ryFar0, z0, 4.0f, z0 * 0.045f,
                    rxMid0, ryMid0, z0, 1.5f, z0 * 0.045f,
                    rxMid1, ryMid1, z1, 1.5f, z1 * 0.045f,
                    rxFar1, ryFar1, z1, 4.0f, z1 * 0.045f,
                    palette.hillR, palette.hillG, palette.hillB
                )
            }
        }

        if (asphaltBuilder.currentFloatCount > asphaltBuffer.capacity()) {
            asphaltBuffer = allocateFloatBuffer(asphaltBuilder.currentFloatCount)
        }
        if (terrainBuilder.currentFloatCount > terrainBuffer.capacity()) {
            terrainBuffer = allocateFloatBuffer(terrainBuilder.currentFloatCount)
        }
        if (waterBuilder.currentFloatCount > waterBuffer.capacity()) {
            waterBuffer = allocateFloatBuffer(waterBuilder.currentFloatCount)
        }
        asphaltVertexCount = asphaltBuilder.copyInto(asphaltBuffer)
        terrainVertexCount = terrainBuilder.copyInto(terrainBuffer)
        waterVertexCount = waterBuilder.copyInto(waterBuffer)
    }

    private fun drawBiomeProps(centerSeg: Int, segLen: Float, quality: GraphicsQuality) {
        val step = when (quality) {
            GraphicsQuality.LOW -> 3
            GraphicsQuality.MEDIUM -> 2
            GraphicsQuality.HIGH -> 1
        }
        val startSeg = (centerSeg - 8).coerceAtLeast(1)
        val endSeg = (centerSeg + quality.drawDistanceSegments - 6)
            .coerceAtMost((RoadSpline.MAX_Z / segLen).toInt() - 2)

        var s = startSeg - (startSeg % step)
        while (s < endSeg) {
            val z = s * segLen
            if (RoadSpline.isBridgeSection(z)) {
                s += step
                continue
            }
            val cx = RoadSpline.roadCenterX(z)
            val biome = RoadSpline.biomeAtZ(z)
            val mile = RoadSpline.mileFromZ(z)

            for (side in -1..1 step 2) {
                val seed = s * 73 + (if (side > 0) 19 else 5)
                val h = hashFloat(seed)
                if (h > 0.74f) continue

                // Skip water side (-X is right!) on Amber Coast & Pinewood Lake
                val skipRightWater = side < 0 && (
                    biome == BiomeRegion.AMBER_COAST ||
                        (biome == BiomeRegion.PINEWOOD_VALLEY && mile in 7.2f..18.2f)
                    )
                if (skipRightWater) continue

                val extraClear = if (side < 0) RoadSpline.pullOffExtraRightWidth(z) else 0f
                val distOut = 10.2f + extraClear + hashFloat(seed + 13) * 28f
                val px = cx + side * distOut
                val py = RoadSpline.terrainHeight(px, z) - 0.25f
                val scale = 0.80f + hashFloat(seed + 29) * 0.72f
                val rotDeg = hashFloat(seed + 41) * 360f

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py, z)
                Matrix.rotateM(modelMatrix, 0, rotDeg, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, scale, scale, scale)

                when (biome) {
                    BiomeRegion.PINEWOOD_VALLEY -> {
                        val mesh = if (h < 0.48f) pineDarkMesh else if (h < 0.65f) pineWarmMesh else rockSlateMesh
                        drawMesh(mesh, modelMatrix)
                    }
                    BiomeRegion.SUNCREST_PASS -> {
                        val mesh = if (h < 0.40f) pineDarkMesh else rockSlateMesh
                        drawMesh(mesh, modelMatrix)
                    }
                    BiomeRegion.AMBER_COAST -> {
                        val mesh = if (h < 0.48f) pineWarmMesh else rockSlateMesh
                        drawMesh(mesh, modelMatrix)
                    }
                    BiomeRegion.RED_MESA -> {
                        val mesh = if (h < 0.34f) cactusMesh else rockMesaMesh
                        if (mesh === rockMesaMesh) {
                            Matrix.scaleM(modelMatrix, 0, 1.5f, 1.9f, 1.5f)
                        }
                        drawMesh(mesh, modelMatrix)
                    }
                    BiomeRegion.HOMEWARD_HOLLOW -> {
                        val mesh = when {
                            h < 0.08f && distOut > 15f -> cabinMesh
                            h < 0.56f -> pineWarmMesh
                            else -> rockSlateMesh
                        }
                        drawMesh(mesh, modelMatrix)
                    }
                }
            }
            s += step
        }
    }

    private fun drawPointsOfInterest(rvZ: Float, isOnFoot: Boolean, nowNanos: Long) {
        val pulse = 0.5f + 0.5f * sin((nowNanos / 1_000_000_000.0) * 3.0).toFloat()
        for (poi in NarrativeCatalog.pointsOfInterest) {
            val pz = RoadSpline.zFromMile(poi.mile)
            if (abs(pz - rvZ) > 280f) continue
            val cx = RoadSpline.roadCenterX(pz)
            // Place cabins on the bluff/left (+X) on Amber Coast so they don't float over ocean,
            // and on the cozy curbside pull-off right (-X) elsewhere.
            val side = if (poi.biome == BiomeRegion.AMBER_COAST) 1f else -1f
            val px = cx + side * 13.5f
            val py = RoadSpline.terrainHeight(px, pz)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, py, pz)
            when (poi.kind) {
                PoiKind.CAFE, PoiKind.FUEL_STOP, PoiKind.HOME -> {
                    Matrix.rotateM(modelMatrix, 0, if (side > 0) -90f else 90f, 0f, 1f, 0f)
                    drawMesh(cabinMesh, modelMatrix)
                }
                PoiKind.CAMPSITE -> drawMesh(campfireMesh, modelMatrix)
                PoiKind.VIEWPOINT, PoiKind.LANDMARK -> drawMesh(rockSlateMesh, modelMatrix)
            }

            if (isOnFoot || abs(pz - rvZ) < 75f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, px, py + 2.8f + pulse * 0.45f, pz)
                Matrix.rotateM(modelMatrix, 0, (nowNanos / 18_000_000L % 360L).toFloat(), 0f, 1f, 0f)
                drawMesh(markerMesh, modelMatrix)
            }
        }
    }

    private fun drawRain(camX: Float, camY: Float, camZ: Float, dt: Float, intensity: Float, count: Int) {
        rainClock += dt * 25f
        val activeCount = (count * intensity).toInt().coerceIn(20, maxRainParticles)
        rainBuffer.position(0)
        for (i in 0 until activeCount) {
            val baseX = rainPositions[i * 3]
            val baseY = rainPositions[i * 3 + 1]
            val baseZ = rainPositions[i * 3 + 2]
            val yDrop = ((baseY - rainClock) % 18f + 18f) % 18f - 3f
            val x = camX + baseX
            val y = camY + yDrop
            val z = camZ + baseZ
            rainBuffer.put(x); rainBuffer.put(y); rainBuffer.put(z)
            rainBuffer.put(0f); rainBuffer.put(1f); rainBuffer.put(0f)
            rainBuffer.put(0f); rainBuffer.put(0f)
            rainBuffer.put(0.80f); rainBuffer.put(0.88f); rainBuffer.put(0.96f)

            rainBuffer.put(x - 0.09f); rainBuffer.put(y - 0.98f); rainBuffer.put(z)
            rainBuffer.put(0f); rainBuffer.put(1f); rainBuffer.put(0f)
            rainBuffer.put(0f); rainBuffer.put(1f)
            rainBuffer.put(0.66f); rainBuffer.put(0.76f); rainBuffer.put(0.90f)
        }
        rainBuffer.position(0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        bindVertexAttributes(rainBuffer)
        GLES20.glLineWidth(2.0f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, activeCount * 2)
        unbindVertexAttributes()
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawMesh(mesh: MeshData, model: FloatArray) {
        drawBuffer(mesh.buffer, mesh.vertexCount, model)
    }

    private fun drawBuffer(buffer: FloatBuffer, vertexCount: Int, model: FloatArray) {
        if (vertexCount <= 0) return
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, model, 0)
        bindVertexAttributes(buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        unbindVertexAttributes()
    }

    private fun bindVertexAttributes(buffer: FloatBuffer) {
        val stride = FLOATS_PER_VERTEX * 4
        if (aPosLoc >= 0) {
            buffer.position(0)
            GLES20.glEnableVertexAttribArray(aPosLoc)
            GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (aNormalLoc >= 0) {
            buffer.position(3)
            GLES20.glEnableVertexAttribArray(aNormalLoc)
            GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (aUvLoc >= 0) {
            buffer.position(6)
            GLES20.glEnableVertexAttribArray(aUvLoc)
            GLES20.glVertexAttribPointer(aUvLoc, 2, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (aColorLoc >= 0) {
            buffer.position(8)
            GLES20.glEnableVertexAttribArray(aColorLoc)
            GLES20.glVertexAttribPointer(aColorLoc, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
    }

    private fun unbindVertexAttributes() {
        if (aPosLoc >= 0) GLES20.glDisableVertexAttribArray(aPosLoc)
        if (aNormalLoc >= 0) GLES20.glDisableVertexAttribArray(aNormalLoc)
        if (aUvLoc >= 0) GLES20.glDisableVertexAttribArray(aUvLoc)
        if (aColorLoc >= 0) GLES20.glDisableVertexAttribArray(aColorLoc)
    }

    private fun allocateFloatBuffer(floatCount: Int): FloatBuffer =
        ByteBuffer.allocateDirect(floatCount * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

    private data class BiomePalette(
        val shoulderR: Float, val shoulderG: Float, val shoulderB: Float,
        val groundR: Float, val groundG: Float, val groundB: Float,
        val hillR: Float, val hillG: Float, val hillB: Float
    )

    private fun biomePalette(biome: BiomeRegion): BiomePalette = when (biome) {
        BiomeRegion.PINEWOOD_VALLEY -> BiomePalette(
            0.42f, 0.37f, 0.30f,
            0.24f, 0.39f, 0.23f,
            0.18f, 0.30f, 0.20f
        )
        BiomeRegion.SUNCREST_PASS -> BiomePalette(
            0.50f, 0.48f, 0.45f,
            0.39f, 0.41f, 0.37f,
            0.46f, 0.47f, 0.51f
        )
        BiomeRegion.AMBER_COAST -> BiomePalette(
            0.66f, 0.57f, 0.44f,
            0.44f, 0.49f, 0.36f,
            0.34f, 0.40f, 0.34f
        )
        BiomeRegion.RED_MESA -> BiomePalette(
            0.74f, 0.50f, 0.33f,
            0.80f, 0.52f, 0.34f,
            0.68f, 0.36f, 0.24f
        )
        BiomeRegion.HOMEWARD_HOLLOW -> BiomePalette(
            0.52f, 0.45f, 0.34f,
            0.38f, 0.52f, 0.28f,
            0.30f, 0.43f, 0.25f
        )
    }

    private data class AtmosphereColors(
        val skyTopR: Float, val skyTopG: Float, val skyTopB: Float,
        val skyHorizR: Float, val skyHorizG: Float, val skyHorizB: Float,
        val fogR: Float, val fogG: Float, val fogB: Float,
        val lightR: Float, val lightG: Float, val lightB: Float,
        val ambR: Float, val ambG: Float, val ambB: Float,
        val sunDirX: Float, val sunDirY: Float, val sunDirZ: Float,
        val sunScreenX: Float, val sunScreenY: Float,
        val sunDiscR: Float, val sunDiscG: Float, val sunDiscB: Float,
        val fogDensity: Float,
        val nightFactor: Float
    )

    private fun computeAtmosphere(hour: Float, weather: WeatherType, flash: Float): AtmosphereColors {
        val h = ((hour % 24f) + 24f) % 24f
        fun lerp3(a: FloatArray, b: FloatArray, t: Float): FloatArray {
            val k = t.coerceIn(0f, 1f)
            return floatArrayOf(
                a[0] + (b[0] - a[0]) * k,
                a[1] + (b[1] - a[1]) * k,
                a[2] + (b[2] - a[2]) * k
            )
        }

        val nightTop = floatArrayOf(0.04f, 0.07f, 0.14f)
        val nightHoriz = floatArrayOf(0.11f, 0.16f, 0.25f)
        val dawnTop = floatArrayOf(0.24f, 0.35f, 0.56f)
        val dawnHoriz = floatArrayOf(0.95f, 0.63f, 0.40f)
        val dayTop = floatArrayOf(0.22f, 0.50f, 0.78f)
        val dayHoriz = floatArrayOf(0.76f, 0.84f, 0.90f)
        val goldenTop = floatArrayOf(0.25f, 0.34f, 0.54f)
        val goldenHoriz = floatArrayOf(0.96f, 0.59f, 0.30f)
        val duskTop = floatArrayOf(0.11f, 0.14f, 0.26f)
        val duskHoriz = floatArrayOf(0.56f, 0.33f, 0.32f)

        val (top, horiz, nightFactor) = when {
            h < 5.0f -> Triple(nightTop, nightHoriz, 1.0f)
            h < 7.5f -> {
                val t = (h - 5.0f) / 2.5f
                Triple(lerp3(nightTop, dawnTop, t), lerp3(nightHoriz, dawnHoriz, t), 1f - t)
            }
            h < 10.5f -> {
                val t = (h - 7.5f) / 3.0f
                Triple(lerp3(dawnTop, dayTop, t), lerp3(dawnHoriz, dayHoriz, t), 0f)
            }
            h < 15.5f -> Triple(dayTop, dayHoriz, 0f)
            h < 18.2f -> {
                val t = (h - 15.5f) / 2.7f
                Triple(lerp3(dayTop, goldenTop, t), lerp3(dayHoriz, goldenHoriz, t), 0f)
            }
            h < 20.3f -> {
                val t = (h - 18.2f) / 2.1f
                Triple(lerp3(goldenTop, duskTop, t), lerp3(goldenHoriz, duskHoriz, t), t * 0.7f)
            }
            h < 21.8f -> {
                val t = (h - 20.3f) / 1.5f
                Triple(lerp3(duskTop, nightTop, t), lerp3(duskHoriz, nightHoriz, t), 0.7f + t * 0.3f)
            }
            else -> Triple(nightTop, nightHoriz, 1.0f)
        }

        val stormMute = when (weather) {
            WeatherType.CLEAR -> 0f
            WeatherType.MISTY -> 0.24f
            WeatherType.OVERCAST -> 0.42f
            WeatherType.RAIN -> 0.58f
            WeatherType.STORM -> 0.74f
        }
        val slate = floatArrayOf(
            0.32f * (1f - nightFactor * 0.65f),
            0.38f * (1f - nightFactor * 0.65f),
            0.46f * (1f - nightFactor * 0.6f)
        )
        val finalTop = lerp3(top, slate, stormMute)
        val finalHoriz = lerp3(horiz, slate, stormMute * 0.85f)

        val sunAngle = RoadSpline.skySunAngleRad(h)
        val sunY = sin(sunAngle).coerceAtLeast(0.18f)
        val sunX = cos(sunAngle) * 0.55f
        val sunZ = 0.72f

        val lightStrength = (1f - nightFactor * 0.70f) * (1f - stormMute * 0.42f) + flash * 0.6f
        val lightR = (finalHoriz[0] * 0.52f + 0.50f) * lightStrength
        val lightG = (finalHoriz[1] * 0.52f + 0.48f) * lightStrength
        val lightB = (finalHoriz[2] * 0.48f + 0.42f) * lightStrength

        val ambScale = 0.38f * (1f - nightFactor * 0.56f) + flash * 0.3f
        val ambR = (finalTop[0] * 0.5f + finalHoriz[0] * 0.5f) * ambScale + 0.09f
        val ambG = (finalTop[1] * 0.5f + finalHoriz[1] * 0.5f) * ambScale + 0.10f
        val ambB = (finalTop[2] * 0.5f + finalHoriz[2] * 0.5f) * ambScale + 0.14f

        val sunScreenX = 0.5f + cos(sunAngle) * 0.28f
        val sunScreenY = (0.49f + sin(sunAngle) * 0.35f).coerceIn(0.42f, 0.86f)

        return AtmosphereColors(
            skyTopR = (finalTop[0] + flash * 0.35f).coerceAtMost(1f),
            skyTopG = (finalTop[1] + flash * 0.38f).coerceAtMost(1f),
            skyTopB = (finalTop[2] + flash * 0.42f).coerceAtMost(1f),
            skyHorizR = (finalHoriz[0] + flash * 0.3f).coerceAtMost(1f),
            skyHorizG = (finalHoriz[1] + flash * 0.32f).coerceAtMost(1f),
            skyHorizB = (finalHoriz[2] + flash * 0.35f).coerceAtMost(1f),
            fogR = finalHoriz[0],
            fogG = finalHoriz[1],
            fogB = finalHoriz[2],
            lightR = lightR,
            lightG = lightG,
            lightB = lightB,
            ambR = ambR,
            ambG = ambG,
            ambB = ambB,
            sunDirX = sunX,
            sunDirY = sunY,
            sunDirZ = sunZ,
            sunScreenX = sunScreenX,
            sunScreenY = sunScreenY,
            sunDiscR = if (nightFactor > 0.6f) 0.86f else 1.0f,
            sunDiscG = if (nightFactor > 0.6f) 0.90f else 0.88f,
            sunDiscB = if (nightFactor > 0.6f) 0.98f else 0.64f,
            fogDensity = weather.fogDensity,
            nightFactor = nightFactor
        )
    }

    private fun hashFloat(seed: Int): Float {
        var x = seed
        x = (x shl 13) xor x
        val t = (x * (x * x * 15731 + 789221) + 1376312589) and 0x7fffffff
        return t.toFloat() / 0x7fffffff.toFloat()
    }

    private fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vShader)
        GLES20.glAttachShader(prog, fShader)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val WORLD_VERTEX_SHADER = """
            uniform mat4 uMVP;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            attribute vec3 aColor;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vec3 transformedNormal = (uModel * vec4(aNormal, 0.0)).xyz;
                vNormal = length(transformedNormal) > 0.0001 ? normalize(transformedNormal) : vec3(0.0, 1.0, 0.0);
                vUv = aUv;
                vColor = aColor;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val WORLD_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec2 uUvOffset;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform int uFilterMode;
            uniform float uSpecStrength;
            uniform float uShininess;
            uniform float uReflectStrength;
            uniform vec3 uSkyBounce;
            uniform float uAlpha;
            varying vec3 vNormal;
            varying vec2 vUv;
            varying vec3 vColor;
            varying vec3 vWorldPos;
            void main() {
                vec4 texSample = texture2D(uTex, vUv + uUvOffset);
                float outAlpha = texSample.a * uAlpha;
                if (outAlpha < 0.02) discard;

                vec3 albedo = texSample.rgb * vColor;
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCamPos - vWorldPos);
                vec3 h = normalize(l + v);

                float diff = max(dot(n, l), 0.0);
                float wrapDiff = max((dot(n, l) + 0.30) / 1.30, 0.0);
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 hemiAmb = mix(uAmbientColor * 0.72, uAmbientColor * 1.15, hemi);

                // Blinn-Phong specular + Fresnel sky reflection for glass, wet road & water
                float spec = pow(max(dot(n, h), 0.0001), max(uShininess, 1.0)) * uSpecStrength;
                float fresnel = pow(max(1.0 - max(dot(n, v), 0.0), 0.0001), 3.0) * uReflectStrength;

                vec3 lit = albedo * (hemiAmb + uLightColor * (diff * 0.68 + wrapDiff * 0.32))
                         + uLightColor * spec
                         + uSkyBounce * fresnel;

                float dist = length(vWorldPos - uCamPos);
                float fogFactor = clamp(1.0 - exp(-pow(max(dist * uFogDensity, 0.0001), 1.65)), 0.0, 1.0);
                vec3 finalColor = mix(lit, uFogColor, fogFactor);

                if (uFilterMode == 1) {
                    finalColor = vec3(finalColor.r * 1.12 + 0.03, finalColor.g * 1.02, finalColor.b * 0.86);
                } else if (uFilterMode == 2) {
                    finalColor = mix(finalColor, vec3(0.54, 0.47, 0.38), 0.16);
                    finalColor = vec3(finalColor.r * 1.05, finalColor.g * 0.98, finalColor.b * 0.90);
                } else if (uFilterMode == 3) {
                    float lum = dot(finalColor, vec3(0.299, 0.587, 0.114));
                    finalColor = vec3(lum * 0.96, lum * 0.94, lum * 1.02);
                }
                gl_FragColor = vec4(clamp(finalColor, 0.0, 1.0), outAlpha);
            }
        """

        private const val SKY_VERTEX_SHADER = """
            attribute vec2 aPos;
            varying vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.999, 1.0);
            }
        """

        private const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uZenith;
            uniform vec3 uHorizon;
            uniform vec2 uSunPos;
            uniform vec3 uSunColor;
            uniform float uNightFactor;
            uniform int uFilterMode;
            uniform float uTime;
            uniform float uCloudCover;
            varying vec2 vUv;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(hash(i + vec2(0.0, 0.0)), hash(i + vec2(1.0, 0.0)), u.x),
                    mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x),
                    u.y
                );
            }

            float fbm(vec2 p) {
                float v = 0.0;
                float a = 0.52;
                for (int i = 0; i < 3; i++) {
                    v += a * vnoise(p);
                    p = p * 2.05 + vec2(3.7, 1.9);
                    a *= 0.48;
                }
                return v;
            }

            void main() {
                float h = clamp((vUv.y - 0.34) / 0.66, 0.0, 1.0);
                vec3 sky = mix(uHorizon, uZenith, pow(max(h, 0.0001), 0.66));

                // Sun / Moon disc & warm atmospheric scatter halo
                vec2 aspectUv = vec2(vUv.x * 1.75, vUv.y);
                vec2 aspectSun = vec2(uSunPos.x * 1.75, uSunPos.y);
                float d = length(aspectUv - aspectSun);
                float disc = smoothstep(0.062, 0.040, d);
                float glow = exp(-d * 4.8) * 0.48;
                sky += uSunColor * (disc * 0.92 + glow);

                // Soft drifting procedural clouds above the horizon
                if (vUv.y > 0.44) {
                    vec2 cloudUv = vec2(vUv.x * 4.2 + uTime * 0.008, (vUv.y - 0.44) * 7.5);
                    float c = fbm(cloudUv);
                    float threshold = 0.66 - uCloudCover * 0.34;
                    float cloudMask = smoothstep(threshold, threshold + 0.24, c) * smoothstep(0.44, 0.58, vUv.y);
                    vec3 cloudCol = mix(uHorizon * 1.08, uSunColor * 0.95, 0.35 * (1.0 - uNightFactor));
                    cloudCol *= (1.0 - uNightFactor * 0.68);
                    sky = mix(sky, cloudCol, cloudMask * 0.62);
                }

                // Distant layered mountain ridge silhouettes along horizon
                float ridgeFar = 0.455 + 0.048 * sin(vUv.x * 5.8 + 0.7) + 0.025 * sin(vUv.x * 14.5);
                if (vUv.y < ridgeFar && vUv.y > 0.36) {
                    vec3 farCol = mix(uHorizon, uZenith * 0.55, 0.42);
                    sky = mix(sky, farCol, smoothstep(ridgeFar, ridgeFar - 0.008, vUv.y) * 0.68);
                }
                float ridgeNear = 0.425 + 0.032 * sin(vUv.x * 8.4 + 2.1) + 0.014 * cos(vUv.x * 19.0);
                if (vUv.y < ridgeNear && vUv.y > 0.35) {
                    vec3 nearCol = mix(uHorizon * 0.72, uZenith * 0.38, 0.55);
                    sky = mix(sky, nearCol, smoothstep(ridgeNear, ridgeNear - 0.006, vUv.y) * 0.78);
                }

                // Twinkling stars at night
                if (uNightFactor > 0.25 && vUv.y > 0.50) {
                    vec2 cell = floor(vUv * vec2(128.0, 76.0));
                    float starHash = hash(cell);
                    if (starHash > 0.991) {
                        float twinkle = 0.7 + 0.3 * sin(uTime * 2.5 + starHash * 40.0);
                        sky += vec3(0.88, 0.92, 1.0) * uNightFactor * twinkle * (vUv.y - 0.48);
                    }
                }

                if (uFilterMode == 1) {
                    sky = vec3(sky.r * 1.12 + 0.03, sky.g * 1.02, sky.b * 0.86);
                } else if (uFilterMode == 2) {
                    sky = mix(sky, vec3(0.54, 0.47, 0.38), 0.16);
                } else if (uFilterMode == 3) {
                    float lum = dot(sky, vec3(0.299, 0.587, 0.114));
                    sky = vec3(lum * 0.96, lum * 0.94, lum * 1.02);
                }
                gl_FragColor = vec4(clamp(sky, 0.0, 1.0), 1.0);
            }
        """
    }
}
