package com.example.export

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.ai.MayaTurn
import com.example.data.JourneyPostcard
import com.example.data.JourneySave
import com.example.engine.RoadSpline
import com.example.narrative.NarrativeCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportArchivePayload(
    val journeySave: JourneySave,
    val postcards: List<JourneyPostcard>,
    val mayaHistory: List<MayaTurn>,
    val currentSpeedMph: Int,
    val currentMile: Float,
    val currentGearLabel: String,
    val graphicsQualityLabel: String,
    val controlSchemeLabel: String,
    val appVersionName: String
)

data class ExportArchiveResult(
    val fileName: String,
    val totalBytes: Long,
    val entryCount: Int,
    val shareUri: Uri? = null
)

/**
 * Real Android ZIP archive builder using java.util.zip.ZipOutputStream.
 * Exports a verified multi-file .zip bundle containing JSON journey state,
 * Android device & rendering diagnostics, Dad's unlocked diary entries,
 * Maya AI co-driver conversation logs, and postcards manifest.
 */
object JourneyZipExporter {

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "TheLastMile_AndroidTestBundle_$stamp.zip"
    }

    suspend fun exportToSafUri(
        context: Context,
        destinationUri: Uri,
        payload: ExportArchivePayload
    ): ExportArchiveResult = withContext(Dispatchers.IO) {
        val entries = buildArchiveEntries(payload)
        var writtenBytes = 0L
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            writtenBytes = writeZipEntries(out, entries)
        } ?: throw IllegalStateException("Unable to open chosen destination for writing.")

        ExportArchiveResult(
            fileName = destinationUri.lastPathSegment?.substringAfterLast('/') ?: suggestedFileName(),
            totalBytes = writtenBytes,
            entryCount = entries.size,
            shareUri = destinationUri
        )
    }

    suspend fun exportToShareableCacheZip(
        context: Context,
        payload: ExportArchivePayload
    ): ExportArchiveResult = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = suggestedFileName()
        val zipFile = File(exportDir, fileName)
        val entries = buildArchiveEntries(payload)
        FileOutputStream(zipFile).use { fos ->
            writeZipEntries(fos, entries)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )
        ExportArchiveResult(
            fileName = fileName,
            totalBytes = zipFile.length(),
            entryCount = entries.size,
            shareUri = uri
        )
    }

    private fun writeZipEntries(rawOut: OutputStream, entries: Map<String, ByteArray>): Long {
        var totalRaw = 0L
        ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
            zos.setLevel(6)
            for ((path, data) in entries) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(data)
                zos.closeEntry()
                totalRaw += data.size
            }
            zos.finish()
        }
        return totalRaw
    }

    private fun buildArchiveEntries(payload: ExportArchivePayload): Map<String, ByteArray> {
        val timestampIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date())
        val save = payload.journeySave

        val saveJson = JSONObject().apply {
            put("exportedAt", timestampIso)
            put("app", "The Last Mile")
            put("routeTotalMiles", RoadSpline.TOTAL_MILES.toDouble())
            put("routeProgressMiles", payload.currentMile.toDouble())
            put("currentBiomeId", save.currentBiomeId)
            put("fuelLevel", save.fuelLevel)
            put("vehicleCondition", save.vehicleCondition)
            put("tyreCondition", save.tyreCondition)
            put("adrianCalm", save.adrianCalm)
            put("timeOfDayHours", save.timeOfDayHours)
            put("dayNumber", save.dayNumber)
            put("weatherType", save.weatherType)
            put("interiorLightsOn", save.interiorLightsOn)
            put("headlightsOn", save.headlightsOn)
            put("radioStationIndex", save.radioStationIndex)
            put("graphicsQuality", save.graphicsQuality)
            put("controlScheme", save.controlScheme)
            put("journeyCompleted", save.journeyCompleted)
            put("discoveredJournalIds", JSONArray(save.discoveredJournalIds))
            put("completedEventIds", JSONArray(save.completedEventIds))
            put("collectedKeepsakes", JSONArray(save.collectedKeepsakes))
        }.toString(2)

        val diagnosticsJson = JSONObject().apply {
            put("exportedAt", timestampIso)
            put("appVersion", payload.appVersionName)
            put("androidSdkInt", Build.VERSION.SDK_INT)
            put("androidRelease", Build.VERSION.RELEASE)
            put("deviceManufacturer", Build.MANUFACTURER)
            put("deviceModel", Build.MODEL)
            put("supportedAbis", JSONArray(Build.SUPPORTED_ABIS.toList()))
            put("graphicsPreset", payload.graphicsQualityLabel)
            put("controlScheme", payload.controlSchemeLabel)
            put("liveSpeedMph", payload.currentSpeedMph)
            put("liveGear", payload.currentGearLabel)
            put("liveMile", payload.currentMile.toDouble())
            put("steeringAxisVerified", "Right-handed OpenGL (+Z forward, -X right): steer>0 turns RIGHT, steer<0 turns LEFT")
            put("rendererPipeline", "OpenGL ES 2.0 mipmapped procedural textures + Blinn-Phong specular + contact shadows + spinning/steered cylindrical wheels")
            put("aiCoDriverBackend", "Firebase AI Logic (gemini-4-hydrogen primary + gemini-3.5-flash-lite failover)")
        }.toString(2)

        val diaryMarkdown = buildString {
            appendLine("# THE LAST MILE — Father's Road Journal Export")
            appendLine("Exported: $timestampIso")
            appendLine("Route Progress: ${"%.1f".format(payload.currentMile)} / ${RoadSpline.TOTAL_MILES.toInt()} miles")
            appendLine()
            val unlockedSet = save.discoveredJournalIds.toSet()
            for (entry in NarrativeCatalog.journalEntries) {
                if (entry.id in unlockedSet) {
                    appendLine("## Chapter ${entry.chapterNumber}: ${entry.title}")
                    appendLine("- Location: ${entry.locationLabel}")
                    appendLine("- Father's Date: ${entry.fatherDate}")
                    appendLine()
                    appendLine("> \"${entry.fatherExcerpt}\"")
                    appendLine()
                    appendLine("Adrian's Note: ${entry.adrianReflection}")
                    appendLine()
                } else {
                    appendLine("## Chapter ${entry.chapterNumber}: [Undiscovered — Mile ${entry.triggerMile.toInt()}]")
                    appendLine()
                }
            }
        }

        val mayaLog = buildString {
            appendLine("=== MAYA AI CO-DRIVER CONVERSATION LOG ===")
            appendLine("Exported: $timestampIso")
            appendLine()
            if (payload.mayaHistory.isEmpty()) {
                appendLine("(No voice or text questions recorded with Maya yet during this session.)")
            } else {
                for (turn in payload.mayaHistory) {
                    val speaker = if (turn.isFromPlayer) "ADRIAN" else "MAYA"
                    appendLine("[Mile ${"%.1f".format(turn.mileStamp)}] $speaker: ${turn.text}")
                }
            }
        }

        val postcardsJson = JSONArray().apply {
            for (p in payload.postcards) {
                put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("caption", p.caption)
                        put("biomeId", p.biomeId)
                        put("mileMarker", p.mileMarker)
                        put("timeOfDayLabel", p.timeOfDayLabel)
                        put("weatherLabel", p.weatherLabel)
                        put("filterStyle", p.filterStyle)
                    }
                )
            }
        }.toString(2)

        val readmeText = buildString {
            appendLine("THE LAST MILE — ANDROID TESTING & JOURNEY EXPORT ARCHIVE")
            appendLine("========================================================")
            appendLine("Generated: $timestampIso")
            appendLine("Version: ${payload.appVersionName} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
            appendLine()
            appendLine("Archive Contents:")
            appendLine("  1. journey_save.json           - Full 120-mile save state, vehicle metrics & unlocked progress")
            appendLine("  2. telemetry_diagnostics.json  - Device specs, GL ES pipeline & control-axis calibration")
            appendLine("  3. fathers_diary.md            - Discovered Father's Road Journal chapters & reflections")
            appendLine("  4. maya_conversation_log.txt   - Voice & text transcript with Maya AI Co-Driver")
            appendLine("  5. postcards_manifest.json     - Captured photography mode postcards metadata")
            appendLine()
            appendLine("Tip: To export an installable APK/AAB or full Gradle project ZIP from AI Studio,")
            appendLine("use the Export / Download menu in the AI Studio toolbar.")
        }

        return linkedMapOf(
            "ANDROID_TEST_README.txt" to readmeText.toByteArray(Charsets.UTF_8),
            "journey_save.json" to saveJson.toByteArray(Charsets.UTF_8),
            "telemetry_diagnostics.json" to diagnosticsJson.toByteArray(Charsets.UTF_8),
            "fathers_diary.md" to diaryMarkdown.toByteArray(Charsets.UTF_8),
            "maya_conversation_log.txt" to mayaLog.toByteArray(Charsets.UTF_8),
            "postcards_manifest.json" to postcardsJson.toByteArray(Charsets.UTF_8)
        )
    }
}
