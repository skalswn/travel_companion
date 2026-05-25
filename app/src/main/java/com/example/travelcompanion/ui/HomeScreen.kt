package com.example.travelcompanion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.ItineraryItem
import com.example.travelcompanion.data.MealOption
import com.example.travelcompanion.data.WeatherSlot
import com.example.travelcompanion.ui.theme.NavyDeep
import com.example.travelcompanion.ui.theme.SkyBlue

private enum class Section(val label: String, val icon: ImageVector, val tab: Boolean = true) {
    TIMELINE("일정", Icons.Filled.List),
    MEALS("맛집", Icons.Filled.Restaurant),
    COST("비용", Icons.Filled.AccountBalanceWallet),
    WEATHER("날씨", Icons.Filled.WbSunny),
    PACKING("준비물", Icons.Filled.CheckBox),
    LINKS("링크", Icons.Filled.Link, tab = false),
    TRANSPORT("교통편", Icons.Filled.DirectionsTransit, tab = false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: TravelUiState,
    onImportClick: () -> Unit,
    onDownloadTemplate: () -> Unit,
    onExportPlan: () -> Unit,
    onReset: () -> Unit,
    onAddItem: (ItineraryItem) -> Unit,
    onUpdateItem: (ItineraryItem) -> Unit,
    onDeleteItem: (Int) -> Unit,
    onTogglePacking: (String) -> Unit,
    onUpdateWeather: () -> Unit,
    onSaveWeather: (WeatherSlot) -> Unit,
    onMessageShown: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }
    var section by remember { mutableStateOf(Section.TIMELINE) }
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ItineraryItem?>(null) }
    var editingIsNew by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHost.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(section.label, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            if (state.imported) "가져온 엑셀 · 오프라인" else "오프라인 여행 도우미",
                            fontSize = 11.sp, color = Color.White.copy(0.6f)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = NavyDeep),
                actions = {
                    IconButton(onClick = onImportClick) {
                        Icon(Icons.Default.FileUpload, "엑셀 가져오기", tint = Color.White)
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, "더보기", tint = Color.White)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("일정 추가") },
                            leadingIcon = { Icon(Icons.Default.Add, null) },
                            onClick = {
                                menuOpen = false
                                section = Section.TIMELINE
                                editing = blankItem(state.days.firstOrNull()?.date ?: "")
                                editingIsNew = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("교통편 정리") },
                            leadingIcon = { Icon(Icons.Default.DirectionsTransit, null) },
                            onClick = { menuOpen = false; section = Section.TRANSPORT }
                        )
                        DropdownMenuItem(
                            text = { Text("링크 모음") },
                            leadingIcon = { Icon(Icons.Default.Link, null) },
                            onClick = { menuOpen = false; section = Section.LINKS }
                        )
                        Divider()
                        DropdownMenuItem(
                            text = { Text("양식(빈 엑셀) 다운로드") },
                            leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                            onClick = { menuOpen = false; onDownloadTemplate() }
                        )
                        DropdownMenuItem(
                            text = { Text("현재 일정 엑셀로 내보내기") },
                            leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                            onClick = { menuOpen = false; onExportPlan() }
                        )
                        if (state.imported) {
                            DropdownMenuItem(
                                text = { Text("기본 일정으로 되돌리기") },
                                leadingIcon = { Icon(Icons.Default.Restore, null) },
                                onClick = { menuOpen = false; onReset() }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = NavyDeep) {
                Section.entries.filter { it.tab }.forEach { s ->
                    NavigationBarItem(
                        selected = s == section,
                        onClick = { section = s },
                        icon = { Icon(s.icon, null) },
                        label = { Text(s.label, fontSize = 11.sp) },
                        colors = navColors()
                    )
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (section) {
                Section.TIMELINE -> TimelineContent(state, onItemClick = { editing = it; editingIsNew = false })
                Section.MEALS -> MealsContent(state)
                Section.COST -> CostContent(state)
                Section.WEATHER -> NoticeContent(state, onUpdateWeather, onSaveWeather)
                Section.PACKING -> PackingContent(state, onTogglePacking)
                Section.LINKS -> LinksContent(state)
                Section.TRANSPORT -> TransportContent(state)
            }
        }
    }

    editing?.let { item ->
        DetailSheet(
            item = item,
            isNew = editingIsNew,
            onDismiss = { editing = null },
            onSave = {
                if (editingIsNew) onAddItem(it) else onUpdateItem(it)
                editing = null
            },
            onDelete = {
                onDeleteItem(it)
                editing = null
            },
            onNavigate = { openDirections(context, item) },
            mealOptions = mealOptionsFor(item, state.meals)
        )
    }
}

/** Curated restaurant candidates for a meal item: same day + matching meal type. */
private fun mealOptionsFor(item: ItineraryItem, meals: List<MealOption>): List<MealOption> {
    if (meals.isEmpty()) return emptyList()
    return meals.filter { m ->
        m.date == item.date && (item.title.contains(m.mealType) || m.mealType.contains(item.title))
    }
}

/** Hand off to Google Maps transit directions from the device's location. */
private fun openDirections(context: android.content.Context, item: ItineraryItem) {
    val destination = item.title.ifBlank { item.memo }
    val uri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(destination)}&travelmode=transit"
    )
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

private fun blankItem(date: String) = ItineraryItem(
    id = 0, date = date, startTime = "", endTime = "", title = "",
    amountJpy = null, category = "", memo = "", weather = null, userMemo = null
)

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = NavyDeep,
    selectedTextColor = SkyBlue,
    indicatorColor = SkyBlue,
    unselectedIconColor = Color.White.copy(0.6f),
    unselectedTextColor = Color.White.copy(0.6f)
)
