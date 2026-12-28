package com.example.data.remote

import com.example.core.TimeUtils
import com.example.domain.SatelliteFeedState
import com.example.domain.SatelliteFrame
import com.example.domain.SatelliteProduct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.Locale

/**
 * Real EUMETSAT EUMETView WMS client for Meteosat-9 Indian Ocean Data Coverage (msg_iodc:*).
 *
 * Parses actual GetCapabilities XML to discover real available layers and timestamps.
 * Never fabricates timestamps or dummy images.
 */
class EumetsatWmsClient(private val httpClient: OkHttpClient) {

    data class LayerTimeInfo(
        val layerName: String,
        val availableIsoTimes: List<String>
    )

    private var cachedCapabilities: Map<String, LayerTimeInfo>? = null
    private var cachedAtMillis: Long = 0L

    /**
     * Fetches and parses WMS 1.1.1 / 1.3.0 GetCapabilities from view.eumetsat.int.
     * Results are cached for 10 minutes to respect server rate limits.
     */
    suspend fun fetchCapabilities(forceRefresh: Boolean = false): Result<Map<String, LayerTimeInfo>> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val existing = cachedCapabilities
            if (!forceRefresh && existing != null && (now - cachedAtMillis) < 600_000L) {
                return@withContext Result.success(existing)
            }
            try {
                val url = "$WMS_BASE?service=WMS&version=1.3.0&request=GetCapabilities"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/xml,text/xml")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("EUMETSAT WMS HTTP ${response.code}")
                        )
                    }
                    val xml = response.body?.string().orEmpty()
                    if (xml.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Empty WMS capabilities"))
                    }
                    val parsed = parseCapabilitiesXml(xml)
                    cachedCapabilities = parsed
                    cachedAtMillis = now
                    Result.success(parsed)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun getProductFrames(
        product: SatelliteProduct,
        minLon: Double = REGION_MIN_LON,
        minLat: Double = REGION_MIN_LAT,
        maxLon: Double = REGION_MAX_LON,
        maxLat: Double = REGION_MAX_LAT,
        width: Int = 960,
        height: Int = 720,
        forceRefresh: Boolean = false
    ): SatelliteFeedState {
        val capResult = fetchCapabilities(forceRefresh)
        val caps = capResult.getOrNull()
        val now = System.currentTimeMillis()

        if (caps == null) {
            val err = capResult.exceptionOrNull()?.message ?: "Could not reach EUMETSAT EUMETView WMS"
            return SatelliteFeedState(
                product = product,
                frames = emptyList(),
                isLoading = false,
                sourceAvailable = false,
                errorMessage = "Meteosat-9 WMS unavailable: $err",
                capabilitiesCheckedAtMillis = now
            )
        }

        // Exact layer match or sensible fuzzy match within msg_iodc namespace
        val layerInfo = caps[product.eumetsatLayer]
            ?: caps.entries.firstOrNull { (k, _) ->
                k.startsWith("msg_iodc:") && k.contains(product.eumetsatLayer.substringAfter(":").take(5))
            }?.value

        if (layerInfo == null) {
            return SatelliteFeedState(
                product = product,
                frames = emptyList(),
                isLoading = false,
                sourceAvailable = false,
                errorMessage = "Layer ${product.eumetsatLayer} not currently published by EUMETSAT WMS.",
                capabilitiesCheckedAtMillis = now
            )
        }

        val recentTimes = layerInfo.availableIsoTimes.takeLast(8)
        val frames = recentTimes.mapNotNull { iso ->
            val millis = TimeUtils.parseUtcIsoMillis(iso) ?: return@mapNotNull null
            SatelliteFrame(
                timestampMillis = millis,
                isoUtc = iso,
                imageUrl = buildGetMapUrl(
                    layer = layerInfo.layerName,
                    isoTimeUtc = iso,
                    minLon = minLon,
                    minLat = minLat,
                    maxLon = maxLon,
                    maxLat = maxLat,
                    width = width,
                    height = height
                ),
                sourceLabel = "EUMETSAT ${layerInfo.layerName}"
            )
        }

        return if (frames.isNotEmpty()) {
            SatelliteFeedState(
                product = product,
                frames = frames,
                isLoading = false,
                sourceAvailable = true,
                errorMessage = null,
                capabilitiesCheckedAtMillis = now
            )
        } else {
            SatelliteFeedState(
                product = product,
                frames = emptyList(),
                isLoading = false,
                sourceAvailable = false,
                errorMessage = "No timed frames returned for ${layerInfo.layerName}.",
                capabilitiesCheckedAtMillis = now
            )
        }
    }

    /**
     * Builds a WMS 1.1.1 GetMap URL using EPSG:4326 lon,lat axis order (avoids 1.3.0 axis swap trap).
     */
    fun buildGetMapUrl(
        layer: String,
        isoTimeUtc: String?,
        minLon: Double = REGION_MIN_LON,
        minLat: Double = REGION_MIN_LAT,
        maxLon: Double = REGION_MAX_LON,
        maxLat: Double = REGION_MAX_LAT,
        width: Int = 960,
        height: Int = 720,
        transparent: Boolean = false
    ): String {
        val bbox = String.format(Locale.US, "%.2f,%.2f,%.2f,%.2f", minLon, minLat, maxLon, maxLat)
        val encodedLayer = URLEncoder.encode(layer, "UTF-8")
        val timeParam = if (!isoTimeUtc.isNullOrBlank()) {
            "&TIME=${URLEncoder.encode(isoTimeUtc, "UTF-8")}"
        } else ""
        return "$WMS_BASE?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap" +
            "&LAYERS=$encodedLayer&STYLES=&SRS=EPSG:4326" +
            "&BBOX=$bbox&WIDTH=$width&HEIGHT=$height&FORMAT=image/png" +
            "&TRANSPARENT=${transparent.toString().uppercase(Locale.US)}$timeParam"
    }

    private fun parseCapabilitiesXml(xml: String): Map<String, LayerTimeInfo> {
        val results = linkedMapOf<String, LayerTimeInfo>()
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var inLayerDepth = 0
        var currentName: String? = null
        var currentTimes: List<String> = emptyList()
        var currentTag: String? = null
        var readingTimeDim = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (parser.name == "Layer") {
                        inLayerDepth++
                        if (inLayerDepth >= 2) {
                            currentName = null
                            currentTimes = emptyList()
                        }
                    } else if (parser.name == "Dimension" && parser.getAttributeValue(null, "name") == "time") {
                        readingTimeDim = true
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isNotEmpty() && inLayerDepth >= 2) {
                        when {
                            currentTag == "Name" && currentName == null -> currentName = text
                            readingTimeDim && currentName?.startsWith("msg_iodc:") == true -> {
                                currentTimes = expandTimeDimension(text)
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "Dimension") {
                        readingTimeDim = false
                    } else if (parser.name == "Layer") {
                        val name = currentName
                        if (name != null && name.startsWith("msg_iodc:")) {
                            results[name] = LayerTimeInfo(name, currentTimes)
                        }
                        inLayerDepth = (inLayerDepth - 1).coerceAtLeast(0)
                    }
                    currentTag = null
                }
            }
            event = parser.next()
        }
        return results
    }

    /**
     * Expands comma-separated ISO timestamps or takes the latest slice of an ISO8601 interval
     * (e.g. "2026-12-28T06:00:00Z/2026-12-28T13:00:00Z/PT15M").
     */
    private fun expandTimeDimension(raw: String): List<String> {
        val parts = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val expanded = mutableListOf<String>()
        for (p in parts) {
            if (p.contains("/")) {
                val segs = p.split("/")
                if (segs.size == 3) {
                    val endMs = TimeUtils.parseUtcIsoMillis(segs[1])
                    val stepMs = parseIsoDurationMillis(segs[2])
                    val startMs = TimeUtils.parseUtcIsoMillis(segs[0])
                    if (startMs != null && endMs != null && stepMs > 0L) {
                        // Only synthesize the last 8 ACTUAL published frame slots inside the interval
                        val count = 8
                        val first = (endMs - stepMs * (count - 1)).coerceAtLeast(startMs)
                        var t = endMs
                        val slot = mutableListOf<String>()
                        while (t >= first && slot.size < count) {
                            slot.add(formatUtcIso(t))
                            t -= stepMs
                        }
                        expanded.addAll(slot.reversed())
                    } else if (endMs != null) {
                        expanded.add(segs[1])
                    }
                }
            } else {
                expanded.add(p)
            }
        }
        return expanded.distinct()
    }

    private fun parseIsoDurationMillis(period: String): Long {
        val regex = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?")
        val match = regex.matchEntire(period.trim()) ?: return 900_000L
        val h = match.groupValues[1].toLongOrNull() ?: 0L
        val m = match.groupValues[2].toLongOrNull() ?: 0L
        val s = match.groupValues[3].toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L
    }

    private fun formatUtcIso(epochMs: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.000'Z'", Locale.US).apply {
            timeZone = TimeUtils.UTC_ZONE
        }
        return sdf.format(java.util.Date(epochMs))
    }

    companion object {
        const val WMS_BASE = "https://view.eumetsat.int/geoserver/wms"

        // Wide Pakistan + Northern India + Arabian Sea + Bay of Bengal + Afghanistan + Iran + Central Asia
        const val REGION_MIN_LON = 46.0
        const val REGION_MAX_LON = 96.0
        const val REGION_MIN_LAT = 6.0
        const val REGION_MAX_LAT = 44.0

        // Focused Pakistan bounds
        const val PAK_MIN_LON = 58.0
        const val PAK_MAX_LON = 80.0
        const val PAK_MIN_LAT = 21.0
        const val PAK_MAX_LAT = 39.0
    }
}
