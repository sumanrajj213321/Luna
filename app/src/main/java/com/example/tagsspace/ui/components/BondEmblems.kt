package com.example.tagsspace.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tagsspace.model.BondType

@Composable
fun BondEmblemIcon(
    type: BondType,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val iconRes = when (type) {
        BondType.BRO -> R.drawable.bro
        BondType.BESTIE -> R.drawable.bestie
        BondType.CONFIDENT, BondType.LUCKY -> R.drawable.confidant
        BondType.CP -> R.drawable.couple
    }
    Image(
        painter = painterResource(id = iconRes),
        contentDescription = when (type) {
            BondType.BRO -> "Bro"
            BondType.BESTIE -> "Bestie"
            BondType.CONFIDENT, BondType.LUCKY -> "Confidant"
            BondType.CP -> "Couple"
        },
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun BoxingGloveEmblem(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Radial metallic blue gradient
        val gloveBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF93C5FD), Color(0xFF2563EB), Color(0xFF1E3A8A)),
            center = Offset(w * 0.4f, h * 0.35f),
            radius = w * 0.6f
        )

        // Glove main body path
        val glovePath = Path().apply {
            moveTo(w * 0.32f, h * 0.28f)
            cubicTo(w * 0.32f, h * 0.12f, w * 0.42f, h * 0.08f, w * 0.55f, h * 0.08f)
            cubicTo(w * 0.72f, h * 0.08f, w * 0.85f, h * 0.22f, w * 0.85f, h * 0.38f)
            cubicTo(w * 0.85f, h * 0.50f, w * 0.78f, h * 0.60f, w * 0.68f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.75f)
            lineTo(w * 0.38f, h * 0.75f)
            lineTo(w * 0.26f, h * 0.65f)
            cubicTo(w * 0.20f, h * 0.58f, w * 0.22f, h * 0.45f, w * 0.28f, h * 0.38f)
            close()
        }
        drawPath(glovePath, gloveBrush)

        // Thumb part
        val thumbPath = Path().apply {
            moveTo(w * 0.58f, h * 0.42f)
            cubicTo(w * 0.72f, h * 0.42f, w * 0.80f, h * 0.52f, w * 0.80f, h * 0.62f)
            cubicTo(w * 0.80f, h * 0.70f, w * 0.72f, h * 0.74f, w * 0.60f, h * 0.70f)
            close()
        }
        drawPath(thumbPath, Brush.radialGradient(
            colors = listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8)),
            center = Offset(w * 0.7f, h * 0.55f),
            radius = w * 0.3f
        ))

        // Wrist cuff
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            topLeft = Offset(w * 0.34f, h * 0.75f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFFBFDBFE),
            topLeft = Offset(w * 0.34f, h * 0.75f),
            size = Size(w * 0.32f, h * 0.18f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
            style = Stroke(width = 2.5f)
        )

        // Specular highlight
        drawOval(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.42f, h * 0.16f),
            size = Size(w * 0.22f, h * 0.12f)
        )
    }
}

@Composable
fun RibbonBowEmblem(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val redGrad = Brush.radialGradient(
            colors = listOf(Color(0xFFFDA4AF), Color(0xFFF43F5E), Color(0xFFBE123C)),
            center = Offset(w * 0.4f, h * 0.35f),
            radius = w * 0.6f
        )

        // Left loop
        val leftLoop = Path().apply {
            moveTo(w * 0.5f, h * 0.45f)
            cubicTo(w * 0.35f, h * 0.25f, w * 0.10f, h * 0.22f, w * 0.12f, h * 0.42f)
            cubicTo(w * 0.14f, h * 0.62f, w * 0.38f, h * 0.55f, w * 0.5f, h * 0.48f)
            close()
        }
        drawPath(leftLoop, redGrad)

        // Right loop
        val rightLoop = Path().apply {
            moveTo(w * 0.5f, h * 0.45f)
            cubicTo(w * 0.65f, h * 0.25f, w * 0.90f, h * 0.22f, w * 0.88f, h * 0.42f)
            cubicTo(w * 0.86f, h * 0.62f, w * 0.62f, h * 0.55f, w * 0.5f, h * 0.48f)
            close()
        }
        drawPath(rightLoop, redGrad)

        // Left tail
        val leftTail = Path().apply {
            moveTo(w * 0.42f, h * 0.52f)
            lineTo(w * 0.25f, h * 0.85f)
            lineTo(w * 0.38f, h * 0.82f)
            lineTo(w * 0.46f, h * 0.58f)
            close()
        }
        drawPath(leftTail, redGrad)

        // Right tail
        val rightTail = Path().apply {
            moveTo(w * 0.58f, h * 0.52f)
            lineTo(w * 0.75f, h * 0.85f)
            lineTo(w * 0.62f, h * 0.82f)
            lineTo(w * 0.54f, h * 0.58f)
            close()
        }
        drawPath(rightTail, redGrad)

        // Center knot
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE4E6), Color(0xFFE11D48))),
            center = Offset(w * 0.5f, h * 0.46f),
            radius = w * 0.12f
        )
    }
}

@Composable
fun PuzzlePieceEmblem(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val purpleGrad = Brush.radialGradient(
            colors = listOf(Color(0xFFE9D5FF), Color(0xFFA855F7), Color(0xFF6B21A8)),
            center = Offset(w * 0.38f, h * 0.35f),
            radius = w * 0.65f
        )

        val puzzlePath = Path().apply {
            moveTo(w * 0.25f, h * 0.25f)
            lineTo(w * 0.42f, h * 0.25f)
            cubicTo(w * 0.42f, h * 0.15f, w * 0.58f, h * 0.15f, w * 0.58f, h * 0.25f)
            lineTo(w * 0.75f, h * 0.25f)
            lineTo(w * 0.75f, h * 0.42f)
            cubicTo(w * 0.85f, h * 0.42f, w * 0.85f, h * 0.58f, w * 0.75f, h * 0.58f)
            lineTo(w * 0.75f, h * 0.75f)
            lineTo(w * 0.58f, h * 0.75f)
            cubicTo(w * 0.58f, h * 0.65f, w * 0.42f, h * 0.65f, w * 0.42f, h * 0.75f)
            lineTo(w * 0.25f, h * 0.75f)
            lineTo(w * 0.25f, h * 0.58f)
            cubicTo(w * 0.35f, h * 0.58f, w * 0.35f, h * 0.42f, w * 0.25f, h * 0.42f)
            close()
        }

        drawPath(puzzlePath, purpleGrad)
        // Specular highlight
        drawOval(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.32f, h * 0.28f),
            size = Size(w * 0.18f, h * 0.10f)
        )
    }
}

@Composable
fun FourLeafCloverEmblem(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val greenGrad = Brush.radialGradient(
            colors = listOf(Color(0xFFBBF7D0), Color(0xFF22C55E), Color(0xFF14532D)),
            center = Offset(w * 0.4f, h * 0.35f),
            radius = w * 0.6f
        )

        val leafR = w * 0.16f
        // Top-left leaf
        drawCircle(greenGrad, radius = leafR, center = Offset(w * 0.36f, h * 0.36f))
        // Top-right leaf
        drawCircle(greenGrad, radius = leafR, center = Offset(w * 0.64f, h * 0.36f))
        // Bottom-left leaf
        drawCircle(greenGrad, radius = leafR, center = Offset(w * 0.36f, h * 0.64f))
        // Bottom-right leaf
        drawCircle(greenGrad, radius = leafR, center = Offset(w * 0.64f, h * 0.64f))

        // Center hub
        drawCircle(Color(0xFF86EFAC), radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.5f))
    }
}

@Composable
fun HeartRingEmblem(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val gold = Brush.linearGradient(
            colors = listOf(Color(0xFFFFF1A8), Color(0xFFFFC83D), Color(0xFFB87916)),
            start = Offset(w * 0.15f, h * 0.1f),
            end = Offset(w * 0.85f, h * 0.9f)
        )
        val pink = Brush.radialGradient(
            colors = listOf(Color(0xFFFFB4E0), Color(0xFFFF4FA3), Color(0xFFB91C72)),
            center = Offset(w * 0.5f, h * 0.32f),
            radius = w * 0.32f
        )
        drawOval(
            brush = gold,
            topLeft = Offset(w * 0.19f, h * 0.47f),
            size = Size(w * 0.62f, h * 0.39f),
            style = Stroke(width = w * 0.12f)
        )
        val heart = Path().apply {
            moveTo(w * 0.5f, h * 0.58f)
            cubicTo(w * 0.36f, h * 0.43f, w * 0.16f, h * 0.49f, w * 0.22f, h * 0.65f)
            cubicTo(w * 0.27f, h * 0.78f, w * 0.43f, h * 0.88f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.57f, h * 0.88f, w * 0.73f, h * 0.78f, w * 0.78f, h * 0.65f)
            cubicTo(w * 0.84f, h * 0.49f, w * 0.64f, h * 0.43f, w * 0.5f, h * 0.58f)
            close()
        }
        drawPath(heart, pink)
        drawCircle(Color(0xFFB9F4FF), radius = w * 0.095f, center = Offset(w * 0.5f, h * 0.18f))
        drawCircle(Color.White.copy(alpha = 0.9f), radius = w * 0.035f, center = Offset(w * 0.47f, h * 0.15f))
    }
}
