package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex format: [x, y, z, nx, ny, nz, u, v, r, g, b] = 11 floats per vertex.
 */
const val FLOATS_PER_VERTEX = 11

class MeshData(
    val buffer: FloatBuffer,
    val vertexCount: Int
)

class MeshBuilder(initialFloats: Int = 4096) {
    private var data = FloatArray(initialFloats)
    private var size = 0

    fun clear() {
        size = 0
    }

    private fun ensureCapacity(extra: Int) {
        if (size + extra > data.size) {
            data = data.copyOf((data.size * 2).coerceAtLeast(size + extra))
        }
    }

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        data[size++] = x
        data[size++] = y
        data[size++] = z
        data[size++] = nx
        data[size++] = ny
        data[size++] = nz
        data[size++] = u
        data[size++] = v
        data[size++] = r
        data[size++] = g
        data[size++] = b
    }

    fun addTriangleUv(
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        addVertex(x1, y1, z1, nx, ny, nz, u1, v1, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, u2, v2, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, u3, v3, r, g, b)
    }

    fun addQuadUv(
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        x4: Float, y4: Float, z4: Float, u4: Float, v4: Float,
        r: Float, g: Float, b: Float
    ) {
        addTriangleUv(x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, r, g, b)
        addTriangleUv(x1, y1, z1, u1, v1, x3, y3, z3, u3, v3, x4, y4, z4, u4, v4, r, g, b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float
    ) {
        addQuadUv(
            x1, y1, z1, 0f, 0f,
            x2, y2, z2, 1f, 0f,
            x3, y3, z3, 1f, 1f,
            x4, y4, z4, 0f, 1f,
            r, g, b
        )
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        hx: Float, hy: Float, hz: Float,
        r: Float, g: Float, b: Float
    ) {
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r * 1.05f, g * 1.05f, b * 1.05f)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.72f, g * 0.72f, b * 0.72f)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r * 0.96f, g * 0.96f, b * 0.96f)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.88f, g * 0.88f, b * 0.88f)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.92f, g * 0.92f, b * 0.92f)
    }

    /**
     * Tapered trapezoidal prism for aerodynamic sloped hoods, rounded roofs, and windshields.
     */
    fun addSlopedBox(
        cx: Float, yBottom: Float, yTop: Float,
        zBackBot: Float, zFrontBot: Float,
        zBackTop: Float, zFrontTop: Float,
        halfWBot: Float, halfWTop: Float,
        r: Float, g: Float, b: Float
    ) {
        val lxB = cx - halfWBot; val rxB = cx + halfWBot
        val lxT = cx - halfWTop; val rxT = cx + halfWTop
        // Top
        addQuad(lxT, yTop, zBackTop, lxT, yTop, zFrontTop, rxT, yTop, zFrontTop, rxT, yTop, zBackTop, r * 1.05f, g * 1.05f, b * 1.05f)
        // Bottom
        addQuad(lxB, yBottom, zBackBot, rxB, yBottom, zBackBot, rxB, yBottom, zFrontBot, lxB, yBottom, zFrontBot, r * 0.72f, g * 0.72f, b * 0.72f)
        // Front (+Z)
        addQuad(lxB, yBottom, zFrontBot, rxB, yBottom, zFrontBot, rxT, yTop, zFrontTop, lxT, yTop, zFrontTop, r * 0.98f, g * 0.98f, b * 0.98f)
        // Back (-Z)
        addQuad(rxB, yBottom, zBackBot, lxB, yBottom, zBackBot, lxT, yTop, zBackTop, rxT, yTop, zBackTop, r * 0.88f, g * 0.88f, b * 0.88f)
        // Left (+X)
        addQuad(rxB, yBottom, zFrontBot, rxB, yBottom, zBackBot, rxT, yTop, zBackTop, rxT, yTop, zFrontTop, r * 0.93f, g * 0.93f, b * 0.93f)
        // Right (-X)
        addQuad(lxB, yBottom, zBackBot, lxB, yBottom, zFrontBot, lxT, yTop, zFrontTop, lxT, yTop, zBackTop, r * 0.93f, g * 0.93f, b * 0.93f)
    }

    fun addCone(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cx + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val z1 = cz + sin(a1) * radius
            addTriangleUv(
                x0, baseY, z0, i.toFloat() / segments, 0f,
                cx, topY, cz, (i + 0.5f) / segments, 1f,
                x1, baseY, z1, (i + 1f) / segments, 0f,
                r, g, b
            )
        }
    }

    fun addCylinderY(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val bx0 = cx + cos(a0) * radiusBottom
            val bz0 = cz + sin(a0) * radiusBottom
            val bx1 = cx + cos(a1) * radiusBottom
            val bz1 = cz + sin(a1) * radiusBottom
            val tx0 = cx + cos(a0) * radiusTop
            val tz0 = cz + sin(a0) * radiusTop
            val tx1 = cx + cos(a1) * radiusTop
            val tz1 = cz + sin(a1) * radiusTop
            val u0 = i.toFloat() / segments
            val u1 = (i + 1f) / segments
            addQuadUv(
                bx0, baseY, bz0, u0, 0f,
                tx0, topY, tz0, u0, 1f,
                tx1, topY, tz1, u1, 1f,
                bx1, baseY, bz1, u1, 0f,
                r, g, b
            )
        }
    }

    /**
     * Horizontal cylinder along the X axis (used for realistic multi-segment rotating wheels).
     */
    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        halfWidth: Float, radius: Float, segments: Int,
        r: Float, g: Float, b: Float,
        capR: Float, capG: Float, capB: Float
    ) {
        val xL = cx - halfWidth
        val xR = cx + halfWidth
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val y0 = cy + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius
            val z1 = cz + sin(a1) * radius
            val u0 = i.toFloat() / segments
            val u1 = (i + 1f) / segments
            // Tread band
            addQuadUv(
                xL, y0, z0, u0, 0f,
                xR, y0, z0, u0, 1f,
                xR, y1, z1, u1, 1f,
                xL, y1, z1, u1, 0f,
                r, g, b
            )
            // Left cap (-X)
            addTriangleUv(
                xL, cy, cz, 0.5f, 0.5f,
                xL, y1, z1, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f,
                xL, y0, z0, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f,
                capR, capG, capB
            )
            // Right cap (+X)
            addTriangleUv(
                xR, cy, cz, 0.5f, 0.5f,
                xR, y0, z0, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f,
                xR, y1, z1, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f,
                capR, capG, capB
            )
        }
    }

    /**
     * Cylinder along Z axis (used for rear-mounted spare tire).
     */
    fun addCylinderZ(
        cx: Float, cy: Float, cz: Float,
        halfDepth: Float, radius: Float, segments: Int,
        r: Float, g: Float, b: Float,
        capR: Float, capG: Float, capB: Float
    ) {
        val z0 = cz - halfDepth
        val z1 = cz + halfDepth
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cx + cos(a0) * radius
            val y0 = cy + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val y1 = cy + sin(a1) * radius
            addQuad(x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1, r, g, b)
            addTriangleUv(cx, cy, z0, 0.5f, 0.5f, x1, y1, z0, 0f, 0f, x0, y0, z0, 1f, 0f, capR, capG, capB)
            addTriangleUv(cx, cy, z1, 0.5f, 0.5f, x0, y0, z1, 0f, 0f, x1, y1, z1, 1f, 0f, capR, capG, capB)
        }
    }

    fun build(): MeshData {
        val bb = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, size)
        fb.position(0)
        return MeshData(fb, size / FLOATS_PER_VERTEX)
    }

    fun copyInto(target: FloatBuffer): Int {
        target.position(0)
        target.put(data, 0, size)
        target.position(0)
        return size / FLOATS_PER_VERTEX
    }

    val currentFloatCount: Int get() = size
}

object World3DMeshCatalog {

    /**
     * Sculpted realistic Class-C camper RV body: arched fiberglass roof, sloped cab hood,
     * wheel arches, terracotta & amber touring stripes, side awning on curbside (-X),
     * rear ladder, cylindrical spare tyre, chrome bumpers, and side mirrors.
     * Wheels are rendered separately with real spin + front-axle steering!
     */
    fun buildRvBody(): MeshData {
        val mb = MeshBuilder(8192)

        // Underbody frame & rocker skirt (satin charcoal steel)
        mb.addSlopedBox(0f, 0.42f, 0.68f, -2.92f, 3.16f, -2.96f, 3.24f, 1.04f, 1.13f, 0.17f, 0.19f, 0.22f)

        // Wheel-well fender flares (4 sculpted arches)
        val archCoords = listOf(-1.14f to 2.02f, 1.14f to 2.02f, -1.14f to -1.62f, 1.14f to -1.62f)
        for ((ax, az) in archCoords) {
            mb.addBox(ax, 0.86f, az, 0.08f, 0.08f, 0.56f, 0.24f, 0.25f, 0.28f)
        }

        // Main lower camper body (warm vintage fiberglass cream, slightly flared)
        mb.addSlopedBox(0f, 0.68f, 1.28f, -2.94f, 2.24f, -2.94f, 2.26f, 1.14f, 1.20f, 0.94f, 0.90f, 0.80f)

        // Retro terracotta touring stripe + gold pinstripe
        mb.addBox(0f, 1.38f, -0.34f, 1.215f, 0.13f, 2.58f, 0.78f, 0.34f, 0.20f)
        mb.addBox(0f, 1.54f, -0.34f, 1.215f, 0.045f, 2.58f, 0.90f, 0.60f, 0.24f)

        // Upper camper hull tapering gently toward the roof line
        mb.addSlopedBox(0f, 1.56f, 2.52f, -2.93f, 2.20f, -2.86f, 2.24f, 1.20f, 1.14f, 0.96f, 0.92f, 0.84f)

        // Arched aerodynamic roof crown (two beveled tiers for curved silhouette)
        mb.addSlopedBox(0f, 2.52f, 2.68f, -2.84f, 2.38f, -2.70f, 2.48f, 1.12f, 0.94f, 0.93f, 0.90f, 0.83f)

        // Curved over-cab sleeping bunk sweeping forward above the windshield
        mb.addSlopedBox(0f, 2.06f, 2.56f, 2.05f, 2.86f, 2.10f, 2.68f, 1.15f, 1.06f, 0.95f, 0.91f, 0.82f)
        mb.addSlopedBox(0f, 2.18f, 2.48f, 2.72f, 3.04f, 2.62f, 2.84f, 1.08f, 0.96f, 0.94f, 0.90f, 0.81f)
        // Terracotta nose accent across bunk
        mb.addBox(0f, 2.22f, 2.88f, 1.00f, 0.07f, 0.08f, 0.78f, 0.34f, 0.20f)

        // Aerodynamic sloped front van hood & nose cone
        mb.addSlopedBox(0f, 0.72f, 1.38f, 2.20f, 3.36f, 2.26f, 3.20f, 1.10f, 1.04f, 0.94f, 0.89f, 0.79f)
        mb.addSlopedBox(0f, 1.36f, 1.54f, 2.18f, 3.16f, 2.20f, 2.74f, 1.05f, 1.01f, 0.95f, 0.90f, 0.80f)

        // Cab A-pillars & frame flanking the windshield
        mb.addSlopedBox(-1.02f, 1.48f, 2.12f, 2.05f, 2.46f, 2.05f, 2.28f, 0.09f, 0.08f, 0.90f, 0.86f, 0.77f)
        mb.addSlopedBox(1.02f, 1.48f, 2.12f, 2.05f, 2.46f, 2.05f, 2.28f, 0.09f, 0.08f, 0.90f, 0.86f, 0.77f)

        // Front chrome grille surround, radiator slats & heavy touring bumper
        mb.addBox(0f, 1.06f, 3.35f, 0.74f, 0.19f, 0.06f, 0.78f, 0.80f, 0.84f)
        mb.addBox(0f, 1.06f, 3.38f, 0.66f, 0.14f, 0.04f, 0.18f, 0.20f, 0.23f)
        mb.addBox(0f, 0.62f, 3.42f, 1.14f, 0.11f, 0.12f, 0.76f, 0.79f, 0.83f)

        // Rear steel bumper + cylindrical spare tyre + chrome access ladder
        mb.addBox(0f, 0.62f, -3.04f, 1.16f, 0.11f, 0.11f, 0.72f, 0.75f, 0.78f)
        mb.addCylinderZ(0.22f, 1.24f, -3.08f, 0.15f, 0.44f, 14, 0.14f, 0.15f, 0.17f, 0.86f, 0.81f, 0.70f)
        // Rear ladder rails (left rear +X)
        mb.addBox(0.84f, 1.64f, -2.98f, 0.03f, 0.92f, 0.04f, 0.72f, 0.74f, 0.78f)
        mb.addBox(0.54f, 1.64f, -2.98f, 0.03f, 0.92f, 0.04f, 0.72f, 0.74f, 0.78f)
        for (rung in 0..4) {
            mb.addBox(0.69f, 0.94f + rung * 0.35f, -2.98f, 0.15f, 0.025f, 0.03f, 0.72f, 0.74f, 0.78f)
        }

        // Rolled canvas awning along curbside right (-X) upper roofline
        mb.addBox(-1.22f, 2.40f, -0.45f, 0.08f, 0.09f, 1.95f, 0.76f, 0.62f, 0.42f)
        // Cabin entry door on curbside right (-X)
        mb.addBox(-1.205f, 1.48f, 0.72f, 0.025f, 0.76f, 0.40f, 0.86f, 0.82f, 0.72f)
        mb.addBox(-1.23f, 1.38f, 0.44f, 0.03f, 0.04f, 0.09f, 0.25f, 0.27f, 0.30f) // Door handle

        // Roof AC shroud, solar panel & rear cargo rack
        mb.addSlopedBox(0f, 2.66f, 2.88f, -1.05f, 0.15f, -0.92f, 0.02f, 0.54f, 0.46f, 0.90f, 0.89f, 0.85f)
        mb.addBox(0f, 2.71f, 0.85f, 0.62f, 0.03f, 0.45f, 0.16f, 0.22f, 0.34f) // Solar panel
        mb.addBox(0f, 2.72f, -2.05f, 0.88f, 0.05f, 0.62f, 0.46f, 0.44f, 0.42f)

        // Side mirrors on metallic support brackets
        for (s in listOf(-1f, 1f)) {
            mb.addBox(s * 1.18f, 1.62f, 2.22f, 0.14f, 0.025f, 0.025f, 0.68f, 0.70f, 0.74f)
            mb.addBox(s * 1.32f, 1.66f, 2.22f, 0.045f, 0.17f, 0.07f, 0.20f, 0.22f, 0.25f)
        }

        // Front headlights & amber turn signals
        mb.addBox(-0.88f, 1.08f, 3.36f, 0.15f, 0.12f, 0.05f, 1.00f, 0.95f, 0.78f)
        mb.addBox(0.88f, 1.08f, 3.36f, 0.15f, 0.12f, 0.05f, 1.00f, 0.95f, 0.78f)
        mb.addBox(-0.98f, 0.92f, 3.34f, 0.09f, 0.05f, 0.05f, 0.96f, 0.58f, 0.14f)
        mb.addBox(0.98f, 0.92f, 3.34f, 0.09f, 0.05f, 0.05f, 0.96f, 0.58f, 0.14f)

        // Rear brake & tail lamps
        mb.addBox(-0.92f, 1.16f, -2.96f, 0.16f, 0.12f, 0.05f, 0.92f, 0.18f, 0.14f)
        mb.addBox(0.92f, 1.16f, -2.96f, 0.16f, 0.12f, 0.05f, 0.92f, 0.18f, 0.14f)

        return mb.build()
    }

    /**
     * Reflective glass windshield & cab side windows (drawn with glossy specular reflections).
     */
    fun buildRvWindshield(): MeshData {
        val mb = MeshBuilder(1024)
        // Sloped front panoramic windshield
        mb.addSlopedBox(0f, 1.50f, 2.08f, 2.22f, 2.66f, 2.18f, 2.34f, 0.96f, 0.95f, 0.16f, 0.25f, 0.34f)
        // Cab left & right side door windows
        mb.addBox(-1.12f, 1.76f, 1.78f, 0.03f, 0.26f, 0.42f, 0.15f, 0.23f, 0.31f)
        mb.addBox(1.12f, 1.76f, 1.78f, 0.03f, 0.26f, 0.42f, 0.15f, 0.23f, 0.31f)
        return mb.build()
    }

    /**
     * Separate 14-segment realistic cylindrical wheel (dark rubber tire + alloy rim + lug center)
     * centered at origin so the renderer can spin and steer each wheel individually!
     */
    fun buildRvWheel(): MeshData {
        val mb = MeshBuilder(2048)
        // Outer rubber tire
        mb.addCylinderX(0f, 0f, 0f, 0.18f, 0.44f, 14, 0.12f, 0.13f, 0.15f, 0.17f, 0.18f, 0.20f)
        // Alloy steel rim
        mb.addCylinderX(0f, 0f, 0f, 0.195f, 0.24f, 12, 0.68f, 0.70f, 0.74f, 0.80f, 0.81f, 0.84f)
        // Center hub cap + visual spokes so spin is clearly visible while driving
        mb.addCylinderX(0f, 0f, 0f, 0.21f, 0.09f, 8, 0.32f, 0.34f, 0.38f, 0.42f, 0.44f, 0.48f)
        mb.addBox(0f, 0f, 0f, 0.205f, 0.21f, 0.035f, 0.56f, 0.58f, 0.62f)
        mb.addBox(0f, 0f, 0f, 0.205f, 0.035f, 0.21f, 0.56f, 0.58f, 0.62f)
        return mb.build()
    }

    /**
     * Warm amber RV camper windows (lit when interior lights are ON, reflective dark tint when OFF).
     */
    fun buildRvWindows(lit: Boolean): MeshData {
        val mb = MeshBuilder(1024)
        val r = if (lit) 1.00f else 0.16f
        val g = if (lit) 0.78f else 0.23f
        val b = if (lit) 0.42f else 0.30f
        // Driver side (+X) camper windows
        mb.addBox(1.205f, 1.98f, -0.88f, 0.025f, 0.28f, 0.96f, r, g, b)
        mb.addBox(1.205f, 1.98f, 0.82f, 0.025f, 0.28f, 0.46f, r, g, b)
        // Curbside (-X) camper window + door window
        mb.addBox(-1.205f, 1.98f, -0.95f, 0.025f, 0.28f, 0.88f, r, g, b)
        mb.addBox(-1.215f, 1.94f, 0.72f, 0.025f, 0.22f, 0.25f, r, g, b)
        // Rear window
        mb.addBox(0f, 2.02f, -2.93f, 0.68f, 0.26f, 0.03f, r, g, b)
        return mb.build()
    }

    /**
     * Soft contact shadow quad rendered right above the road beneath the RV.
     */
    fun buildContactShadowQuad(halfW: Float, halfL: Float): MeshData {
        val mb = MeshBuilder(128)
        mb.addQuadUv(
            -halfW, 0.045f, -halfL, 0f, 0f,
            halfW, 0.045f, -halfL, 1f, 0f,
            halfW, 0.045f, halfL, 1f, 1f,
            -halfW, 0.045f, halfL, 0f, 1f,
            1f, 1f, 1f
        )
        return mb.build()
    }

    fun buildHeadlightBeams(): MeshData {
        val mb = MeshBuilder(256)
        val y = 0.09f
        mb.addTriangleUv(
            -0.88f, y, 3.42f, 0.5f, 0f,
            -3.8f, y, 27.0f, 0f, 1f,
            0.6f, y, 27.0f, 1f, 1f,
            1.0f, 0.90f, 0.66f
        )
        mb.addTriangleUv(
            0.88f, y, 3.42f, 0.5f, 0f,
            -0.6f, y, 27.0f, 0f, 1f,
            3.8f, y, 27.0f, 1f, 1f,
            1.0f, 0.90f, 0.66f
        )
        return mb.build()
    }

    fun buildCockpitHood(): MeshData {
        val mb = MeshBuilder(1024)
        mb.addBox(0f, 1.48f, 2.18f, 1.04f, 0.14f, 0.34f, 0.22f, 0.18f, 0.15f)
        mb.addBox(-1.00f, 1.92f, 2.28f, 0.07f, 0.46f, 0.08f, 0.88f, 0.84f, 0.76f)
        mb.addBox(1.00f, 1.92f, 2.28f, 0.07f, 0.46f, 0.08f, 0.88f, 0.84f, 0.76f)
        mb.addBox(0f, 2.34f, 2.26f, 1.06f, 0.09f, 0.12f, 0.25f, 0.21f, 0.18f)
        mb.addSlopedBox(0f, 1.24f, 1.38f, 2.35f, 3.28f, 2.35f, 3.12f, 0.98f, 0.94f, 0.94f, 0.89f, 0.79f)
        return mb.build()
    }

    fun buildPineTree(foliageR: Float, foliageG: Float, foliageB: Float): MeshData {
        val mb = MeshBuilder(2048)
        // Tapered bark trunk
        mb.addCylinderY(0f, 0f, 0f, 0.38f, 0.20f, 3.0f, 7, 0.36f, 0.24f, 0.16f)
        // Four layered organic evergreen bough tiers for realistic conifer silhouette
        mb.addCone(0f, 1.8f, 0f, 2.55f, 3.6f, 9, foliageR * 0.84f, foliageG * 0.86f, foliageB * 0.84f)
        mb.addCone(0f, 3.9f, 0f, 2.10f, 3.4f, 9, foliageR * 0.95f, foliageG * 0.96f, foliageB * 0.94f)
        mb.addCone(0f, 6.0f, 0f, 1.55f, 3.0f, 9, foliageR * 1.05f, foliageG * 1.05f, foliageB * 1.02f)
        mb.addCone(0f, 7.9f, 0f, 0.98f, 2.5f, 8, foliageR * 1.15f, foliageG * 1.14f, foliageB * 1.08f)
        return mb.build()
    }

    fun buildDesertCactus(): MeshData {
        val mb = MeshBuilder(1024)
        val r = 0.28f; val g = 0.49f; val b = 0.31f
        mb.addCylinderY(0f, 0f, 0f, 0.32f, 0.26f, 4.6f, 8, r, g, b)
        mb.addBox(0.66f, 2.2f, 0f, 0.44f, 0.20f, 0.20f, r, g, b)
        mb.addCylinderY(0.96f, 2.1f, 0f, 0.21f, 0.18f, 1.6f, 7, r * 1.04f, g * 1.04f, b * 1.04f)
        mb.addBox(-0.62f, 2.75f, 0f, 0.40f, 0.19f, 0.19f, r, g, b)
        mb.addCylinderY(-0.90f, 2.65f, 0f, 0.19f, 0.17f, 1.4f, 7, r * 1.04f, g * 1.04f, b * 1.04f)
        return mb.build()
    }

    fun buildRockMesa(r: Float, g: Float, b: Float): MeshData {
        val mb = MeshBuilder(1024)
        mb.addCylinderY(0f, -0.5f, 0f, 3.6f, 2.4f, 2.8f, 8, r * 0.92f, g * 0.92f, b * 0.92f)
        mb.addCylinderY(0.5f, 1.8f, -0.3f, 2.2f, 1.35f, 2.0f, 8, r * 1.06f, g * 1.05f, b * 1.03f)
        mb.addCylinderY(-1.4f, -0.4f, 0.9f, 1.9f, 1.2f, 1.6f, 7, r * 0.86f, g * 0.86f, b * 0.88f)
        return mb.build()
    }

    fun buildRoadsideCabin(): MeshData {
        val mb = MeshBuilder(2048)
        // Stone foundation plinth
        mb.addBox(0f, 0.28f, 0f, 3.7f, 0.28f, 2.9f, 0.42f, 0.41f, 0.40f)
        // Warm cedar timber walls
        mb.addBox(0f, 1.95f, 0f, 3.45f, 1.65f, 2.65f, 0.45f, 0.31f, 0.21f)
        // Pitched overhanging shingle roof (two sloped eaves)
        mb.addSlopedBox(0f, 3.55f, 5.25f, -3.1f, 3.1f, -3.05f, 3.05f, 4.1f, 0.25f, 0.23f, 0.20f, 0.19f)
        // Stone chimney
        mb.addBox(2.1f, 4.6f, -1.1f, 0.45f, 1.3f, 0.45f, 0.46f, 0.43f, 0.40f)
        // Covered wooden porch overhang & posts
        mb.addBox(0f, 2.85f, 3.15f, 3.4f, 0.10f, 0.72f, 0.34f, 0.23f, 0.16f)
        mb.addBox(-2.9f, 1.60f, 3.65f, 0.11f, 1.25f, 0.11f, 0.34f, 0.23f, 0.16f)
        mb.addBox(2.9f, 1.60f, 3.65f, 0.11f, 1.25f, 0.11f, 0.34f, 0.23f, 0.16f)
        // Warm glowing front windows + timber door
        mb.addBox(-1.45f, 2.02f, 2.68f, 0.68f, 0.56f, 0.06f, 1.00f, 0.78f, 0.40f)
        mb.addBox(1.45f, 2.02f, 2.68f, 0.68f, 0.56f, 0.06f, 1.00f, 0.78f, 0.40f)
        mb.addBox(0f, 1.50f, 2.68f, 0.54f, 1.12f, 0.06f, 0.29f, 0.19f, 0.13f)
        return mb.build()
    }

    fun buildCampfire(): MeshData {
        val mb = MeshBuilder(1024)
        for (i in 0 until 9) {
            val a = (i / 9f) * 2f * PI.toFloat()
            mb.addBox(cos(a) * 0.78f, 0.16f, sin(a) * 0.78f, 0.22f, 0.16f, 0.22f, 0.44f, 0.42f, 0.40f)
        }
        mb.addBox(0f, 0.18f, 0f, 0.56f, 0.10f, 0.12f, 0.32f, 0.20f, 0.12f)
        mb.addBox(0f, 0.22f, 0f, 0.12f, 0.10f, 0.56f, 0.28f, 0.17f, 0.10f)
        mb.addCone(0f, 0.24f, 0f, 0.40f, 1.02f, 6, 0.99f, 0.50f, 0.14f)
        mb.addCone(0f, 0.34f, 0f, 0.22f, 0.76f, 6, 1.00f, 0.86f, 0.36f)
        return mb.build()
    }

    fun buildMemoryMarker(): MeshData {
        val mb = MeshBuilder(256)
        mb.addCone(0f, 0.6f, 0f, 0.42f, 0.75f, 6, 0.96f, 0.74f, 0.30f)
        mb.addCone(0f, 0.6f, 0f, 0.42f, -0.55f, 6, 0.86f, 0.54f, 0.22f)
        return mb.build()
    }
}
