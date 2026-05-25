package com.example.travelcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.ItemStatus
import com.example.travelcompanion.data.ItineraryItem
import com.example.travelcompanion.ui.theme.Amber
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.NavyDeep
import com.example.travelcompanion.ui.theme.SkyBlue

@Composable
fun TimelineContent(
    state: TravelUiState,
    onItemClick: (ItineraryItem) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
    ) {
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            item(key = "now-banner") { NowBanner(state) }
            state.days.forEach { day ->
                item(key = "header-${day.date}") {
                    DayHeader(day.date, day.totalJpy)
                }
                items(day.items, key = { it.id }) { item ->
                    TimelineCard(
                        item,
                        status = state.statuses[item.id] ?: ItemStatus.NONE,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NowBanner(state: TravelUiState) {
    val highlight = state.nowItem
    val next = state.nextItem
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.06f))
            .border(1.dp, Amber.copy(0.4f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(state.tripStatusText.ifBlank { "여행 일정" }, color = Amber, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (state.totalJpy > 0) {
                    Text("총 ¥${"%,d".format(state.totalJpy)}", color = Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
            when {
                highlight != null -> {
                    Spacer(Modifier.height(8.dp))
                    Text("🔴 지금: ${highlight.startTime} ${highlight.title}", color = Color.White, fontSize = 13.sp)
                }
                next != null -> {
                    Spacer(Modifier.height(8.dp))
                    Text("⏭️ 다음: ${next.date} ${next.startTime} ${next.title}", color = Color.White.copy(0.85f), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun DayHeader(date: String, totalJpy: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(date, color = Amber, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (totalJpy > 0) {
            Text(
                "¥${"%,d".format(totalJpy)}",
                color = Mint,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun TimelineCard(item: ItineraryItem, status: ItemStatus, onClick: () -> Unit) {
    val dotColor = when (status) {
        ItemStatus.COMPLETED -> Mint
        ItemStatus.CURRENT -> Amber
        else -> SkyBlue
    }
    val cardAlpha = if (status == ItemStatus.COMPLETED) 0.5f else 1f
    val borderColor = if (status == ItemStatus.CURRENT) Amber.copy(0.6f) else Color.White.copy(0.15f)
    Row(modifier = Modifier.fillMaxWidth().alpha(cardAlpha)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp)
        ) {
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Box(
                Modifier
                    .width(2.dp)
                    .height(64.dp)
                    .background(Color.White.copy(0.15f))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(0.08f))
                .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
                .padding(14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val time = listOf(item.startTime, item.endTime)
                        .filter { it.isNotBlank() }
                        .joinToString(" – ")
                    if (time.isNotBlank()) {
                        Text(time, color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.width(8.dp))
                    }
                    StatusChip(status)
                    if (item.category.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        CategoryBadge(item.category)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (item.memo.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.memo, color = Color.White.copy(0.7f), fontSize = 12.sp)
                }
                if (item.transport.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "🚆 ${item.transport.substringBefore(" / ")}",
                        color = SkyBlue.copy(0.85f), fontSize = 12.sp, fontWeight = FontWeight.Medium
                    )
                }
                if (item.amountJpy != null && item.amountJpy > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text("¥${"%,d".format(item.amountJpy)}", color = Mint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                if (!item.weather.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("☁️ ${item.weather}", color = Amber, fontSize = 12.sp)
                }
                if (!item.userMemo.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("📝 ${item.userMemo}", color = Color.White.copy(0.85f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(status: ItemStatus) {
    val (label, color) = when (status) {
        ItemStatus.COMPLETED -> "완료" to Mint
        ItemStatus.CURRENT -> "진행중" to Amber
        ItemStatus.UPCOMING -> "예정" to SkyBlue
        ItemStatus.NONE -> return
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(0.2f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CategoryBadge(category: String) {
    val color = when (category) {
        "교통비" -> SkyBlue
        "식비" -> Mint
        else -> Amber
    }
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(0.18f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(category, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
