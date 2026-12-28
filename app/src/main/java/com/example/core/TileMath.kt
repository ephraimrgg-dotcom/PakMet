package com.example.core

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Web Mercator (EPSG:3857) slippy map projection math for georeferenced overlays and tile grids.
 */
object TileMath {

    fun lonToTileX(lon: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        return ((lon + 180.0) / 360.0) * n
    }

    fun latToTileY(lat: Double, zoom: Int): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val latRad = Math.toRadians(clamped)
        val n = 2.0.pow(zoom)
        return ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n
    }

    fun tileXToLon(x: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        return x / n * 360.0 - 180.0
    }

    fun tileYToLat(y: Double, zoom: Int): Double {
        val n = 2.0.pow(zoom)
        val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
        return Math.toDegrees(latRad)
    }

    fun wrapTileX(x: Int, zoom: Int): Int {
        val max = 1 shl zoom
        return ((x % max) + max) % max
    }

    /**
     * Converts a geographic coordinate to normalized [0..1] position within a lat/lon bounding box.
     */
    fun projectInBounds(
        lat: Double,
        lon: Double,
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double
    ): Pair<Float, Float> {
        val x = ((lon - minLon) / (maxLon - minLon)).toFloat()
        val y = ((maxLat - lat) / (maxLat - minLat)).toFloat()
        return x to y
    }

    /**
     * Converts a geographic bounding box to Web Mercator EPSG:3857 meters (for exact WMS alignment).
     */
    fun lonToMercatorX(lon: Double): Double = lon * 20037508.34 / 180.0

    fun latToMercatorY(lat: Double): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val y = ln(tan((90.0 + clamped) * PI / 360.0)) / (PI / 180.0)
        return y * 20037508.34 / 180.0
    }
}
