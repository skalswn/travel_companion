package com.example.travelcompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.travelcompanion.data.ItineraryItem
import com.example.travelcompanion.data.MealOption
import com.example.travelcompanion.ui.theme.Coral
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.SkyBlue

/**
 * Bottom sheet for one itinerary item.
 *
 * Tapping an item opens the read-only **view** (details + "현재 위치에서 길찾기").
 * Edit / delete live behind the "⋮" menu; choosing 수정 switches to the **edit**
 * form. Adding a new item opens straight into the edit form.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    item: ItineraryItem,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ItineraryItem) -> Unit,
    onDelete: (Int) -> Unit,
    onNavigate: () -> Unit,
    mealOptions: List<MealOption> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editMode by remember { mutableStateOf(isNew) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            if (editMode) {
                EditForm(
                    item = item,
                    isNew = isNew,
                    onCancel = { if (isNew) onDismiss() else editMode = false },
                    onSave = onSave
                )
            } else {
                ViewMode(
                    item = item,
                    onEdit = { editMode = true },
                    onDelete = { onDelete(item.id) },
                    onNavigate = onNavigate,
                    mealOptions = mealOptions
                )
            }
        }
    }
}

@Composable
private fun ViewMode(
    item: ItineraryItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onNavigate: () -> Unit,
    mealOptions: List<MealOption>
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            item.title.ifBlank { "(제목 없음)" },
            fontWeight = FontWeight.Bold, fontSize = 19.sp,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { menuOpen = true }) {
            Icon(Icons.Default.MoreVert, "더보기")
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(text = { Text("수정") }, onClick = { menuOpen = false; onEdit() })
            DropdownMenuItem(text = { Text("삭제") }, onClick = { menuOpen = false; onDelete() })
        }
    }

    val time = listOf(item.startTime, item.endTime).filter { it.isNotBlank() }.joinToString(" – ")
    val sub = listOf(item.date, time).filter { it.isNotBlank() }.joinToString("   ·   ")
    if (sub.isNotBlank()) Text(sub, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))

    val facts = buildList {
        if (item.category.isNotBlank()) add("분류: ${item.category}")
        if ((item.amountJpy ?: 0) > 0) add("금액: ¥${"%,d".format(item.amountJpy)}")
    }
    if (facts.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Text(facts.joinToString("   ·   "), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
    if (item.memo.isNotBlank()) {
        Spacer(Modifier.height(12.dp)); Text(item.memo, fontSize = 13.sp)
    }
    if (item.remark.isNotBlank()) {
        Spacer(Modifier.height(6.dp)); Text(item.remark, fontSize = 12.sp)
    }
    if (item.transport.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SkyBlue.copy(0.12f))
                .padding(12.dp)
        ) {
            Text("🚆 교통편", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.height(4.dp))
            Text(item.transport, fontSize = 13.sp)
        }
    }
    if (!item.weather.isNullOrBlank() || !item.userMemo.isNullOrBlank()) {
        Spacer(Modifier.height(12.dp))
        Text("나의 기록", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        if (!item.weather.isNullOrBlank()) Text("☁️ ${item.weather}", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        if (!item.userMemo.isNullOrBlank()) Text("📝 ${item.userMemo}", fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
    }

    if (mealOptions.isNotEmpty()) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Restaurant, null, tint = Mint, modifier = Modifier.height(18.dp))
            Text("  추천 맛집 후보 ${mealOptions.size}곳", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        mealOptions.forEach { meal -> MealMini(meal, context) }
    }

    Spacer(Modifier.height(20.dp))
    FilledTonalButton(onClick = onNavigate, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Directions, null)
        Text("  현재 위치에서 길찾기")
    }
}

@Composable
private fun MealMini(meal: MealOption, context: android.content.Context) {
    Spacer(Modifier.height(8.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(0.06f))
            .padding(12.dp)
    ) {
        Text(meal.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        if (meal.genre.isNotBlank() || meal.price.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                listOf(meal.genre, meal.price).filter { it.isNotBlank() }.joinToString(" · "),
                color = Mint, fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (meal.tabelog.isNotBlank()) MiniLink("타베로그", Coral, Modifier.weight(1f)) { openUrl(context, meal.tabelog) }
            if (meal.google.isNotBlank()) MiniLink("구글지도", SkyBlue, Modifier.weight(1f)) { openUrl(context, meal.google) }
        }
    }
}

@Composable
private fun MiniLink(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(0.16f))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
}

private fun openUrl(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

@Composable
private fun EditForm(
    item: ItineraryItem,
    isNew: Boolean,
    onCancel: () -> Unit,
    onSave: (ItineraryItem) -> Unit
) {
    var date by remember { mutableStateOf(item.date) }
    var start by remember { mutableStateOf(item.startTime) }
    var end by remember { mutableStateOf(item.endTime) }
    var title by remember { mutableStateOf(item.title) }
    var amount by remember { mutableStateOf(item.amountJpy?.toString().orEmpty()) }
    var category by remember { mutableStateOf(item.category) }
    var memo by remember { mutableStateOf(item.memo) }
    var weather by remember { mutableStateOf(item.weather.orEmpty()) }
    var userMemo by remember { mutableStateOf(item.userMemo.orEmpty()) }

    Text(if (isNew) "일정 추가" else "일정 수정", fontWeight = FontWeight.Bold, fontSize = 18.sp)
    Spacer(Modifier.height(16.dp))

    OutlinedTextField(
        value = title, onValueChange = { title = it },
        label = { Text("일정") }, singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = date, onValueChange = { date = it },
        label = { Text("날짜") }, placeholder = { Text("예: 05/27 (수)") },
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = start, onValueChange = { start = it },
            label = { Text("시작") }, placeholder = { Text("09:00") },
            singleLine = true, modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = end, onValueChange = { end = it },
            label = { Text("종료") }, placeholder = { Text("10:00") },
            singleLine = true, modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = category, onValueChange = { category = it },
            label = { Text("분류") }, placeholder = { Text("교통비/식비/기타") },
            singleLine = true, modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = amount, onValueChange = { v -> amount = v.filter { it.isDigit() } },
            label = { Text("금액(¥)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = memo, onValueChange = { memo = it },
        label = { Text("메모") }, modifier = Modifier.fillMaxWidth().height(90.dp)
    )

    Spacer(Modifier.height(16.dp))
    Text("나의 기록", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = weather, onValueChange = { weather = it },
        label = { Text("날씨") }, placeholder = { Text("예: 맑음, 24°C") },
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(
        value = userMemo, onValueChange = { userMemo = it },
        label = { Text("개인 메모") }, modifier = Modifier.fillMaxWidth().height(90.dp)
    )

    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onCancel) { Text("취소") }
        Spacer(Modifier.width(8.dp))
        Button(
            enabled = title.isNotBlank(),
            onClick = {
                onSave(
                    item.copy(
                        date = date.trim(),
                        startTime = start.trim(),
                        endTime = end.trim(),
                        title = title.trim(),
                        amountJpy = amount.toIntOrNull(),
                        category = category.trim(),
                        memo = memo.trim(),
                        weather = weather.ifBlank { null },
                        userMemo = userMemo.ifBlank { null }
                    )
                )
            }
        ) { Text("저장") }
    }
}
