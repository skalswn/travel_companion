package com.example.travelcompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.example.travelcompanion.ui.theme.Navy
import com.example.travelcompanion.ui.theme.NavyDeep

/** The shared dark gradient backdrop + a scrolling content column for a screen. */
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String,
    content: LazyListScope.() -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Navy, NavyDeep)))
    ) {
        LazyColumn(contentPadding = PaddingValues(20.dp)) {
            item(key = "__header") {
                SectionTitle(title)
                SectionSubtitle(subtitle)
            }
            content()
        }
    }
}

/** Section heading used at the top of each menu screen. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        modifier = modifier.padding(bottom = 4.dp)
    )
}

@Composable
fun SectionSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color.White.copy(0.6f), fontSize = 13.sp, modifier = modifier.padding(bottom = 14.dp))
}

/** Rounded translucent card that matches the app's dark theme. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(0.12f),
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(0.06f))
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) { content() }
}

/** A bold gradient hero card for the headline figure of a screen. */
@Composable
fun HeroCard(
    colors: List<Color>,
    content: @Composable () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors))
            .padding(20.dp)
    ) { content() }
}

/** Small rounded label chip. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(0.18f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
