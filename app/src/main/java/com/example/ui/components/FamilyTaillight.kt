package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun FamilyTaillight(
    name: String,
    modifier: Modifier = Modifier,
    textSize: TextUnit
) {
    val transition = rememberInfiniteTransition(label = "family-taillight")
    val sweep by transition.animateFloat(
        initialValue = -24f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "taillight-sweep"
    )
    val sparkle by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "taillight-sparkle"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.family_taillight),
            contentDescription = "Decorative Family Taillight",
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.46f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF4A126F), Color(0xFF9D1A83), Color(0xFF4A126F))
                    )
                )
                .padding(horizontal = 5.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim(),
                color = Color(0xFFFFF3C0),
                fontSize = textSize,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.shadow(
                    3.dp,
                    ambientColor = Color(0xFF5A1A36),
                    spotColor = Color(0xFF5A1A36)
                )
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * 0.5f + sweep.dp.toPx()
            drawLine(
                color = Color.White.copy(alpha = 0.38f),
                start = androidx.compose.ui.geometry.Offset(x - 10.dp.toPx(), size.height * 0.24f),
                end = androidx.compose.ui.geometry.Offset(x + 10.dp.toPx(), size.height * 0.76f),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color(0xFFFFF2B0).copy(alpha = sparkle),
                radius = 2.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.42f)
            )
            drawCircle(
                color = Color.White.copy(alpha = sparkle),
                radius = 1.7.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.82f, size.height * 0.57f)
            )
        }
    }
}
