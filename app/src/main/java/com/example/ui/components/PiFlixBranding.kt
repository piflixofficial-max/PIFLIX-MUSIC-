package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPiFlixColors
import com.example.ui.theme.LogoSerifFontFamily

@Composable
fun PiFlixWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 26.sp,
    showBadge: Boolean = false,
    tint: Color = LocalPiFlixColors.current.wordmarkTint
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "piflix",
            style = TextStyle(
                fontFamily = LogoSerifFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = fontSize,
                letterSpacing = (-1.1).sp,
                color = tint
            )
        )
    }
}
