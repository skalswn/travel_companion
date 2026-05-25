package com.example.travelcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.NavyDeep
import com.example.travelcompanion.ui.theme.SkyBlue

@Composable
fun PackingContent(
    state: TravelUiState,
    onToggle: (String) -> Unit
) {
    val total = state.packing.sumOf { it.items.size }
    val done = state.packingChecked.size
    val progress = if (total == 0) 0f else done.toFloat() / total

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
    ) {
        LazyColumn(contentPadding = PaddingValues(20.dp)) {
            item {
                SectionTitle("준비물")
                SectionSubtitle("탭하여 체크 · 진행 상황은 자동 저장")
                GlassCard(borderColor = Mint.copy(0.4f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("챙긴 항목", color = Color.White.copy(0.8f), fontSize = 13.sp)
                        Text("$done / $total", color = Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = progress,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        color = Mint,
                        trackColor = Color.White.copy(0.1f)
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
            state.packing.forEach { group ->
                item(key = "g-${group.title}") {
                    Text(
                        group.title,
                        color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                items(group.items.size) { idx ->
                    val label = group.items[idx]
                    val checked = state.packingChecked.contains(label)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onToggle(label) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggle(label) },
                            colors = CheckboxDefaults.colors(checkedColor = Mint, uncheckedColor = Color.White.copy(0.5f))
                        )
                        Text(
                            label,
                            color = if (checked) Color.White.copy(0.45f) else Color.White,
                            fontSize = 15.sp,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
            }
        }
    }
}
