package com.example.travelcompanion.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelcompanion.data.BudgetDoc
import com.example.travelcompanion.data.ItemStatus
import com.example.travelcompanion.data.ItineraryItem
import com.example.travelcompanion.data.ItineraryRepository
import com.example.travelcompanion.data.LinkItem
import com.example.travelcompanion.data.MealOption
import com.example.travelcompanion.data.Notice
import com.example.travelcompanion.data.PackingGroup
import com.example.travelcompanion.data.TransportDoc
import com.example.travelcompanion.data.WeatherSlot
import com.example.travelcompanion.data.WeatherTableDoc
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class TravelUiState(
    val loading: Boolean = true,
    val title: String = "",
    val imported: Boolean = false,
    // itinerary
    val days: List<DaySection> = emptyList(),
    val totalJpy: Int = 0,
    val statuses: Map<Int, ItemStatus> = emptyMap(),
    val nowItem: ItineraryItem? = null,
    val nextItem: ItineraryItem? = null,
    val tripStatusText: String = "",
    // meals (offline curated, from the Excel 식사 sheet)
    val meals: List<MealOption> = emptyList(),
    // cost
    val costByCategory: List<Pair<String, Int>> = emptyList(),
    val budget: BudgetDoc = BudgetDoc(),
    // packing
    val packing: List<PackingGroup> = emptyList(),
    val packingChecked: Set<String> = emptySet(),
    // links / notices / transport
    val links: List<LinkItem> = emptyList(),
    val notices: List<Notice> = emptyList(),
    val transport: TransportDoc = TransportDoc(),
    // weather (offline table, manual update)
    val weather: WeatherTableDoc = WeatherTableDoc(),
    val weatherUpdating: Boolean = false,
    val message: String? = null
)

data class DaySection(
    val date: String,
    val items: List<ItineraryItem>,
    val totalJpy: Int
)

class TravelViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ItineraryRepository(app)

    private val _state = MutableStateFlow(TravelUiState())
    val state: StateFlow<TravelUiState> = _state.asStateFlow()

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val data = withContext(Dispatchers.IO) {
                Bundle(
                    items = repo.getItems(),
                    title = repo.docTitle(),
                    imported = repo.isImported(),
                    meals = repo.loadMeals(),
                    budget = repo.loadBudget(),
                    packing = repo.loadPacking(),
                    packingChecked = repo.checkedPacking(),
                    links = repo.loadLinks(),
                    notices = repo.loadNotices().notices,
                    transport = repo.loadTransport(),
                    weather = repo.loadWeatherTable()
                )
            }
            val statuses = computeStatuses(data.items)
            val ordered = data.items.filter { statuses[it.id] != null }
            _state.update {
                it.copy(
                    loading = false,
                    title = data.title,
                    imported = data.imported,
                    days = groupByDay(data.items),
                    totalJpy = data.items.sumOf { item -> item.amountJpy ?: 0 },
                    statuses = statuses,
                    nowItem = ordered.firstOrNull { i -> statuses[i.id] == ItemStatus.CURRENT },
                    nextItem = ordered.firstOrNull { i -> statuses[i.id] == ItemStatus.UPCOMING },
                    tripStatusText = tripStatusText(data.items),
                    meals = data.meals,
                    costByCategory = costByCategory(data.items),
                    budget = data.budget,
                    packing = data.packing,
                    packingChecked = data.packingChecked,
                    links = data.links,
                    notices = data.notices,
                    transport = data.transport,
                    weather = data.weather
                )
            }
        }
    }

    fun updateItem(item: ItineraryItem) = mutate({ repo.updateItem(item) }, "일정을 수정했습니다.")
    fun addItem(item: ItineraryItem) = mutate({ repo.addItem(item) }, "일정을 추가했습니다.")
    fun deleteItem(id: Int) = mutate({ repo.deleteItem(id) }, "일정을 삭제했습니다.")

    private fun mutate(block: () -> Unit, msg: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { block() }
            _state.update { it.copy(message = msg) }
            reload()
        }
    }

    fun importExcel(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.use { repo.importExcel(it) } ?: error("파일을 열 수 없습니다.")
                }
            }
            val msg = result.fold(
                onSuccess = { "엑셀을 읽어 일정·식사·예산·교통을 구성했습니다." },
                onFailure = { "가져오기 실패: ${it.message}" }
            )
            _state.update { it.copy(message = msg) }
            reload()
        }
    }

    fun resetToBundled() = mutate({ repo.resetToBundled() }, "기본 일정으로 되돌렸습니다.")

    fun exportTemplate(out: OutputStream) = export(out, "양식을 저장했습니다.") { repo.writeTemplate(it) }
    fun exportPlan(out: OutputStream) = export(out, "엑셀로 내보냈습니다.") { repo.writeCurrentPlan(it) }

    private fun export(out: OutputStream, okMsg: String, block: (OutputStream) -> Unit) {
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { out.use(block) } }
            val msg = r.fold(onSuccess = { okMsg }, onFailure = { "내보내기 실패: ${it.message}" })
            _state.update { it.copy(message = msg) }
        }
    }

    fun togglePacking(item: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.togglePacking(item) }
            _state.update { it.copy(packingChecked = withContext(Dispatchers.IO) { repo.checkedPacking() }) }
        }
    }

    // ---- weather (offline table, manual edit + manual online update) -------

    fun saveWeatherSlot(slot: WeatherSlot) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.saveWeatherSlot(slot) }
            _state.update { it.copy(weather = withContext(Dispatchers.IO) { repo.loadWeatherTable() }, message = "날씨를 저장했습니다.") }
        }
    }

    fun updateWeatherOnline() {
        if (_state.value.weatherUpdating) return
        viewModelScope.launch {
            _state.update { it.copy(weatherUpdating = true) }
            val year = LocalDateTime.now().year
            val r = withContext(Dispatchers.IO) { runCatching { repo.updateWeatherOnline(year) } }
            val table = withContext(Dispatchers.IO) { repo.loadWeatherTable() }
            _state.update { st ->
                r.fold(
                    onSuccess = { st.copy(weatherUpdating = false, weather = table, message = "최신 날씨로 업데이트했습니다.") },
                    onFailure = { st.copy(weatherUpdating = false, message = "날씨 업데이트 실패(오프라인일 수 있음): ${it.message}") }
                )
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // ---- derived helpers ----------------------------------------------------

    private data class Bundle(
        val items: List<ItineraryItem>,
        val title: String,
        val imported: Boolean,
        val meals: List<MealOption>,
        val budget: BudgetDoc,
        val packing: List<PackingGroup>,
        val packingChecked: Set<String>,
        val links: List<LinkItem>,
        val notices: List<Notice>,
        val transport: TransportDoc,
        val weather: WeatherTableDoc
    )

    private fun groupByDay(items: List<ItineraryItem>): List<DaySection> =
        items.groupBy { it.date }.map { (date, dayItems) ->
            DaySection(date.ifBlank { "기타" }, dayItems, dayItems.sumOf { it.amountJpy ?: 0 })
        }

    private fun costByCategory(items: List<ItineraryItem>): List<Pair<String, Int>> =
        items.filter { (it.amountJpy ?: 0) > 0 }
            .groupBy { it.category.ifBlank { "기타" } }
            .map { (cat, list) -> cat to list.sumOf { it.amountJpy ?: 0 } }
            .sortedByDescending { it.second }

    private val dateRegex = Regex("(\\d{1,2})/(\\d{1,2})")

    private fun parseDateTime(date: String, time: String, year: Int): LocalDateTime? {
        val md = dateRegex.find(date) ?: return null
        val hm = time.split(":").mapNotNull { it.trim().toIntOrNull() }
        if (hm.size < 2) return null
        return runCatching {
            LocalDateTime.of(year, md.groupValues[1].toInt(), md.groupValues[2].toInt(), hm[0], hm[1])
        }.getOrNull()
    }

    private fun computeStatuses(items: List<ItineraryItem>): Map<Int, ItemStatus> {
        val now = LocalDateTime.now()
        val year = now.year
        return items.associate { item ->
            val start = parseDateTime(item.date, item.startTime, year)
            val end = parseDateTime(item.date, item.endTime, year)
            val status = when {
                start == null -> ItemStatus.NONE
                end != null && now.isAfter(end) -> ItemStatus.COMPLETED
                !now.isBefore(start) && (end == null || !now.isAfter(end)) -> ItemStatus.CURRENT
                now.isBefore(start) -> ItemStatus.UPCOMING
                else -> ItemStatus.COMPLETED
            }
            item.id to status
        }
    }

    private fun tripStatusText(items: List<ItineraryItem>): String {
        val now = LocalDateTime.now()
        val year = now.year
        val starts = items.mapNotNull { parseDateTime(it.date, it.startTime, year) }.sorted()
        if (starts.isEmpty()) return ""
        val first = starts.first()
        val last = starts.last()
        return when {
            now.isBefore(first) -> {
                val d = ChronoUnit.DAYS.between(now.toLocalDate(), first.toLocalDate())
                if (d == 0L) "오늘 여행 시작!" else "여행까지 D-$d"
            }
            now.isAfter(last) -> "여행이 종료되었습니다"
            else -> "여행 중"
        }
    }
}
