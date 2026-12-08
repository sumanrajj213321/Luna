package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun FamilyTaillight(
    name: String,
    modifier: Modifier = Modifier,
    textSize: androidx.compose.ui.unit.TextUnit
) {
    val transition = rememberInfiniteTransition(label = "family-taillight")
    val sweep by transition.animateFloat(
        initialValue = -0.48f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "taillight-sweep"
    )
    val sparkle by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "taillight-sparkle"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.family_taillight_clean_transparent),
            contentDescription = "Black and royal gold Family Taillight",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        // Mask the sample word baked into the artwork so the family name stays editable.
        Canvas(Modifier.fillMaxSize()) {
            val maskWidth = size.width * 0.54f
            val maskHeight = size.height * 0.38f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF111317), Color(0xFF1B1B1B), Color(0xFF090B0E)),
                    startY = size.height * 0.31f,
                    endY = size.height * 0.69f
                ),
                topLeft = Offset((size.width - maskWidth) / 2f, (size.height - maskHeight) / 2f),
                size = androidx.compose.ui.geometry.Size(maskWidth, maskHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
        Text(
            text = name.trim(),
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFE699), Color(0xFFD4AF37), Color(0xFF6E4B16), Color(0xFFFFE699), Color(0xFFC99E38), Color(0xFF4A310B))
                ),
                fontSize = (textSize.value * 1.18f).sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.60f).offset(y = (-1).dp)
        )
        Canvas(Modifier.fillMaxSize()) {
            val centerX = size.width * (0.5f + sweep * 0.42f)
            val y = size.height * 0.50f
            drawLine(
                color = Color(0xFFFFD56A).copy(alpha = 0.30f),
                start = Offset(centerX - 9.dp.toPx(), y - 5.dp.toPx()),
                end = Offset(centerX + 9.dp.toPx(), y + 5.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFFE2A0).copy(alpha = sparkle), 1.8.dp.toPx(), Offset(size.width * 0.22f, size.height * 0.43f))
            drawCircle(Color.White.copy(alpha = sparkle), 1.5.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.44f))
        }
    }
}
