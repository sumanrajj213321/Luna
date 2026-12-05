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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun FamilyTaillight(
    name: String,
    modifier: Modifier = Modifier,
    textSize: TextUnit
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
            painter = painterResource(R.drawable.family_taillight),
            contentDescription = "Decorative emerald and gold Family Taillight",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Text(
            text = name.trim(),
            color = Color(0xFFFFE8A0),
            fontSize = (textSize.value * 1.28f).sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.60f)
                .offset(y = (-1).dp)
                .shadow(
                    elevation = 5.dp,
                    ambientColor = Color(0xFF001F13),
                    spotColor = Color(0xFF001F13)
                )
        )
        Canvas(Modifier.fillMaxSize()) {
            val centerX = size.width * (0.5f + sweep * 0.42f)
            val y = size.height * 0.50f
            drawLine(
                color = Color(0xFFFFF4C5).copy(alpha = 0.22f),
                start = Offset(centerX - 9.dp.toPx(), y - 5.dp.toPx()),
                end = Offset(centerX + 9.dp.toPx(), y + 5.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFFF2B5).copy(alpha = sparkle), 1.8.dp.toPx(), Offset(size.width * 0.22f, size.height * 0.43f))
            drawCircle(Color.White.copy(alpha = sparkle), 1.5.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.44f))
        }
    }
}
