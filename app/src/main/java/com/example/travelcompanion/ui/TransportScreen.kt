package com.example.travelcompanion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.TransportRef
import com.example.travelcompanion.ui.theme.Amber
import com.example.travelcompanion.ui.theme.Mint
import com.example.travelcompanion.ui.theme.SkyBlue

/** Offline transport reference: boarding spot, mode, pass coverage, with the
 *  official timetable URLs handed off to the browser on tap. */
@Composable
fun TransportContent(state: TravelUiState) {
    val refs = state.transport.refs
    ScreenScaffold(title = "교통편 정리", subtitle = "타는 곳 · 차량 · 패스 적용 (시간표는 링크로)") {
        if (refs.isEmpty()) {
            item { Text("교통편 정보가 없습니다.", color = Color.White.copy(0.6f), fontSize = 13.sp) }
        }
        items(refs, key = { it.segment + it.date }) { ref -> TransportCard(ref) }
    }
}

@Composable
private fun TransportCard(ref: TransportRef) {
    val context = LocalContext.current
    Spacer(Modifier.height(10.dp))
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (ref.date.isNotBlank()) {
                Pill(ref.date, Amber)
                Spacer(Modifier.width(8.dp))
            }
            Text(ref.segment, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        }
        if (ref.mode.isNotBlank() || ref.pass.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ref.mode.isNotBlank()) Pill(ref.mode, SkyBlue)
                if (ref.pass.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Pill(ref.pass, Mint)
                }
            }
        }
        if (ref.boardAt.isNotBlank() || ref.alightAt.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text("🚏 ${ref.boardAt}", color = Color.White.copy(0.85f), fontSize = 13.sp)
            if (ref.alightAt.isNotBlank()) Text("🎯 ${ref.alightAt}", color = Color.White.copy(0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
        if (ref.checkpoint.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(ref.checkpoint, color = Color.White.copy(0.65f), fontSize = 12.sp)
        }
        if (ref.memo.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("💬 ${ref.memo}", color = Color.White.copy(0.6f), fontSize = 12.sp)
        }
        if (ref.urls.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            ref.urls.forEachIndexed { i, url ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SkyBlue.copy(0.12f))
                        .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.OpenInNew, null, tint = SkyBlue, modifier = Modifier.height(15.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("공식 시간표/안내 ${if (ref.urls.size > 1) (i + 1).toString() else ""}".trim(), color = SkyBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (i < ref.urls.size - 1) Spacer(Modifier.height(6.dp))
            }
        }
    }
}
