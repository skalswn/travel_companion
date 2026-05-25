package com.example.travelcompanion.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.DateUtil
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Single source of truth for the whole travel plan.
 *
 * Offline-first by design: the app ships every section as a bundled JSON asset
 * (itinerary, meals, budget, transport, links, weather), generated from the trip
 * Excel, so it works in Japan with no signal and no setup. The network is touched
 * only when the user explicitly asks for it (manual weather update); everything
 * else that needs the internet (maps, Tabelog, directions) is handed off to a
 * link the user taps. The user may also re-import an updated Excel on-device.
 */
class ItineraryRepository(private val context: Context) {

    private val gson = Gson()
    private val prefs = context.getSharedPreferences("travel_companion", Context.MODE_PRIVATE)

    // ---- itinerary (working set overrides imported overrides bundled) -------

    fun getItems(): List<ItineraryItem> = loadWorking() ?: baseItems()

    private fun baseItems(): List<ItineraryItem> = loadImported()?.items ?: loadBundledDoc().items

    private fun loadWorking(): List<ItineraryItem>? =
        prefs.getString(KEY_WORKING, null)?.let {
            gson.fromJson(it, object : TypeToken<List<ItineraryItem>>() {}.type)
        }

    private fun saveItems(items: List<ItineraryItem>) {
        prefs.edit().putString(KEY_WORKING, gson.toJson(items)).apply()
    }

    fun docTitle(): String = (loadImported() ?: loadBundledDoc()).title

    fun isImported(): Boolean = prefs.contains(KEY_IMPORTED)

    fun saveOverride(id: Int, weather: String?, userMemo: String?) =
        saveItems(getItems().map {
            if (it.id == id) it.copy(weather = weather?.ifBlank { null }, userMemo = userMemo?.ifBlank { null }) else it
        })

    fun updateItem(item: ItineraryItem) =
        saveItems(getItems().map { if (it.id == item.id) item else it })

    fun addItem(item: ItineraryItem) {
        val items = getItems()
        val newId = (items.maxOfOrNull { it.id } ?: 0) + 1
        saveItems(items + item.copy(id = newId))
    }

    fun deleteItem(id: Int) = saveItems(getItems().filterNot { it.id == id })

    // ---- bundled / imported section loaders --------------------------------

    fun loadPlaces(): List<Place> = asset("places.json", PlacesDoc::class.java)?.places ?: emptyList()

    fun loadMeals(): List<MealOption> =
        (importedJson(KEY_MEALS, MealDoc::class.java) ?: asset("meals.json", MealDoc::class.java))?.meals
            ?: emptyList()

    fun loadBudget(): BudgetDoc =
        importedJson(KEY_BUDGET, BudgetDoc::class.java) ?: asset("budget.json", BudgetDoc::class.java) ?: BudgetDoc()

    fun loadTransport(): TransportDoc =
        importedJson(KEY_TRANSPORT, TransportDoc::class.java) ?: asset("transport.json", TransportDoc::class.java)
            ?: TransportDoc()

    fun loadLinks(): List<LinkItem> =
        (importedJson(KEY_LINKS, LinksDoc::class.java) ?: asset("links.json", LinksDoc::class.java))?.links
            ?: emptyList()

    fun loadPacking(): List<PackingGroup> = asset("packing.json", PackingDoc::class.java)?.groups ?: emptyList()

    fun loadNotices(): NoticesDoc = asset("notices.json", NoticesDoc::class.java) ?: NoticesDoc()

    fun checkedPacking(): Set<String> {
        val json = prefs.getString(KEY_PACKING, null) ?: return emptySet()
        return gson.fromJson(json, object : TypeToken<Set<String>>() {}.type) ?: emptySet()
    }

    fun togglePacking(item: String) {
        val set = checkedPacking().toMutableSet()
        if (!set.add(item)) set.remove(item)
        prefs.edit().putString(KEY_PACKING, gson.toJson(set)).apply()
    }

    // ---- offline weather table (manual update only) ------------------------

    /** Bundled weather table merged with the user's per-slot edits. */
    fun loadWeatherTable(): WeatherTableDoc {
        val base = asset("weather.json", WeatherTableDoc::class.java) ?: WeatherTableDoc()
        val edits = weatherEdits()
        if (edits.isEmpty()) return base
        return base.copy(slots = base.slots.map { edits[key(it.date, it.slot)] ?: it })
    }

    private fun weatherEdits(): Map<String, WeatherSlot> {
        val json = prefs.getString(KEY_WEATHER, null) ?: return emptyMap()
        val list: List<WeatherSlot> = gson.fromJson(json, object : TypeToken<List<WeatherSlot>>() {}.type)
        return list.associateBy { key(it.date, it.slot) }
    }

    private fun saveWeatherEdits(map: Map<String, WeatherSlot>) {
        prefs.edit().putString(KEY_WEATHER, gson.toJson(map.values.toList())).apply()
    }

    fun saveWeatherSlot(slot: WeatherSlot) {
        val map = weatherEdits().toMutableMap()
        map[key(slot.date, slot.slot)] = slot
        saveWeatherEdits(map)
    }

    /**
     * Manually pull the live forecast (Open-Meteo, keyless) and fill each slot
     * by matching its trip date + hour. Only runs when the user taps update.
     */
    fun updateWeatherOnline(year: Int) {
        val table = loadWeatherTable()
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${table.lat}&longitude=${table.lng}" +
            "&hourly=temperature_2m,weather_code&timezone=Asia%2FTokyo&forecast_days=16"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("User-Agent", "TravelCompanion/1.0 (Android)")
        }
        val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val temps = hourly.getJSONArray("temperature_2m")
        val codes = hourly.getJSONArray("weather_code")
        // index "2026-05-27T09" -> position
        val byKey = HashMap<String, Int>()
        for (i in 0 until times.length()) byKey[times.getString(i).substring(0, 13)] = i

        val map = weatherEdits().toMutableMap()
        table.slots.forEach { slot ->
            val iso = isoDate(slot.date, year) ?: return@forEach
            val k = "%sT%02d".format(iso, slot.hour)
            val pos = byKey[k] ?: return@forEach
            val (emoji, desc) = weatherCode(codes.getInt(pos))
            map[key(slot.date, slot.slot)] = slot.copy(
                emoji = emoji, desc = desc, tempC = temps.getDouble(pos).roundToInt()
            )
        }
        saveWeatherEdits(map)
    }

    private fun key(date: String, slot: String) = "$date|$slot"

    /** "05/27 (수)" -> "2026-05-27" for the given year. */
    private fun isoDate(date: String, year: Int): String? {
        val m = Regex("(\\d{1,2})/(\\d{1,2})").find(date) ?: return null
        return "%04d-%02d-%02d".format(year, m.groupValues[1].toInt(), m.groupValues[2].toInt())
    }

    private fun weatherCode(code: Int): Pair<String, String> = when (code) {
        0 -> "☀️" to "맑음"
        1, 2 -> "🌤️" to "대체로 맑음"
        3 -> "☁️" to "흐림"
        45, 48 -> "🌫️" to "안개"
        in 51..57 -> "🌦️" to "이슬비"
        in 61..67 -> "🌧️" to "비"
        in 71..77 -> "🌨️" to "눈"
        in 80..82 -> "🌧️" to "소나기"
        in 85..86 -> "🌨️" to "눈 소나기"
        in 95..99 -> "⛈️" to "뇌우"
        else -> "🌡️" to "—"
    }

    // ---- import an updated Excel (parsed on-device) ------------------------

    fun importExcel(input: InputStream) {
        val parsed = parseExcel(input)
        require(parsed.items.isNotEmpty()) { "엑셀에서 일정을 찾지 못했습니다." }
        val doc = ItineraryDoc(title = "가져온 일정", generatedFrom = "manual import", items = parsed.items)
        prefs.edit()
            .putString(KEY_IMPORTED, gson.toJson(doc))
            .putString(KEY_MEALS, gson.toJson(MealDoc(parsed.meals)))
            .putString(KEY_BUDGET, gson.toJson(parsed.budget))
            .putString(KEY_TRANSPORT, gson.toJson(parsed.transport))
            .apply {
                if (parsed.links.isNotEmpty()) putString(KEY_LINKS, gson.toJson(LinksDoc(parsed.links)))
            }
            .remove(KEY_WORKING)
            .apply()
    }

    fun resetToBundled() {
        prefs.edit()
            .remove(KEY_IMPORTED).remove(KEY_WORKING).remove(KEY_MEALS)
            .remove(KEY_BUDGET).remove(KEY_TRANSPORT).remove(KEY_LINKS)
            .apply()
    }

    // ---- Excel export: blank template and current-plan round-trip ----------

    fun writeTemplate(out: OutputStream) = writeWorkbook(out, "여행 일정 양식", emptyList())
    fun writeCurrentPlan(out: OutputStream) = writeWorkbook(out, docTitle(), getItems())

    private fun writeWorkbook(out: OutputStream, title: String, items: List<ItineraryItem>) {
        XSSFWorkbook().use { wb ->
            val sheet = wb.createSheet("정정_검증완료")
            sheet.createRow(0).createCell(0).setCellValue("📋 $title")
            val header = listOf(
                "날짜", "시작", "종료", "일정", "사용금액(엔)\n[1인]", "사용처", "메모", "검증/변경 내역", "교통편 정리"
            )
            sheet.createRow(1).also { hr -> header.forEachIndexed { i, h -> hr.createCell(i).setCellValue(h) } }
            var lastDate = ""
            items.forEachIndexed { idx, item ->
                val row = sheet.createRow(idx + 2)
                row.createCell(0).setCellValue(if (item.date != lastDate) item.date else "")
                lastDate = item.date
                row.createCell(1).setCellValue(item.startTime)
                row.createCell(2).setCellValue(item.endTime)
                row.createCell(3).setCellValue(item.title)
                item.amountJpy?.let { row.createCell(4).setCellValue(it.toDouble()) }
                row.createCell(5).setCellValue(item.category)
                row.createCell(6).setCellValue(item.memo)
                row.createCell(7).setCellValue(item.remark)
                row.createCell(8).setCellValue(item.transport)
            }
            (0..8).forEach { sheet.setColumnWidth(it, 18 * 256) }

            // Carry the curated restaurant list so the export round-trips it too.
            val meals = loadMeals()
            if (meals.isNotEmpty()) {
                val ms = wb.createSheet("식사")
                val mh = listOf("날짜", "구분", "위치", "식당", "장르", "타베로그", "구글지도", "메모", "가격")
                ms.createRow(0).also { r -> mh.forEachIndexed { i, h -> r.createCell(i).setCellValue(h) } }
                meals.forEachIndexed { i, m ->
                    val r = ms.createRow(i + 1)
                    listOf(m.date, m.mealType, m.area, m.name, m.genre, m.tabelog, m.google, m.memo, m.price)
                        .forEachIndexed { c, v -> r.createCell(c).setCellValue(v) }
                }
                (0..8).forEach { ms.setColumnWidth(it, 20 * 256) }
            }
            wb.write(out)
        }
    }

    // ---- loading helpers ----------------------------------------------------

    private fun <T> asset(name: String, cls: Class<T>): T? =
        runCatching {
            context.assets.open(name).bufferedReader().use { gson.fromJson(it, cls) }
        }.getOrNull()

    private fun <T> importedJson(key: String, cls: Class<T>): T? =
        prefs.getString(key, null)?.let { runCatching { gson.fromJson(it, cls) }.getOrNull() }

    private fun loadBundledDoc(): ItineraryDoc =
        context.assets.open("itinerary.json").bufferedReader().use { gson.fromJson(it, ItineraryDoc::class.java) }

    private fun loadImported(): ItineraryDoc? = importedJson(KEY_IMPORTED, ItineraryDoc::class.java)

    // ---- Excel parsing (all 7 sheets, mirrors the trip workbook) -----------

    private data class ParsedExcel(
        val items: List<ItineraryItem>,
        val meals: List<MealOption>,
        val budget: BudgetDoc,
        val transport: TransportDoc,
        val links: List<LinkItem>
    )

    private fun parseExcel(input: InputStream): ParsedExcel {
        WorkbookFactory.create(input).use { wb ->
            val sheets = (0 until wb.numberOfSheets).associate { wb.getSheetName(it) to wb.getSheetAt(it) }
            fun byName(vararg keys: String) = keys.firstNotNullOfOrNull { k -> sheets[k] }
            return ParsedExcel(
                items = parseItinerary(wb.getSheetAt(0)),
                meals = byName("식사")?.let { parseMeals(it) } ?: emptyList(),
                budget = byName("예산")?.let { parseBudget(it) } ?: BudgetDoc(),
                transport = parseTransport(byName("이동URL_승차위치"), byName("백업 교통편")),
                links = byName("공식출처")?.let { parseSources(it) } ?: emptyList()
            )
        }
    }

    private fun parseItinerary(sheet: Sheet): List<ItineraryItem> {
        val items = mutableListOf<ItineraryItem>()
        var currentDate = ""
        for (r in 2..sheet.lastRowNum) {
            val row = sheet.getRow(r) ?: continue
            val date = str(row.getCell(0))
            if (date.isNotBlank()) currentDate = date
            val start = time(row.getCell(1))
            val title = str(row.getCell(3))
            if (start.isBlank() && title.isBlank()) continue
            items.add(
                ItineraryItem(
                    id = items.size + 1,
                    date = currentDate,
                    startTime = start,
                    endTime = time(row.getCell(2)),
                    title = title,
                    amountJpy = num(row.getCell(4)),
                    category = str(row.getCell(5)),
                    memo = str(row.getCell(6)),
                    remark = str(row.getCell(7)),
                    transport = str(row.getCell(8))
                )
            )
        }
        return items
    }

    private fun parseMeals(sheet: Sheet): List<MealOption> {
        val out = mutableListOf<MealOption>()
        var date = ""; var mtype = ""; var area = ""
        for (r in 1..sheet.lastRowNum) {
            val row = sheet.getRow(r) ?: continue
            str(row.getCell(0)).ifBlank { null }?.let { date = it }
            str(row.getCell(3)).ifBlank { null }?.let { mtype = it }
            str(row.getCell(4)).ifBlank { null }?.let { area = it }
            val name = str(row.getCell(5))
            if (name.isBlank()) continue
            out.add(
                MealOption(
                    date = date, mealType = mtype, area = area, name = name,
                    genre = str(row.getCell(6)),
                    tabelog = cleanUrl(str(row.getCell(7))),
                    google = cleanUrl(str(row.getCell(8))),
                    memo = str(row.getCell(9)),
                    price = str(row.getCell(10))
                )
            )
        }
        return out
    }

    private fun parseBudget(sheet: Sheet): BudgetDoc {
        val cats = mutableListOf<AmountItem>()
        val krw = mutableListOf<AmountItem>()
        var rate = 9.5; var totalJpy = 0; var totalKrw = 0
        for (r in 0..sheet.lastRowNum) {
            val row = sheet.getRow(r) ?: continue
            val a = str(row.getCell(0)); val b = str(row.getCell(1)); val c = str(row.getCell(2))
            val d = str(row.getCell(3)); val e = str(row.getCell(4))
            when {
                b == "교통비" || b == "식비" || b.startsWith("기타") -> cats.add(AmountItem(b, num(row.getCell(2)) ?: 0))
                b.startsWith("합계") -> totalJpy = num(row.getCell(2)) ?: 0
                b.startsWith("환율") || a == "→" -> c.toDoubleOrNull()?.let { rate = it }
            }
            when {
                d == "항공권" || d == "숙박비" || d.startsWith("여행경비") -> krw.add(AmountItem(d, num(row.getCell(4)) ?: 0))
                d.startsWith("총합계") -> totalKrw = num(row.getCell(4)) ?: 0
            }
        }
        return BudgetDoc(cats, totalJpy, krw, totalKrw, rate)
    }

    private fun parseTransport(refSheet: Sheet?, backupSheet: Sheet?): TransportDoc {
        val refs = mutableListOf<TransportRef>()
        if (refSheet != null) {
            for (r in 3..refSheet.lastRowNum) {
                val row = refSheet.getRow(r) ?: continue
                val seg = str(row.getCell(1))
                if (seg.isBlank()) continue
                val urls = str(row.getCell(7)).split(Regex("\\s+")).map { cleanUrl(it) }.filter { it.startsWith("http") }
                refs.add(
                    TransportRef(
                        date = str(row.getCell(0)), segment = seg, pass = str(row.getCell(2)),
                        boardAt = str(row.getCell(3)), mode = str(row.getCell(4)), alightAt = str(row.getCell(5)),
                        checkpoint = str(row.getCell(6)), urls = urls, memo = str(row.getCell(8))
                    )
                )
            }
        }
        val passNote = buildString {
            if (backupSheet != null) for (r in 0..backupSheet.lastRowNum) {
                val v = str(backupSheet.getRow(r)?.getCell(5)).replace(' ', ' ')
                if (v.isNotBlank()) { if (isNotEmpty()) append('\n'); append(v) }
            }
        }
        return TransportDoc(refs, passNote)
    }

    private fun parseSources(sheet: Sheet): List<LinkItem> {
        val out = mutableListOf<LinkItem>()
        for (r in 0..sheet.lastRowNum) {
            val row = sheet.getRow(r) ?: continue
            val name = str(row.getCell(1)); val url = cleanUrl(str(row.getCell(2)))
            if (name.isNotBlank() && url.startsWith("http")) out.add(LinkItem(name, url, "공식 출처"))
        }
        return out
    }

    // ---- cell readers -------------------------------------------------------

    private fun str(cell: Cell?): String {
        if (cell == null) return ""
        return when (cell.cellType) {
            CellType.STRING -> cell.stringCellValue.trim()
            CellType.NUMERIC -> {
                val d = cell.numericCellValue
                if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()
            }
            CellType.BOOLEAN -> cell.booleanCellValue.toString()
            CellType.FORMULA -> runCatching { cell.stringCellValue.trim() }.getOrDefault("")
            else -> ""
        }
    }

    private fun num(cell: Cell?): Int? {
        if (cell == null) return null
        return when (cell.cellType) {
            CellType.NUMERIC -> cell.numericCellValue.toInt()
            CellType.STRING -> cell.stringCellValue.replace(Regex("[^\\d.]"), "").toDoubleOrNull()?.toInt()
            else -> null
        }
    }

    /** Excel time cell -> "HH:MM". Strings pass through; day-fractions convert. */
    private fun time(cell: Cell?): String {
        if (cell == null) return ""
        return when (cell.cellType) {
            CellType.NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    cell.localDateTimeCellValue.toLocalTime().let { "%02d:%02d".format(it.hour, it.minute) }
                } else {
                    val f = cell.numericCellValue
                    if (f in 0.0..1.0001) {
                        val mins = (f * 24 * 60).roundToInt()
                        "%02d:%02d".format((mins / 60) % 24, mins % 60)
                    } else str(cell)
                }
            }
            CellType.STRING -> {
                val s = cell.stringCellValue.trim()
                if (s.contains(":")) {
                    val p = s.split(":")
                    "%02d:%02d".format(p[0].toIntOrNull() ?: 0, p.getOrNull(1)?.toIntOrNull() ?: 0)
                } else s
            }
            else -> ""
        }
    }

    private fun cleanUrl(u: String) = u.replace(Regex("\\s+"), "")

    private companion object {
        const val KEY_IMPORTED = "imported_doc"
        const val KEY_WORKING = "working_items"
        const val KEY_PACKING = "packing_checked"
        const val KEY_MEALS = "imported_meals"
        const val KEY_BUDGET = "imported_budget"
        const val KEY_TRANSPORT = "imported_transport"
        const val KEY_LINKS = "imported_links"
        const val KEY_WEATHER = "weather_edits"
    }
}
