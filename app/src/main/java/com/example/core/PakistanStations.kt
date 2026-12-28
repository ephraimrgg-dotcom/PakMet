package com.example.core

import com.example.domain.PakistanProvince

/**
 * Verified real Pakistan ICAO airport meteorological stations (queried via AviationWeather.gov METAR).
 */
data class StationMetadata(
    val icao: String,
    val name: String,
    val city: String,
    val province: PakistanProvince,
    val latitude: Double,
    val longitude: Double,
    val elevationM: Int
)

object PakistanStations {
    val ALL: List<StationMetadata> = listOf(
        StationMetadata("OPKC", "Jinnah International", "Karachi", PakistanProvince.SINDH, 24.9065, 67.1608, 30),
        StationMetadata("OPLA", "Allama Iqbal International", "Lahore", PakistanProvince.PUNJAB, 31.5216, 74.4036, 217),
        StationMetadata("OPIS", "Islamabad International", "Islamabad", PakistanProvince.ICT, 33.5490, 72.8257, 508),
        StationMetadata("OPPS", "Bacha Khan International", "Peshawar", PakistanProvince.KP, 33.9939, 71.5146, 353),
        StationMetadata("OPQT", "Quetta International", "Quetta", PakistanProvince.BALOCHISTAN, 30.2514, 66.9378, 1605),
        StationMetadata("OPMT", "Multan International", "Multan", PakistanProvince.PUNJAB, 30.2032, 71.4191, 123),
        StationMetadata("OPFA", "Faisalabad International", "Faisalabad", PakistanProvince.PUNJAB, 31.3650, 72.9948, 185),
        StationMetadata("OPST", "Sialkot International", "Sialkot", PakistanProvince.PUNJAB, 32.5356, 74.3639, 255),
        StationMetadata("OPBW", "Bahawalpur Airport", "Bahawalpur", PakistanProvince.PUNJAB, 29.3481, 71.7180, 119),
        StationMetadata("OPRK", "Shaikh Zayed Intl", "Rahim Yar Khan", PakistanProvince.PUNJAB, 28.3839, 70.2796, 83),
        StationMetadata("OPDG", "Dera Ghazi Khan Intl", "D.G. Khan", PakistanProvince.PUNJAB, 29.9608, 70.4858, 149),
        StationMetadata("OPSK", "Sukkur Airport", "Sukkur", PakistanProvince.SINDH, 27.7219, 68.7917, 60),
        StationMetadata("OPNH", "Nawabshah Airport", "Nawabshah", PakistanProvince.SINDH, 26.2194, 68.3900, 29),
        StationMetadata("OPMJ", "Moenjodaro Airport", "Moenjodaro", PakistanProvince.SINDH, 27.3353, 68.1431, 47),
        StationMetadata("OPGD", "Gwadar International", "Gwadar", PakistanProvince.BALOCHISTAN, 25.2333, 62.3295, 29),
        StationMetadata("OPPG", "Panjgur Airport", "Panjgur", PakistanProvince.BALOCHISTAN, 26.9547, 64.1325, 1002),
        StationMetadata("OPJI", "Jiwani Airport", "Jiwani", PakistanProvince.BALOCHISTAN, 25.0678, 61.8054, 56),
        StationMetadata("OPOR", "Ormara Airport", "Ormara", PakistanProvince.BALOCHISTAN, 25.2747, 64.5861, 3),
        StationMetadata("OPPI", "Pasni Airport", "Pasni", PakistanProvince.BALOCHISTAN, 25.2900, 63.3442, 10),
        StationMetadata("OPZB", "Zhob Airport", "Zhob", PakistanProvince.BALOCHISTAN, 31.3583, 69.4636, 1441),
        StationMetadata("OPSS", "Saidu Sharif Airport", "Swat", PakistanProvince.KP, 34.8136, 72.3528, 970),
        StationMetadata("OPCH", "Chitral Airport", "Chitral", PakistanProvince.KP, 35.8866, 71.8006, 1500),
        StationMetadata("OPDI", "Dera Ismail Khan Airport", "D.I. Khan", PakistanProvince.KP, 31.9092, 70.8964, 179),
        StationMetadata("OPBN", "Bannu Airport", "Bannu", PakistanProvince.KP, 32.9722, 70.5250, 404),
        StationMetadata("OPGT", "Gilgit Airport", "Gilgit", PakistanProvince.GB, 35.9188, 74.3336, 1462),
        StationMetadata("OPSD", "Skardu Airport", "Skardu", PakistanProvince.GB, 35.3355, 75.5360, 2230),
        StationMetadata("OPMF", "Muzaffarabad Airport", "Muzaffarabad", PakistanProvince.AJK, 34.3389, 73.5086, 820)
    )

    val ICAO_QUERY_STRING: String = ALL.joinToString(",") { it.icao }

    private val byIcaoMap = ALL.associateBy { it.icao }

    fun find(icao: String): StationMetadata? = byIcaoMap[icao.uppercase()]
}
