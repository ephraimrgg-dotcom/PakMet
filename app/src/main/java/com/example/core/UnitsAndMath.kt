package com.example.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Standard meteorological unit conversions and verified atmospheric thermodynamic formulas.
 */
object UnitsAndMath {

    fun knotsToKmh(knots: Double): Double = knots * 1.852

    fun kmhToKnots(kmh: Double): Double = kmh / 1.852

    fun statuteMilesToKm(miles: Double): Double = miles * 1.60934

    fun degreesToCompass(degrees: Double?): String {
        if (degrees == null || degrees.isNaN()) return "--"
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val dirs = arrayOf(
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
        )
        val idx = ((normalized + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }

    /**
     * Computes relative humidity (%) from ambient temperature and dew point (°C)
     * using the August-Roche-Magnus approximation. Returns null if inputs are missing.
     */
    fun computeRelativeHumidity(tempC: Double?, dewPointC: Double?): Double? {
        if (tempC == null || dewPointC == null) return null
        val a = 17.625
        val b = 243.04
        val num = exp((a * dewPointC) / (b + dewPointC))
        val den = exp((a * tempC) / (b + tempC))
        return ((num / den) * 100.0).coerceIn(0.0, 100.0)
    }

    /**
     * Computes dew point (°C) from ambient temperature (°C) and relative humidity (%).
     */
    fun computeDewPoint(tempC: Double?, rhPercent: Double?): Double? {
        if (tempC == null || rhPercent == null || rhPercent <= 0.0) return null
        val a = 17.625
        val b = 243.04
        val rh = rhPercent.coerceIn(1.0, 100.0)
        val gamma = ln(rh / 100.0) + (a * tempC) / (b + tempC)
        return (b * gamma) / (a - gamma)
    }

    /**
     * Espy's LCL height approximation (meters AGL): 125 * (T - Td).
     */
    fun computeLclMeters(tempC: Double?, dewPointC: Double?): Double? {
        if (tempC == null || dewPointC == null) return null
        return (125.0 * (tempC - dewPointC)).coerceAtLeast(0.0)
    }

    /**
     * George's K-Index: (T850 - T500) + Td850 - (T700 - Td700).
     */
    fun computeKIndex(
        t850: Double?,
        td850: Double?,
        t700: Double?,
        td700: Double?,
        t500: Double?
    ): Double? {
        if (t850 == null || td850 == null || t700 == null || td700 == null || t500 == null) return null
        return (t850 - t500) + td850 - (t700 - td700)
    }

    /**
     * Total Totals Index (TT): (T850 - T500) + (Td850 - T500).
     */
    fun computeTotalTotals(t850: Double?, td850: Double?, t500: Double?): Double? {
        if (t850 == null || td850 == null || t500 == null) return null
        return (t850 - t500) + (td850 - t500)
    }

    /**
     * Converts wind speed and meteorological direction ("from" degrees) into (u, v) vector components.
     */
    fun windToUv(speed: Double, fromDeg: Double): Pair<Double, Double> {
        val rad = Math.toRadians(fromDeg)
        val u = -speed * sin(rad)
        val v = -speed * cos(rad)
        return u to v
    }

    /**
     * Computes magnitude of vector bulk wind shear between two atmospheric levels (in same speed unit).
     */
    fun computeBulkShear(
        speedLow: Double?,
        dirLow: Double?,
        speedHigh: Double?,
        dirHigh: Double?
    ): Double? {
        if (speedLow == null || dirLow == null || speedHigh == null || dirHigh == null) return null
        val (u1, v1) = windToUv(speedLow, dirLow)
        val (u2, v2) = windToUv(speedHigh, dirHigh)
        val du = u2 - u1
        val dv = v2 - v1
        return sqrt(du * du + dv * dv)
    }

    fun formatShearDirection(u: Double, v: Double): String {
        val deg = (Math.toDegrees(atan2(u, v)) + 360.0) % 360.0
        return "${deg.roundToInt()}°"
    }
}
