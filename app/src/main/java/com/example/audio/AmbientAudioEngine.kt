package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.BiomeRegion
import com.example.data.WeatherType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Real-time procedural RV soundscape & acoustic audio engine using AudioTrack PCM synthesis.
 * Features multi-cylinder V8/camper engine harmonics with throttle load, layered cabin wind,
 * roof-drop rain & thunder, crisp FM radio tuning static + warm acoustic guitar voicings,
 * wildlife ambience, and smooth automatic ducking while Maya speaks or listens.
 */
class AmbientAudioEngine {

    data class AudioParams(
        val speedMph: Float = 0f,
        val rpmNormalized: Float = 0.14f,
        val throttleInput: Float = 0f,
        val engineRunning: Boolean = true,
        val onShoulder: Boolean = false,
        val weather: WeatherType = WeatherType.CLEAR,
        val biome: BiomeRegion = BiomeRegion.PINEWOOD_VALLEY,
        val timeOfDayHours: Float = 16.5f,
        val radioPlaysMusic: Boolean = true,
        val isParkedCamping: Boolean = false,
        val masterVolume: Float = 0.78f,
        val musicVolume: Float = 0.52f,
        val isMuted: Boolean = false,
        val isVoiceDucking: Boolean = false
    )

    @Volatile
    private var params = AudioParams()

    @Volatile
    private var paused = false

    @Volatile
    private var radioStaticTimer = 0.0

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var synthJob: Job? = null

    fun updateParams(newParams: AudioParams) {
        params = newParams
    }

    /** Triggers a short analog FM tuning static sweep when changing radio stations. */
    fun triggerRadioStatic() {
        radioStaticTimer = 0.36
    }

    fun start() {
        if (synthJob?.isActive == true) return
        paused = false
        synthJob = scope.launch {
            runSynthLoop()
        }
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun stop() {
        synthJob?.cancel()
        synthJob = null
    }

    private fun runSynthLoop() {
        val sampleRate = 24000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.w("AmbientAudio", "AudioTrack unavailable on this device: ${e.message}")
            return
        }

        val bufferSize = 1024
        val buffer = ShortArray(bufferSize)

        // Multi-cylinder RV engine state
        var crankPhase = 0.0
        var subPhase = 0.0
        var exhaustLp = 0.0
        var smoothedRpm = 0.14
        var smoothedThrottle = 0.0
        var duckGain = 1.0

        // Noise & filter banks
        var windLfoPhase = 0.0
        var windLp = 0.0
        var pinkB0 = 0.0
        var pinkB1 = 0.0
        var pinkB2 = 0.0
        var rainLp = 0.0
        var rainDropEnv = 0.0
        var rainDropPhase = 0.0
        var thunderEnv = 0.0
        var thunderPhase = 0.0
        var thunderCooldown = 8.0

        // Warm acoustic road-trip voicings (Dmaj9, Gmaj7, Em9, A6)
        val chordFreqs = arrayOf(
            doubleArrayOf(146.83, 220.00, 293.66, 369.99, 440.00),
            doubleArrayOf(196.00, 246.94, 293.66, 369.99, 493.88),
            doubleArrayOf(164.81, 246.94, 329.63, 392.00, 493.88),
            doubleArrayOf(110.00, 220.00, 277.18, 329.63, 440.00)
        )
        var chordIndex = 0
        var chordTimer = 2.0
        var chordNoteElapsed = 99.0
        val chordPhases = DoubleArray(5)

        // Wildlife state
        var birdTimer = 4.0
        var birdActive = 0.0
        var birdBaseFreq = 2100.0
        var birdPhase = 0.0
        var cricketPhase = 0.0
        var cricketModPhase = 0.0

        val invSr = 1.0 / sampleRate
        val twoPi = 2.0 * PI

        try {
            track.play()
            while (scope.isActive) {
                val p = params
                if (paused || p.isMuted || p.masterVolume <= 0.01f) {
                    buffer.fill(0)
                    track.write(buffer, 0, buffer.size)
                    continue
                }

                val isNight = p.timeOfDayHours < 5.5f || p.timeOfDayHours > 20.0f
                val isForestOrCountry = p.biome == BiomeRegion.PINEWOOD_VALLEY || p.biome == BiomeRegion.HOMEWARD_HOLLOW
                val isCoast = p.biome == BiomeRegion.AMBER_COAST
                val targetDuck = if (p.isVoiceDucking) 0.26 else 1.0

                for (i in 0 until bufferSize) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    pinkB0 = 0.997 * pinkB0 + white * 0.029
                    pinkB1 = 0.985 * pinkB1 + white * 0.032
                    pinkB2 = 0.950 * pinkB2 + white * 0.048
                    val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.02)

                    smoothedRpm += (p.rpmNormalized - smoothedRpm) * 0.0018
                    smoothedThrottle += (p.throttleInput - smoothedThrottle) * 0.0025
                    duckGain += (targetDuck - duckGain) * 0.0014

                    var sample = 0.0

                    // 1. Realistic Multi-Cylinder RV Camper Engine (V8 firing-order warmth + intake growl)
                    if (p.engineRunning) {
                        val firingHz = 34.0 + smoothedRpm * 78.0
                        crankPhase += twoPi * firingHz * invSr
                        subPhase += twoPi * (firingHz * 0.5) * invSr
                        if (crankPhase > twoPi) crankPhase -= twoPi
                        if (subPhase > twoPi) subPhase -= twoPi

                        // Warm multi-harmonic combustion pulse shaped with soft saturation
                        val rawPulse = sin(crankPhase) * 0.50 +
                            sin(crankPhase * 2.0) * (0.28 + smoothedThrottle * 0.14) +
                            sin(crankPhase * 3.0) * (0.12 + smoothedThrottle * 0.10) +
                            sin(subPhase) * 0.34 +
                            pink * (0.08 + smoothedThrottle * 0.10)
                        val shaped = tanh(rawPulse * (1.15 + smoothedThrottle * 0.55))
                        // Low-pass filter mimics cabin firewall insulation so audio stays warm & non-fatiguing
                        val lpCoeff = 0.12 + smoothedRpm * 0.14 + smoothedThrottle * 0.08
                        exhaustLp += (shaped - exhaustLp) * lpCoeff

                        val engineGain = 0.14 + smoothedRpm * 0.12 + smoothedThrottle * 0.06
                        sample += exhaustLp * engineGain
                    }

                    // 2. Tyre Roll & Asphalt/Gravel Surface Texture
                    val speedNorm = (p.speedMph / 60.0).coerceIn(0.0, 1.0)
                    if (speedNorm > 0.01) {
                        val gravelCrunch = if (p.onShoulder && Random.nextDouble() < 0.015) white * 0.12 else 0.0
                        val surfaceGain = (if (p.onShoulder) 0.20 else 0.095) + (p.weather.rainIntensity * 0.09)
                        sample += pink * speedNorm * surfaceGain + gravelCrunch * speedNorm
                    }

                    // 3. Layered Exterior Wind & Coastal Surf
                    windLfoPhase += twoPi * (if (isCoast) 0.13 else 0.08) * invSr
                    if (windLfoPhase > twoPi) windLfoPhase -= twoPi
                    val windSwell = 0.45 + 0.55 * sin(windLfoPhase)
                    windLp += (pink - windLp) * (0.06 + speedNorm * 0.12)
                    val windGain = (if (isCoast) 0.11 else 0.055) + speedNorm * 0.075
                    sample += windLp * windSwell * windGain

                    // 4. Crisp Rain Patter on RV Roof + Distant Rolling Thunder
                    if (p.weather.rainIntensity > 0.05f) {
                        rainLp = rainLp * 0.74 + white * 0.26
                        val steadyRain = (white - rainLp) * 0.15 + pink * 0.08
                        // Occasional distinct raindrop tapping on the aluminum camper roof
                        if (Random.nextDouble() < 0.0028 * p.weather.rainIntensity) {
                            rainDropEnv = 0.12 + Random.nextDouble() * 0.10
                            rainDropPhase = 0.0
                        }
                        var dropSample = 0.0
                        if (rainDropEnv > 0.001) {
                            rainDropPhase += twoPi * 1150.0 * invSr
                            dropSample = sin(rainDropPhase) * rainDropEnv
                            rainDropEnv *= exp(-38.0 * invSr)
                        }
                        sample += (steadyRain + dropSample) * p.weather.rainIntensity
                    }
                    if (p.weather == WeatherType.STORM) {
                        thunderCooldown -= invSr
                        if (thunderCooldown <= 0.0) {
                            thunderEnv = 1.0
                            thunderCooldown = 9.0 + Random.nextDouble() * 11.0
                        }
                    }
                    if (thunderEnv > 0.002) {
                        thunderPhase += twoPi * 42.0 * invSr
                        if (thunderPhase > twoPi) thunderPhase -= twoPi
                        sample += (pink * 0.52 + sin(thunderPhase) * 0.26) * thunderEnv * 0.30
                        thunderEnv *= exp(-1.05 * invSr)
                    }

                    // 5. Wildlife & Campfire Ambience
                    if (!isNight && isForestOrCountry && speedNorm < 0.35 && p.weather.rainIntensity < 0.3f) {
                        birdTimer -= invSr
                        if (birdTimer <= 0.0) {
                            birdActive = 0.34
                            birdBaseFreq = 1850.0 + Random.nextDouble() * 950.0
                            birdTimer = 3.5 + Random.nextDouble() * 6.5
                        }
                        if (birdActive > 0.0) {
                            val chirpFreq = birdBaseFreq + sin(birdActive * 28.0) * 320.0
                            birdPhase += twoPi * chirpFreq * invSr
                            if (birdPhase > twoPi) birdPhase -= twoPi
                            val env = sin((birdActive / 0.34) * PI)
                            sample += sin(birdPhase) * env * 0.036
                            birdActive -= invSr
                        }
                    } else if (isNight && speedNorm < 0.25 && p.weather.rainIntensity < 0.4f) {
                        cricketPhase += twoPi * 4150.0 * invSr
                        cricketModPhase += twoPi * 4.5 * invSr
                        if (cricketPhase > twoPi) cricketPhase -= twoPi
                        if (cricketModPhase > twoPi) cricketModPhase -= twoPi
                        val pulse = if (sin(cricketModPhase) > 0.3) 1.0 else 0.0
                        sample += sin(cricketPhase) * pulse * 0.016
                    }

                    if (p.isParkedCamping && Random.nextDouble() < 0.002) {
                        sample += white * 0.14
                    }

                    // 6. Analog FM Radio Tuning Static Sweep
                    if (radioStaticTimer > 0.0) {
                        val staticEnv = (radioStaticTimer / 0.36).coerceIn(0.0, 1.0)
                        sample += (white - rainLp) * 0.14 * staticEnv
                        radioStaticTimer = (radioStaticTimer - invSr).coerceAtLeast(0.0)
                    }

                    // 7. Clear Warm Acoustic Radio Guitar Chords (Generous peaceful intervals)
                    if (p.radioPlaysMusic && p.musicVolume > 0.02f) {
                        chordTimer -= invSr
                        if (chordTimer <= 0.0) {
                            chordNoteElapsed = 0.0
                            chordIndex = (chordIndex + 1 + Random.nextInt(3)) % chordFreqs.size
                            chordTimer = 9.5 + Random.nextDouble() * 7.5
                        }
                        if (chordNoteElapsed < 6.2) {
                            val freqs = chordFreqs[chordIndex]
                            var chordSum = 0.0
                            for (n in freqs.indices) {
                                val stagger = n * 0.16
                                if (chordNoteElapsed >= stagger) {
                                    val t = chordNoteElapsed - stagger
                                    val attack = (t / 0.045).coerceAtMost(1.0)
                                    val decay = exp(-t * 0.78)
                                    chordPhases[n] += twoPi * freqs[n] * invSr
                                    if (chordPhases[n] > twoPi) chordPhases[n] -= twoPi
                                    // Crisp nylon/steel acoustic harmonic blend
                                    val tone = sin(chordPhases[n]) * 0.72 +
                                        sin(chordPhases[n] * 2.0) * 0.22 +
                                        sin(chordPhases[n] * 3.0) * 0.06
                                    chordSum += tone * attack * decay
                                }
                            }
                            sample += chordSum * 0.058 * p.musicVolume
                            chordNoteElapsed += invSr
                        }
                    }

                    val finalSample = (sample * p.masterVolume * duckGain).coerceIn(-0.92, 0.92)
                    buffer[i] = (finalSample * Short.MAX_VALUE).toInt().toShort()
                }

                track.write(buffer, 0, buffer.size)
            }
        } catch (e: Exception) {
            Log.w("AmbientAudio", "Audio synth stopped: ${e.message}")
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
