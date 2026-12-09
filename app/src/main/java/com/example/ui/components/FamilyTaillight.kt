package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun FamilyTaillight(
    name: String,
    modifier: Modifier = Modifier,
    textSize: androidx.compose.ui.unit.TextUnit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.family_tailight),
            contentDescription = "Family Taillight",
            modifier = Modifier.fillMaxSize(),
            // Preserve the uploaded transparent artwork; never crop or paint over it.
            contentScale = ContentScale.Fit,
            // The supplied taillight artwork has a solid black nameplate.
            // Convert black/dark pixels to transparency so the profile background
            // shows through while retaining the gold frame and lettering.
            colorFilter = ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, 0f,
                        0f, 1f, 0f, 0f, 0f,
                        0f, 0f, 1f, 0f, 0f,
                        0.2126f, 0.7152f, 0.0722f, 0f, 0f
                    )
                )
            )
        )
        Text(
            text = name.trim(),
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFE699), Color(0xFFD4AF37), Color(0xFF6E4B16),
                        Color(0xFFFFE699), Color(0xFFC99E38), Color(0xFF4A310B)
                    )
                ),
                fontSize = (textSize.value * 1.12f).sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.58f).offset(y = 0.dp)
        )
    }
}
