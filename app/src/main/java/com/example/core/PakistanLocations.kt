package com.example.core

import com.example.domain.CityLocation
import com.example.domain.PakistanProvince

/**
 * Curated catalog of 68 cities, towns, and meteorological hubs covering all
 * 7 provinces & territories of Pakistan. Open-Meteo Geocoding augments this for ANY town.
 */
object PakistanLocations {

    val DEFAULT_CITY = CityLocation(
        id = "islamabad",
        name = "Islamabad",
        province = PakistanProvince.ICT,
        latitude = 33.6844,
        longitude = 73.0479,
        elevationM = 540
    )

    val ALL: List<CityLocation> = listOf(
        // Islamabad Capital Territory
        DEFAULT_CITY,

        // Punjab
        CityLocation("lahore", "Lahore", PakistanProvince.PUNJAB, 31.5497, 74.3436, 217),
        CityLocation("rawalpindi", "Rawalpindi", PakistanProvince.PUNJAB, 33.5651, 73.0169, 508),
        CityLocation("faisalabad", "Faisalabad", PakistanProvince.PUNJAB, 31.4504, 73.1350, 184),
        CityLocation("multan", "Multan", PakistanProvince.PUNJAB, 30.1575, 71.5249, 122),
        CityLocation("sialkot", "Sialkot", PakistanProvince.PUNJAB, 32.4945, 74.5229, 256),
        CityLocation("gujranwala", "Gujranwala", PakistanProvince.PUNJAB, 32.1877, 74.1945, 226),
        CityLocation("bahawalpur", "Bahawalpur", PakistanProvince.PUNJAB, 29.3956, 71.6836, 117),
        CityLocation("sargodha", "Sargodha", PakistanProvince.PUNJAB, 32.0836, 72.6711, 189),
        CityLocation("gujrat", "Gujrat", PakistanProvince.PUNJAB, 32.5731, 74.0750, 233),
        CityLocation("jhelum", "Jhelum", PakistanProvince.PUNJAB, 32.9425, 73.7257, 234),
        CityLocation("murree", "Murree", PakistanProvince.PUNJAB, 33.9070, 73.3943, 2291),
        CityLocation("dera_ghazi_khan", "Dera Ghazi Khan", PakistanProvince.PUNJAB, 30.0489, 70.6455, 118),
        CityLocation("rahim_yar_khan", "Rahim Yar Khan", PakistanProvince.PUNJAB, 28.4212, 70.2989, 88),
        CityLocation("sahiwal", "Sahiwal", PakistanProvince.PUNJAB, 30.6682, 73.1114, 152),
        CityLocation("okara", "Okara", PakistanProvince.PUNJAB, 30.8081, 73.4458, 173),
        CityLocation("mianwali", "Mianwali", PakistanProvince.PUNJAB, 32.5839, 71.5370, 210),
        CityLocation("chakwal", "Chakwal", PakistanProvince.PUNJAB, 32.9328, 72.8630, 524),
        CityLocation("attock", "Attock", PakistanProvince.PUNJAB, 33.7660, 72.3609, 348),
        CityLocation("kasur", "Kasur", PakistanProvince.PUNJAB, 31.1156, 74.4467, 218),
        CityLocation("sheikhupura", "Sheikhupura", PakistanProvince.PUNJAB, 31.7131, 73.9783, 236),
        CityLocation("jhang", "Jhang", PakistanProvince.PUNJAB, 31.2698, 72.3181, 158),
        CityLocation("bhakkar", "Bhakkar", PakistanProvince.PUNJAB, 31.6253, 71.0657, 159),
        CityLocation("bahawalnagar", "Bahawalnagar", PakistanProvince.PUNJAB, 29.9987, 73.2536, 163),

        // Sindh
        CityLocation("karachi", "Karachi", PakistanProvince.SINDH, 24.8607, 67.0011, 8),
        CityLocation("hyderabad", "Hyderabad", PakistanProvince.SINDH, 25.3960, 68.3578, 13),
        CityLocation("sukkur", "Sukkur", PakistanProvince.SINDH, 27.7052, 68.8574, 67),
        CityLocation("larkana", "Larkana", PakistanProvince.SINDH, 27.5590, 68.2120, 49),
        CityLocation("nawabshah", "Nawabshah", PakistanProvince.SINDH, 26.2483, 68.4096, 31),
        CityLocation("mirpur_khas", "Mirpur Khas", PakistanProvince.SINDH, 25.5276, 69.0159, 19),
        CityLocation("jacobabad", "Jacobabad", PakistanProvince.SINDH, 28.2810, 68.4388, 56),
        CityLocation("badin", "Badin", PakistanProvince.SINDH, 24.6560, 68.8380, 10),
        CityLocation("thatta", "Thatta", PakistanProvince.SINDH, 24.7461, 67.9243, 12),
        CityLocation("khairpur", "Khairpur", PakistanProvince.SINDH, 27.5295, 68.7592, 61),
        CityLocation("dadu", "Dadu", PakistanProvince.SINDH, 26.7329, 67.7763, 41),
        CityLocation("umerkot", "Umerkot", PakistanProvince.SINDH, 25.3616, 69.7362, 23),
        CityLocation("mithi", "Mithi", PakistanProvince.SINDH, 24.7370, 69.7971, 42),

        // Khyber Pakhtunkhwa
        CityLocation("peshawar", "Peshawar", PakistanProvince.KP, 34.0151, 71.5249, 359),
        CityLocation("abbottabad", "Abbottabad", PakistanProvince.KP, 34.1688, 73.2215, 1256),
        CityLocation("swat", "Mingora (Swat)", PakistanProvince.KP, 34.7717, 72.3602, 984),
        CityLocation("mardan", "Mardan", PakistanProvince.KP, 34.1986, 72.0404, 283),
        CityLocation("chitral", "Chitral", PakistanProvince.KP, 35.8518, 71.7864, 1500),
        CityLocation("naran", "Naran", PakistanProvince.KP, 34.9093, 73.6507, 2409),
        CityLocation("mansehra", "Mansehra", PakistanProvince.KP, 34.3333, 73.2000, 1088),
        CityLocation("kohat", "Kohat", PakistanProvince.KP, 33.5889, 71.4429, 489),
        CityLocation("bannu", "Bannu", PakistanProvince.KP, 32.9889, 70.6056, 371),
        CityLocation("dera_ismail_khan", "Dera Ismail Khan", PakistanProvince.KP, 31.8326, 70.9024, 165),
        CityLocation("dir", "Dir", PakistanProvince.KP, 35.2074, 71.8768, 1420),
        CityLocation("haripur", "Haripur", PakistanProvince.KP, 33.9942, 72.9333, 520),
        CityLocation("nowshera", "Nowshera", PakistanProvince.KP, 34.0153, 71.9747, 290),

        // Balochistan
        CityLocation("quetta", "Quetta", PakistanProvince.BALOCHISTAN, 30.1798, 66.9750, 1680),
        CityLocation("gwadar", "Gwadar", PakistanProvince.BALOCHISTAN, 25.1216, 62.3254, 10),
        CityLocation("turbat", "Turbat", PakistanProvince.BALOCHISTAN, 26.0020, 63.0440, 129),
        CityLocation("zhob", "Zhob", PakistanProvince.BALOCHISTAN, 31.3417, 69.4486, 1405),
        CityLocation("khuzdar", "Khuzdar", PakistanProvince.BALOCHISTAN, 27.8000, 66.6167, 1237),
        CityLocation("sibi", "Sibi", PakistanProvince.BALOCHISTAN, 29.5430, 67.8773, 133),
        CityLocation("chaman", "Chaman", PakistanProvince.BALOCHISTAN, 30.9210, 66.4597, 1338),
        CityLocation("panjgur", "Panjgur", PakistanProvince.BALOCHISTAN, 26.9718, 64.0882, 981),
        CityLocation("pasni", "Pasni", PakistanProvince.BALOCHISTAN, 25.2631, 63.4692, 10),
        CityLocation("ormara", "Ormara", PakistanProvince.BALOCHISTAN, 25.2088, 64.6357, 10),
        CityLocation("jiwani", "Jiwani", PakistanProvince.BALOCHISTAN, 25.0538, 61.7429, 57),
        CityLocation("ziarat", "Ziarat", PakistanProvince.BALOCHISTAN, 30.3824, 67.7256, 2543),
        CityLocation("nushki", "Nushki", PakistanProvince.BALOCHISTAN, 29.5522, 66.0215, 1020),
        CityLocation("loralai", "Loralai", PakistanProvince.BALOCHISTAN, 30.3705, 68.5979, 1433),

        // Gilgit-Baltistan
        CityLocation("gilgit", "Gilgit", PakistanProvince.GB, 35.9208, 74.3142, 1500),
        CityLocation("skardu", "Skardu", PakistanProvince.GB, 35.2971, 75.6333, 2228),
        CityLocation("hunza", "Karimabad (Hunza)", PakistanProvince.GB, 36.3167, 74.6500, 2438),
        CityLocation("chilas", "Chilas", PakistanProvince.GB, 35.4206, 74.0967, 1265),
        CityLocation("astore", "Astore", PakistanProvince.GB, 35.3667, 74.8500, 2546),
        CityLocation("gupis", "Gupis", PakistanProvince.GB, 36.2286, 73.4436, 2156),

        // Azad Jammu & Kashmir
        CityLocation("muzaffarabad", "Muzaffarabad", PakistanProvince.AJK, 34.3700, 73.4711, 737),
        CityLocation("mirpur", "Mirpur", PakistanProvince.AJK, 33.1484, 73.7518, 459),
        CityLocation("rawalakot", "Rawalakot", PakistanProvince.AJK, 33.8578, 73.7604, 1638),
        CityLocation("kotli", "Kotli", PakistanProvince.AJK, 33.5184, 73.9022, 610),
        CityLocation("neelum", "Athmuqam (Neelum)", PakistanProvince.AJK, 34.5880, 73.9090, 1371)
    )

    val HOME_QUICK_CITIES: List<String> = listOf(
        "islamabad", "lahore", "karachi", "peshawar", "quetta", "gilgit", "muzaffarabad", "multan"
    )

    fun byProvince(province: PakistanProvince): List<CityLocation> =
        ALL.filter { it.province == province }.sortedBy { it.name }

    fun findById(id: String): CityLocation? = ALL.find { it.id == id }
}
