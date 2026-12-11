package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates lightweight mipmapped 2D OpenGL ES procedural textures at startup
 * (asphalt with lane markings, organic terrain grain, shimmering water ripples,
 * fiberglass RV panel detail, natural bark/foliage grain, and soft contact shadows).
 */
class ProceduralTextureSet(
    val asphaltTex: Int,
    val terrainTex: Int,
    val waterTex: Int,
    val rvPanelTex: Int,
    val detailTex: Int,
    val shadowTex: Int,
    val whiteTex: Int
) {
    fun release() {
        val ids = intArrayOf(asphaltTex, terrainTex, waterTex, rvPanelTex, detailTex, shadowTex, whiteTex)
        GLES20.glDeleteTextures(ids.size, ids, 0)
    }
}

object ProceduralTextureGenerator {

    fun generateAll(): ProceduralTextureSet {
        return ProceduralTextureSet(
            asphaltTex = createAsphaltTexture(256),
            terrainTex = createTerrainTexture(256),
            waterTex = createWaterTexture(256),
            rvPanelTex = createRvPanelTexture(256),
            detailTex = createOrganicDetailTexture(128),
            shadowTex = createContactShadowTexture(128),
            whiteTex = createSolidWhiteTexture()
        )
    }

    private fun createAsphaltTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val grain = valueNoise(x * 0.45f, y * 0.45f, 11) * 0.16f +
                    valueNoise(x * 1.3f, y * 1.3f, 29) * 0.10f
                // Subtle wheel-rut darkening in left & right lanes
                val leftTrack = expFalloff(abs(u - 0.28f), 0.08f)
                val rightTrack = expFalloff(abs(u - 0.72f), 0.08f)
                val rutDarken = (leftTrack + rightTrack) * 0.06f

                var r = 0.24f + grain - rutDarken
                var g = 0.25f + grain - rutDarken
                var b = 0.27f + grain - rutDarken

                // Soft shoulder wear at far edges
                val edgeWear = ((abs(u - 0.5f) - 0.44f) / 0.06f).coerceIn(0f, 1f)
                r += edgeWear * 0.08f
                g += edgeWear * 0.06f
                b += edgeWear * 0.02f

                // Crisp weathered white outer highway edge lines
                val onEdgeLine = abs(u - 0.065f) < 0.014f || abs(u - 0.935f) < 0.014f
                if (onEdgeLine) {
                    val paintWear = 0.80f + valueNoise(x * 0.9f, y * 0.9f, 53) * 0.20f
                    r = lerp(r, 0.88f, paintWear * 0.88f)
                    g = lerp(g, 0.87f, paintWear * 0.88f)
                    b = lerp(b, 0.82f, paintWear * 0.88f)
                }

                // Warm amber-yellow dashed center divider
                val inDash = (v % 0.5f) < 0.27f
                if (inDash && abs(u - 0.5f) < 0.015f) {
                    val paintWear = 0.84f + valueNoise(x * 0.8f, y * 0.8f, 71) * 0.16f
                    r = lerp(r, 0.95f, paintWear * 0.94f)
                    g = lerp(g, 0.74f, paintWear * 0.94f)
                    b = lerp(b, 0.24f, paintWear * 0.94f)
                }

                putPixel(bytes, (y * size + x) * 4, r, g, b, 1f)
            }
        }
        return uploadTexture(bytes, size, repeat = true)
    }

    private fun createTerrainTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val n1 = tileableNoise(x, y, size, 8, 101)
                val n2 = tileableNoise(x, y, size, 24, 211)
                val n3 = tileableNoise(x, y, size, 56, 307)
                val shade = (0.76f + n1 * 0.22f + n2 * 0.16f + n3 * 0.10f).coerceIn(0.62f, 1.16f)
                val warmShift = (n2 - 0.5f) * 0.07f
                putPixel(
                    bytes,
                    (y * size + x) * 4,
                    (shade + warmShift).coerceIn(0f, 1f),
                    shade.coerceIn(0f, 1f),
                    (shade - warmShift * 0.6f).coerceIn(0f, 1f),
                    1f
                )
            }
        }
        return uploadTexture(bytes, size, repeat = true)
    }

    private fun createWaterTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val w1 = sin((u * 6f + v * 3f) * 2f * PI.toFloat()) * 0.5f + 0.5f
                val w2 = cos((u * 10f - v * 8f) * 2f * PI.toFloat()) * 0.5f + 0.5f
                val foam = ((w1 * w2 - 0.68f) / 0.32f).coerceIn(0f, 1f)
                val base = 0.72f + w1 * 0.14f + w2 * 0.10f
                val r = (base * 0.85f + foam * 0.28f).coerceIn(0f, 1f)
                val g = (base * 0.96f + foam * 0.25f).coerceIn(0f, 1f)
                val b = (base * 1.05f + foam * 0.22f).coerceIn(0f, 1f)
                putPixel(bytes, (y * size + x) * 4, r, g, b, 1f)
            }
        }
        return uploadTexture(bytes, size, repeat = true)
    }

    private fun createRvPanelTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val micro = (tileableNoise(x, y, size, 32, 409) - 0.5f) * 0.045f
                val seam = if (x % 64 == 0 || y % 64 == 0) -0.07f else 0f
                val v = (0.97f + micro + seam).coerceIn(0.80f, 1.0f)
                putPixel(bytes, (y * size + x) * 4, v, v, v, 1f)
            }
        }
        return uploadTexture(bytes, size, repeat = true)
    }

    private fun createOrganicDetailTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val streak = tileableNoise(x, y, size, 12, 521) * 0.22f +
                    tileableNoise(x * 2, y, size, 24, 613) * 0.16f
                val v = (0.76f + streak).coerceIn(0.65f, 1.0f)
                putPixel(bytes, (y * size + x) * 4, v, v, v, 1f)
            }
        }
        return uploadTexture(bytes, size, repeat = true)
    }

    private fun createContactShadowTexture(size: Int): Int {
        val bytes = ByteArray(size * size * 4)
        for (y in 0 until size) {
            val ny = (y.toFloat() / (size - 1)) * 2f - 1f
            for (x in 0 until size) {
                val nx = (x.toFloat() / (size - 1)) * 2f - 1f
                // Soft rounded rectangle / elliptical shadow for vehicle underside
                val dx = (abs(nx) - 0.36f).coerceAtLeast(0f) / 0.64f
                val dy = (abs(ny) - 0.52f).coerceAtLeast(0f) / 0.48f
                val dist = sqrt(dx * dx + dy * dy).coerceIn(0f, 1f)
                val alpha = ((1f - dist) * (1f - dist) * 0.62f).coerceIn(0f, 0.68f)
                putPixel(bytes, (y * size + x) * 4, 0.04f, 0.05f, 0.07f, alpha)
            }
        }
        return uploadTexture(bytes, size, repeat = false)
    }

    private fun createSolidWhiteTexture(): Int {
        val bytes = byteArrayOf(-1, -1, -1, -1)
        return uploadTexture(bytes, 1, repeat = true)
    }

    private fun uploadTexture(rgba: ByteArray, size: Int, repeat: Boolean): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            if (size > 1) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR
        )
        val buf = ByteBuffer.allocateDirect(rgba.size).put(rgba)
        buf.position(0)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D,
            0,
            GLES20.GL_RGBA,
            size,
            size,
            0,
            GLES20.GL_RGBA,
            GLES20.GL_UNSIGNED_BYTE,
            buf
        )
        if (size > 1) {
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return texId
    }

    private fun putPixel(buf: ByteArray, offset: Int, r: Float, g: Float, b: Float, a: Float) {
        buf[offset] = (r.coerceIn(0f, 1f) * 255f).toInt().toByte()
        buf[offset + 1] = (g.coerceIn(0f, 1f) * 255f).toInt().toByte()
        buf[offset + 2] = (b.coerceIn(0f, 1f) * 255f).toInt().toByte()
        buf[offset + 3] = (a.coerceIn(0f, 1f) * 255f).toInt().toByte()
    }

    private fun expFalloff(d: Float, width: Float): Float {
        val x = d / width
        return (1f / (1f + x * x * 3.5f))
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    private fun tileableNoise(x: Int, y: Int, size: Int, freq: Int, seed: Int): Float {
        val fx = (x.toFloat() / size) * freq
        val fy = (y.toFloat() / size) * freq
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val tx = fx - x0
        val ty = fy - y0
        val sx = tx * tx * (3f - 2f * tx)
        val sy = ty * ty * (3f - 2f * ty)
        val x1 = (x0 + 1) % freq
        val y1 = (y0 + 1) % freq
        val x0m = x0 % freq
        val y0m = y0 % freq
        val n00 = hash2d(x0m, y0m, seed)
        val n10 = hash2d(x1, y0m, seed)
        val n01 = hash2d(x0m, y1, seed)
        val n11 = hash2d(x1, y1, seed)
        val nx0 = lerp(n00, n10, sx)
        val nx1 = lerp(n01, n11, sx)
        return lerp(nx0, nx1, sy)
    }

    private fun valueNoise(x: Float, y: Float, seed: Int): Float {
        val x0 = kotlin.math.floor(x).toInt()
        val y0 = kotlin.math.floor(y).toInt()
        val tx = x - x0
        val ty = y - y0
        val sx = tx * tx * (3f - 2f * tx)
        val sy = ty * ty * (3f - 2f * ty)
        val n00 = hash2d(x0, y0, seed)
        val n10 = hash2d(x0 + 1, y0, seed)
        val n01 = hash2d(x0, y0 + 1, seed)
        val n11 = hash2d(x0 + 1, y0 + 1, seed)
        return lerp(lerp(n00, n10, sx), lerp(n01, n11, sx), sy)
    }

    private fun hash2d(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return ((h and 0x7fffffff).toFloat() / 0x7fffffff.toFloat())
    }
}
