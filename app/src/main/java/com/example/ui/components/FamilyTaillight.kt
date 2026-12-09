package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    textSize: androidx.compose.ui.unit.TextUnit,
    familyLevel: Int = 1
) {
    val displayName = name.trim().ifBlank { return }
    val fittedTextSize = (textSize.value * when {
        displayName.length >= 9 -> 0.66f
        displayName.length >= 7 -> 0.74f
        displayName.length >= 5 -> 0.82f
        else -> 0.90f
    }).sp

    val levelOneCyan = Color(0xFF36E8FF)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.family_badge),
            contentDescription = "Family Taillight",
            modifier = Modifier.fillMaxSize(),
            // Fit keeps the complete uploaded transparent artwork visible.
            contentScale = ContentScale.Fit,
        )
        // Cover the fixed "Meow" lettering baked into family_badge.png,
        // then render the editable family taillight name exactly once.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.48f)
                .fillMaxHeight(0.38f)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF020A2B),
                            Color(0xFF06164A),
                            Color(0xFF020A2B)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayName,
                style = TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFF5FBFF),
                            levelOneCyan,
                            Color(0xFFFFFFFF),
                            Color(0xFF9BBEFF)
                        )
                    ),
                    fontSize = fittedTextSize,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    letterSpacing = (-0.35).sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .offset(y = (-0.5).dp)
                    .shadow(1.dp)
            )
        }
    }
}
