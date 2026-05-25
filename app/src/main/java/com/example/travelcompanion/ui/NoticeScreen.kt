package com.example.travelcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.Notice
import com.example.travelcompanion.data.WeatherSlot
import com.example.travelcompanion.ui.theme.Amber
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.SkyBlue

private val EMOJIS = listOf("☀️", "🌤️", "☁️", "🌦️", "🌧️", "⛈️", "🌨️", "🌫️")

@Composable
fun NoticeContent(
    state: TravelUiState,
    onUpdateWeather: () -> Unit,
    onSaveWeather: (WeatherSlot) -> Unit
) {
    var editing by remember { mutableStateOf<WeatherSlot?>(null) }
    val byDate = state.weather.slots.groupBy { it.date }

    ScreenScaffold(title = "날씨 · 공지", subtitle = "오프라인 표 · 시간대별 미리 설정, 수동 업데이트") {
        item(key = "weather-head") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("🌏 ${state.weather.place} 날씨", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                WeatherUpdateButton(state.weatherUpdating, onUpdateWeather)
            }
            Text(
                "셀을 탭하면 직접 편집 · 온라인일 때만 자동 업데이트",
                color = Color.White.copy(0.5f), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
            )
        }
        byDate.forEach { (date, slots) ->
            item(key = "wd-$date") {
                Text(date, color = Amber, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.sortedBy { it.hour }.forEach { slot ->
                        WeatherCell(slot) { editing = slot }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        item(key = "notice-head") {
            Spacer(Modifier.height(20.dp))
            Text("중요 안내", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
        items(state.notices, key = { it.title }) { notice -> NoticeRow(notice) }

        if (state.transport.passNote.isNotBlank()) {
            item(key = "pass-note") {
                Spacer(Modifier.height(20.dp))
                Text("교통 패스 적용", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
                GlassCard(borderColor = Mint.copy(0.35f)) {
                    Text(state.transport.passNote, color = Color.White.copy(0.85f), fontSize = 13.sp, lineHeight = 20.sp)
                }
            }
        }
    }

    editing?.let { slot ->
        WeatherEditDialog(slot, onDismiss = { editing = null }, onSave = {
            onSaveWeather(it); editing = null
        })
    }
}

@Composable
private fun WeatherUpdateButton(loading: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(SkyBlue.copy(0.18f))
            .clickable(enabled = !loading, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.height(14.dp), color = SkyBlue, strokeWidth = 2.dp)
        } else {
            Icon(Icons.Default.Refresh, null, tint = SkyBlue, modifier = Modifier.height(15.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(if (loading) "업데이트 중" else "수동 업데이트", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun WeatherCell(slot: WeatherSlot, onClick: () -> Unit) {
    Column(
        Modifier
            .width(70.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(0.06f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(slot.slot, color = Color.White.copy(0.6f), fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Text(slot.emoji, fontSize = 24.sp)
        Spacer(Modifier.height(6.dp))
        Text(slot.tempC?.let { "$it°" } ?: "—", color = Amber, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(slot.desc, color = Color.White.copy(0.55f), fontSize = 10.sp)
    }
}

@Composable
private fun WeatherEditDialog(slot: WeatherSlot, onDismiss: () -> Unit, onSave: (WeatherSlot) -> Unit) {
    var emoji by remember { mutableStateOf(slot.emoji) }
    var desc by remember { mutableStateOf(if (slot.desc == "미설정") "" else slot.desc) }
    var temp by remember { mutableStateOf(slot.tempC?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onSave(slot.copy(emoji = emoji, desc = desc.ifBlank { "미설정" }, tempC = temp.toIntOrNull()))
            }) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
        title = { Text("${slot.date}  ${slot.slot}") },
        text = {
            Column {
                Text("날씨", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EMOJIS.forEach { e ->
                        Text(
                            e, fontSize = 26.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (e == emoji) SkyBlue.copy(0.3f) else Color.Transparent)
                                .clickable { emoji = e }
                                .padding(6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = temp, onValueChange = { v -> temp = v.filter { it.isDigit() || it == '-' } },
                    label = { Text("기온(°C)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = desc, onValueChange = { desc = it },
                    label = { Text("설명") }, placeholder = { Text("예: 맑음") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

@Composable
private fun NoticeRow(notice: Notice) {
    Spacer(Modifier.height(10.dp))
    GlassCard {
        Row {
            Text(notice.icon, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(notice.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (notice.body.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(notice.body, color = Color.White.copy(0.7f), fontSize = 13.sp)
                }
            }
        }
    }
}
