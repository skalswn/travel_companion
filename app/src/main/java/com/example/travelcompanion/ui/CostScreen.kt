package com.example.travelcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.travelcompanion.data.AmountItem
import com.example.travelcompanion.ui.theme.Amber
import com.example.travelcompanion.ui.theme.Coral
import com.example.travelcompanion.ui.theme.Lavender
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.SkyBlue

@Composable
fun CostContent(state: TravelUiState) {
    val b = state.budget
    val cats = b.categoriesJpy.ifEmpty { state.costByCategory.map { AmountItem(it.first, it.second) } }
    val maxCat = cats.maxOfOrNull { it.amount } ?: 1
    val totalJpy = if (b.totalJpy > 0) b.totalJpy else state.totalJpy

    ScreenScaffold(title = "비용", subtitle = "1인 기준 · 엑셀 예산 시트 기준") {
        item(key = "hero") {
            HeroCard(colors = listOf(Mint.copy(0.9f), SkyBlue.copy(0.7f))) {
                Text("총 여행 경비 (원)", color = Navy.copy(0.8f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (b.totalKrw > 0) "₩${"%,d".format(b.totalKrw)}" else "₩—",
                    color = Navy, fontWeight = FontWeight.Bold, fontSize = 34.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("현지 경비 ¥${"%,d".format(totalJpy)}", color = Navy.copy(0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (b.rate > 0) Text("환율 1엔 ≈ ${b.rate}원", color = Navy.copy(0.7f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("현지 경비 분류 (엔)", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(cats, key = { it.name }) { c -> CategoryBar(c.name, c.amount, maxCat) }

        if (b.krwItems.isNotEmpty()) {
            item(key = "krw-h") {
                Spacer(Modifier.height(22.dp))
                Text("전체 비용 구성 (원)", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            items(b.krwItems, key = { "krw-${it.name}" }) { k -> KrwRow(k) }
            item(key = "krw-total") {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("총합계", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("₩${"%,d".format(b.totalKrw)}", color = Amber, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }

        item(key = "day-h") {
            Spacer(Modifier.height(22.dp))
            Text("날짜별 현지 지출", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(state.days.filter { it.totalJpy > 0 }, key = { it.date }) { day ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(day.date, color = Color.White.copy(0.85f), fontSize = 14.sp)
                Text("¥${"%,d".format(day.totalJpy)}", color = Mint, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun CategoryBar(category: String, amount: Int, max: Int) {
    val fraction = (amount.toFloat() / max).coerceIn(0.05f, 1f)
    val color = when {
        category.contains("교통") -> SkyBlue
        category.contains("식") -> Mint
        else -> Amber
    }
    Column(Modifier.padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(category, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text("¥${"%,d".format(amount)}", color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(0.08f))
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth(fraction).height(10.dp).clip(RoundedCornerShape(5.dp)).background(color)
            )
        }
    }
}

@Composable
private fun KrwRow(item: AmountItem) {
    val color = when {
        item.name.contains("항공") -> Lavender
        item.name.contains("숙박") -> Coral
        else -> Mint
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color)
            )
            Text(item.name, color = Color.White.copy(0.9f), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
        }
        Text("₩${"%,d".format(item.amount)}", color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
