package com.gathin.phonehome.ui.components

import com.gathin.phonehome.ui.theme.BadgeRed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NotificationBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val text = if (count > 99) "99+" else count.toString()
    val pill = RoundedCornerShape(percent = 50)
    val edge = 18.dp
    Box(
        modifier = modifier
            .height(edge)
            .widthIn(min = edge)
            .clip(pill)
            .background(BadgeRed)
            .border(1.5.dp, MaterialTheme.colorScheme.background, pill)
            .padding(horizontal = if (text.length > 1) 4.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        // No extra font padding: the digit sits exactly in the middle of the red circle and
        // never touches or overflows its edge (2–3 digit counts grow into a capsule).
        Text(
            text = text,
            color = Color.White,
            fontSize = if (text.length > 2) 8.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            style = TextStyle(
                lineHeight = 10.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
}
