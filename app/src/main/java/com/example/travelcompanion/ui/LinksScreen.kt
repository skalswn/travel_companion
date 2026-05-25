package com.example.travelcompanion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelcompanion.data.LinkItem
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.NavyDeep
import com.example.travelcompanion.ui.theme.SkyBlue

@Composable
fun LinksContent(state: TravelUiState) {
    val context = LocalContext.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
    ) {
        LazyColumn(contentPadding = PaddingValues(20.dp)) {
            item {
                SectionTitle("링크")
                SectionSubtitle("예약·교통·환율 등 자주 쓰는 링크")
            }
            items(state.links, key = { it.url }) { link ->
                LinkRow(link) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkRow(link: LinkItem, onClick: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, null, tint = SkyBlue)
            androidx.compose.foundation.layout.Column(
                Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
                    .clickable(onClick = onClick)
            ) {
                Text(link.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                if (link.desc.isNotBlank()) {
                    Text(link.desc, color = Color.White.copy(0.6f), fontSize = 12.sp)
                }
            }
            Icon(Icons.Filled.OpenInNew, "열기", tint = Color.White.copy(0.6f))
        }
    }
}
