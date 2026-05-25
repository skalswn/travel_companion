package com.example.travelcompanion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.MealOption
import com.example.travelcompanion.ui.theme.Amber
import com.example.travelcompanion.ui.theme.Coral
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.SkyBlue

/**
 * Offline restaurant explorer: the curated 식사 candidates from the trip Excel,
 * grouped by day and meal. Browsing is fully offline; the rating lives behind the
 * Tabelog / Google buttons, which hand off to the browser when the user taps.
 */
@Composable
fun MealsContent(state: TravelUiState) {
    val dates = remember(state.meals) { state.meals.map { it.date }.distinct() }
    var selectedDate by remember(dates) { mutableStateOf(dates.firstOrNull() ?: "") }
    val shown = state.meals.filter { it.date == selectedDate }
    val byType = shown.groupBy { it.mealType }

    ScreenScaffold(title = "맛집 탐색", subtitle = "엑셀 기준 추천 후보 · 평점은 타베로그/구글에서 확인") {
        item(key = "date-filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dates, key = { it }) { d ->
                    DayChip(d, selected = d == selectedDate) { selectedDate = d }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        byType.forEach { (type, list) ->
            item(key = "h-$type") {
                Text(
                    "${mealEmoji(type)}  $type",
                    color = Amber, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
                list.firstOrNull()?.area?.takeIf { it.isNotBlank() }?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                        Icon(Icons.Default.Place, null, tint = Color.White.copy(0.5f), modifier = Modifier.height(14.dp))
                        Text(it, color = Color.White.copy(0.6f), fontSize = 12.sp)
                    }
                }
            }
            items(list, key = { it.name + it.date + it.mealType }) { meal ->
                MealCard(meal)
            }
        }
        if (shown.isEmpty()) {
            item { Text("이 날짜의 식사 후보가 없습니다.", color = Color.White.copy(0.6f), fontSize = 13.sp) }
        }
    }
}

@Composable
private fun DayChip(date: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) SkyBlue else Color.White.copy(0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            date.replace(Regex("\\s*\\(.*\\)"), ""),
            color = if (selected) Navy else Color.White.copy(0.85f),
            fontWeight = FontWeight.Bold, fontSize = 13.sp
        )
    }
}

@Composable
private fun MealCard(meal: MealOption) {
    val context = LocalContext.current
    Spacer(Modifier.height(10.dp))
    GlassCard {
        Text(meal.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (meal.genre.isNotBlank()) Pill(meal.genre, Mint)
            if (meal.price.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Pill(meal.price, Amber)
            }
        }
        if (meal.memo.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(meal.memo, color = Color.White.copy(0.7f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (meal.tabelog.isNotBlank()) {
                LinkChip("타베로그", Coral, Modifier.weight(1f)) { open(context, meal.tabelog) }
            }
            if (meal.google.isNotBlank()) {
                LinkChip("구글지도", SkyBlue, Modifier.weight(1f)) { open(context, meal.google) }
            }
        }
    }
}

@Composable
private fun LinkChip(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(0.16f))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Filled.OpenInNew, null, tint = color, modifier = Modifier.height(15.dp))
    }
}

private fun mealEmoji(type: String) = when {
    type.contains("점심") -> "🍜"
    type.contains("석식") || type.contains("저녁") -> "🍱"
    type.contains("까페") || type.contains("카페") -> "☕"
    type.contains("이자카야") -> "🍶"
    else -> "🍽️"
}

private fun open(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
