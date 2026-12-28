package com.example.core

/**
 * WMO Weather Interpretation Code (WW) mapping for consistent descriptions and icon styles.
 */
enum class WeatherVisualType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    CLOUDY,
    OVERCAST,
    FOG,
    HAZE,
    RAIN,
    HEAVY_RAIN,
    THUNDERSTORM,
    SNOW,
    WINDY
}

object WeatherCodeUtils {

    fun describe(code: Int?): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45 -> "Fog"
        48 -> "Rime Fog"
        51 -> "Light Drizzle"
        53 -> "Moderate Drizzle"
        55 -> "Dense Drizzle"
        56, 57 -> "Freezing Drizzle"
        61 -> "Light Rain"
        63 -> "Moderate Rain"
        65 -> "Heavy Rain"
        66, 67 -> "Freezing Rain"
        71 -> "Light Snow"
        73 -> "Moderate Snow"
        75 -> "Heavy Snow"
        77 -> "Snow Grains"
        80 -> "Light Showers"
        81 -> "Moderate Showers"
        82 -> "Violent Showers"
        85 -> "Light Snow Showers"
        86 -> "Heavy Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Severe Thunderstorm & Hail"
        else -> "Mixed / Unavailable"
    }

    fun visualType(code: Int?, isDay: Boolean = true, windKmh: Double? = null): WeatherVisualType {
        if (code == null) {
            return if ((windKmh ?: 0.0) >= 35.0) WeatherVisualType.WINDY else WeatherVisualType.PARTLY_CLOUDY_DAY
        }
        return when (code) {
            0, 1 -> if ((windKmh ?: 0.0) >= 42.0) WeatherVisualType.WINDY
            else if (isDay) WeatherVisualType.CLEAR_DAY else WeatherVisualType.CLEAR_NIGHT
            2 -> if (isDay) WeatherVisualType.PARTLY_CLOUDY_DAY else WeatherVisualType.PARTLY_CLOUDY_NIGHT
            3 -> WeatherVisualType.OVERCAST
            45, 48 -> WeatherVisualType.FOG
            51, 53, 55, 56, 57, 61, 63, 80 -> WeatherVisualType.RAIN
            65, 66, 67, 81, 82 -> WeatherVisualType.HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> WeatherVisualType.SNOW
            95, 96, 99 -> WeatherVisualType.THUNDERSTORM
            else -> WeatherVisualType.CLOUDY
        }
    }

    fun visualFromMetar(wxString: String?, cloudCoverCode: String?, isDay: Boolean = true): WeatherVisualType {
        val wx = wxString.orEmpty().uppercase()
        return when {
            wx.contains("TS") -> WeatherVisualType.THUNDERSTORM
            wx.contains("SN") || wx.contains("SG") -> WeatherVisualType.SNOW
            wx.contains("+RA") || wx.contains("SHRA") -> WeatherVisualType.HEAVY_RAIN
            wx.contains("RA") || wx.contains("DZ") -> WeatherVisualType.RAIN
            wx.contains("FG") -> WeatherVisualType.FOG
            wx.contains("HZ") || wx.contains("DU") || wx.contains("SA") || wx.contains("BR") -> WeatherVisualType.HAZE
            cloudCoverCode == "OVC" -> WeatherVisualType.OVERCAST
            cloudCoverCode == "BKN" -> WeatherVisualType.CLOUDY
            cloudCoverCode == "SCT" || cloudCoverCode == "FEW" ->
                if (isDay) WeatherVisualType.PARTLY_CLOUDY_DAY else WeatherVisualType.PARTLY_CLOUDY_NIGHT
            else -> if (isDay) WeatherVisualType.CLEAR_DAY else WeatherVisualType.CLEAR_NIGHT
        }
    }
}
