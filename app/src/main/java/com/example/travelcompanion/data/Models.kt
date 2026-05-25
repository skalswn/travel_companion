package com.example.travelcompanion.data

/**
 * One row of the travel plan. The fields up to [remark] come from the bundled
 * itinerary.json (originally exported from the trip Excel). [weather] and
 * [userMemo] are filled in by the user on-device and persisted locally.
 */
data class ItineraryItem(
    val id: Int,
    val date: String,
    val startTime: String = "",
    val endTime: String = "",
    val title: String = "",
    val amountJpy: Int? = null,
    val category: String = "",
    val memo: String = "",
    val remark: String = "",
    /** "교통편 정리" column: which train/bus/ferry + times for this leg. */
    val transport: String = "",
    val weather: String? = null,
    val userMemo: String? = null
)

/** Top-level shape of itinerary.json. */
data class ItineraryDoc(
    val title: String = "",
    val generatedFrom: String = "",
    val items: List<ItineraryItem> = emptyList()
)

/** User edits stored per item id, kept separate from the read-only base data. */
data class Override(
    val weather: String? = null,
    val userMemo: String? = null
)

/** A curated point of interest from assets/places.json (real coordinates). */
data class Place(
    val id: Int,
    val name: String,
    val category: String = "",
    val area: String = "",
    val lat: Double,
    val lng: Double,
    val note: String = ""
)

data class PlacesDoc(
    val title: String = "",
    val places: List<Place> = emptyList()
)

/** A restaurant returned live from the Overpass (OpenStreetMap) API. */
data class NearbyPlace(
    val name: String,
    val kind: String,
    val lat: Double,
    val lng: Double,
    val distanceM: Int
)

/**
 * One curated restaurant candidate from the Excel "식사" sheet. Offline-browsable;
 * tapping [tabelog] / [google] hands off to the browser/Maps where the rating shows.
 */
data class MealOption(
    val date: String = "",
    val mealType: String = "",
    val area: String = "",
    val name: String = "",
    val genre: String = "",
    val tabelog: String = "",
    val google: String = "",
    val memo: String = "",
    val price: String = ""
)

data class MealDoc(val meals: List<MealOption> = emptyList())

/** A named amount (budget line). */
data class AmountItem(val name: String = "", val amount: Int = 0)

/** The "예산" sheet: per-category JPY plus KRW lines (air/lodging) and rate. */
data class BudgetDoc(
    val categoriesJpy: List<AmountItem> = emptyList(),
    val totalJpy: Int = 0,
    val krwItems: List<AmountItem> = emptyList(),
    val totalKrw: Int = 0,
    val rate: Double = 0.0
)

/** One row of the "이동URL_승차위치" transport reference sheet. */
data class TransportRef(
    val date: String = "",
    val segment: String = "",
    val pass: String = "",
    val boardAt: String = "",
    val mode: String = "",
    val alightAt: String = "",
    val checkpoint: String = "",
    val urls: List<String> = emptyList(),
    val memo: String = ""
)

data class TransportDoc(
    val refs: List<TransportRef> = emptyList(),
    /** Which legs the wide pass covers vs. pay-separately (from "백업 교통편"). */
    val passNote: String = ""
)

/**
 * One offline weather cell: a trip [date] and time [slot]. Pre-seeded blank and
 * edited/updated manually, so the app needs no network to show the forecast table.
 */
data class WeatherSlot(
    val date: String = "",
    val slot: String = "",
    val hour: Int = 12,
    val emoji: String = "🌡️",
    val desc: String = "미설정",
    val tempC: Int? = null
)

data class WeatherTableDoc(
    val place: String = "다카마쓰",
    val lat: Double = 34.34028,
    val lng: Double = 134.04639,
    val slots: List<WeatherSlot> = emptyList()
)

/** Whether an itinerary item is done / happening now / still ahead (vs the clock). */
enum class ItemStatus { COMPLETED, CURRENT, UPCOMING, NONE }

// --- Menu sections: packing checklist, links, notices, weather ---

data class PackingGroup(val title: String = "", val items: List<String> = emptyList())
data class PackingDoc(val groups: List<PackingGroup> = emptyList())

data class LinkItem(val title: String = "", val url: String = "", val desc: String = "")
data class LinksDoc(val links: List<LinkItem> = emptyList())

data class Notice(val icon: String = "", val title: String = "", val body: String = "")
data class NoticesDoc(
    val weatherLat: Double = 34.34028,
    val weatherLng: Double = 134.04639,
    val weatherPlace: String = "",
    val notices: List<Notice> = emptyList()
)

/** One day of forecast from Open-Meteo (keyless). */
data class DailyWeather(
    val date: String,
    val description: String,
    val emoji: String,
    val maxC: Int,
    val minC: Int
)

data class WeatherInfo(
    val place: String,
    val currentC: Int,
    val description: String,
    val emoji: String,
    val days: List<DailyWeather>
)
