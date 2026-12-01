package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import kotlinx.coroutines.delay
import com.example.data.firebase.AuthHelper

private val RoyalBg = Color(0xFF0B0518)
private val RoyalPurple = Color(0xFF7C3AED)
private val RoyalPink = Color(0xFFD946EF)
private val RoyalRose = Color(0xFFF472B6)
private val RoyalGold = Color(0xFFFBBF24)

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var loadingProvider by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showProvidersDialog by remember { mutableStateOf(false) }

    // Do not silently auto-select a previously authorized Google account.
    // Let the user explicitly choose the old Google account from the sign-in button.

    val transition = rememberInfiniteTransition(label = "yuna_auth_motion")
    val orbitRotation by transition.animateFloat(0f, 360f,
        animationSpec = infiniteRepeatable(tween(38000), RepeatMode.Restart), label = "orbit_rotation")
    val emblemFloat by transition.animateFloat(0f, 8f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "emblem_float")
    val glowAlpha by transition.animateFloat(.35f, .75f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "glow_alpha")

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF201039), RoyalBg, Color(0xFF05020C)))
        ).safeDrawingPadding()
    ) {
        val compact = maxHeight < 760.dp
        val heroHeight = if (compact) 214.dp else 270.dp
        val orbitSize = if (compact) 164.dp else 210.dp
        val logoSize = if (compact) 122.dp else 150.dp
        val badgeSize = if (compact) 30.dp else 36.dp
        val orbitRadius = orbitSize.value * 0.43f
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.fillMaxWidth().height(heroHeight)
                    .background(Brush.radialGradient(listOf(Color(0xFF54216F), Color(0xFF210B3C), RoyalBg), radius = 850f)),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.align(Alignment.TopStart).offset(x = (-70).dp, y = 30.dp).size(230.dp)
                    .background(RoyalPink.copy(alpha = .13f), CircleShape).blur(65.dp))
                Box(Modifier.align(Alignment.TopEnd).offset(x = 80.dp, y = 90.dp).size(220.dp)
                    .background(Color(0xFF22D3EE).copy(alpha = .12f), CircleShape).blur(70.dp))
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = Color.White.copy(alpha = .08f), shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = .12f))) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(8.dp).background(Color(0xFF34D399), CircleShape))
                                Text("Live Voice Party", color = Color(0xFFF3E8FF), style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text("YUNA", color = RoyalGold, style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    }
                    Box(Modifier.fillMaxWidth().height(orbitSize), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.size(orbitSize)) {
                            drawCircle(RoyalPink.copy(alpha = .24f), radius = size.minDimension * .48f,
                                style = Stroke(width = 1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5f, 7f))))
                            drawCircle(RoyalGold.copy(alpha = .30f), radius = size.minDimension * .30f, style = Stroke(width = 1.2.dp.toPx()))
                            drawCircle(RoyalRose.copy(alpha = glowAlpha), radius = size.minDimension * .39f, style = Stroke(width = 1.dp.toPx()))
                        }
                        Box(Modifier.size(orbitSize).graphicsLayer { rotationZ = orbitRotation }) {
                            val seats = listOf("🎙", "🎸", "🦋", "🎤", "🎧", "👑", "🎶", "＋")
                            seats.forEachIndexed { index, seatIcon ->
                                val angle = Math.toRadians(index * 45.0 - 90.0)
                                val x = (kotlin.math.cos(angle) * orbitRadius).dp
                                val y = (kotlin.math.sin(angle) * orbitRadius).dp
                                Box(Modifier.offset(x = x, y = y).size(badgeSize).align(Alignment.Center).clip(CircleShape)
                                    .background(Color(0xFF1C0B38))
                                    .border(1.dp, if (index % 2 == 0) RoyalRose.copy(alpha = .8f) else RoyalGold.copy(alpha = .55f), CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    Text(seatIcon, color = RoyalGold, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                        Column(Modifier.offset(y = (-emblemFloat).dp).size(logoSize).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF702A91), Color(0xFF260B43), Color(0xFF170625))))
                            .border(1.5.dp, RoyalPink.copy(alpha = .65f), CircleShape),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("♛", color = RoyalGold, style = MaterialTheme.typography.displayMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Filled.GraphicEq, null, tint = RoyalRose, modifier = Modifier.size(if (compact) 18.dp else 22.dp))
                                Text("Yuna", color = Color(0xFFFFE7F4), fontSize = if (compact) 27.sp else 32.sp, fontWeight = FontWeight.Light)
                                Icon(Icons.Filled.GraphicEq, null, tint = RoyalRose, modifier = Modifier.size(if (compact) 18.dp else 22.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                repeat(5) { i -> Box(Modifier.width(3.dp).height((8 + (i % 3) * 5).dp)
                                    .background(if (i % 2 == 0) RoyalGold else RoyalPink, CircleShape)) }
                                Icon(Icons.Filled.Mic, null, tint = Color(0xFFF5D0FE), modifier = Modifier.size(if (compact) 18.dp else 21.dp))
                                repeat(5) { i -> Box(Modifier.width(3.dp).height((8 + ((4-i) % 3) * 5).dp)
                                    .background(if (i % 2 == 0) RoyalPink else RoyalGold, CircleShape)) }
                            }
                        }
                    }

                }
            }

            val navigationBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val panelMinHeight = (this@BoxWithConstraints.maxHeight - heroHeight + navigationBottomInset).coerceAtLeast(0.dp)
            Column(Modifier.fillMaxWidth()
                .heightIn(min = panelMinHeight)
                .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF21C0C38), Color(0xF70D051D))))
                .border(BorderStroke(1.dp, RoyalGold.copy(alpha = .32f)), RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp)) {
                Box(Modifier.width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = .22f)))
                Text("Welcome to Yuna", color = Color.White, style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("LIVE VOICE ROOMS • REAL CONNECTIONS", color = RoyalGold, style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, letterSpacing = 1.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    val featureCards = listOf(
                        Triple(Icons.Filled.Mic, "Explore", "Voice Rooms"),
                        Triple(Icons.Filled.CardGiftcard, "Send Royal", "Gifts"),
                        Triple(Icons.Filled.WorkspacePremium, "Earn VIP", "Status")
                    )
                    featureCards.forEachIndexed { index, (symbol, title, subtitle) ->
                        Surface(
                            modifier = Modifier.weight(1f).height(if (compact) 82.dp else 94.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFB78BE8).copy(alpha = .13f),
                            border = BorderStroke(1.dp, RoyalRose.copy(alpha = .48f)),
                            shadowElevation = 10.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = symbol,
                                    contentDescription = title,
                                    tint = if (index == 1) RoyalGold else RoyalRose,
                                    modifier = Modifier.size(if (compact) 27.dp else 31.dp).shadow(8.dp, CircleShape)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(title, color = Color(0xFFFDE68A), fontSize = if (compact) 10.sp else 11.sp,
                                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
                                Text(subtitle, color = Color.White, fontSize = if (compact) 10.sp else 11.sp,
                                    textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }
                errorMessage?.let { msg ->
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF881337).copy(alpha = .42f),
                        border = BorderStroke(1.dp, Color(0xFFFDA4AF).copy(alpha = .55f)), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, color = Color(0xFFFFD1DC), fontSize = 11.sp, maxLines = 2,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), textAlign = TextAlign.Center)
                    }
                }
                Button(onClick = {
                    errorMessage = null
                    isLoading = true
                    loadingProvider = "facebook"
                    val activity = context as? androidx.activity.ComponentActivity
                    if (activity == null) {
                        isLoading = false
                        loadingProvider = null
                        errorMessage = "Facebook sign-in requires an active screen."
                    } else {
                        com.example.data.firebase.FacebookAuthHelper.signIn(
                            activity = activity,
                            onSuccess = { isLoading = false; loadingProvider = null; onAuthSuccess() },
                            onError = { message -> isLoading = false; loadingProvider = null; errorMessage = message }
                        )
                    }
                }, enabled = !isLoading, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(if (compact) 48.dp else 52.dp).testTag("facebook_sign_in_button")) {
                    if (isLoading && loadingProvider == "facebook") CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else {
                        Text("f", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp)
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Facebook", fontWeight = FontWeight.Bold)
                    }
                }
                Button(onClick = {
                    errorMessage = null
                    isLoading = true
                    loadingProvider = "google"
                    AuthHelper.onGoogleSignInClicked(context = context, credentialManager = credentialManager, scope = scope,
                        onAuthSuccess = { isLoading = false; loadingProvider = null; onAuthSuccess() },
                        onAuthError = { msg -> isLoading = false; loadingProvider = null; errorMessage = msg },
                        onAuthCancelled = { details -> isLoading = false; loadingProvider = null; errorMessage = "Google sign-in cancelled: $details" })
                }, enabled = !isLoading, shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF8FC), contentColor = Color(0xFF16072B)),
                    border = BorderStroke(1.5.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth().height(if (compact) 50.dp else 54.dp).shadow(16.dp, CircleShape, ambientColor = RoyalPink.copy(alpha = .55f))
                        .testTag("google_sign_in_button")) {
                    if (isLoading && loadingProvider == "google") CircularProgressIndicator(Modifier.size(22.dp), color = RoyalPurple, strokeWidth = 2.dp)
                    else {
                        androidx.compose.foundation.Canvas(Modifier.size(34.dp)) {
                            val strokeWidth = 6.2.dp.toPx()
                            val stroke = Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            val inset = strokeWidth / 2f + 0.5.dp.toPx()
                            val diameter = size.minDimension - inset * 2
                            val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                            // Four continuous, thick color segments form the familiar Google G.
                            drawArc(Color(0xFF4285F4), -45f, 92f, false, topLeft, arcSize, style = stroke)
                            drawArc(Color(0xFF34A853), 45f, 92f, false, topLeft, arcSize, style = stroke)
                            drawArc(Color(0xFFFBBC05), 135f, 92f, false, topLeft, arcSize, style = stroke)
                            drawArc(Color(0xFFEA4335), 225f, 92f, false, topLeft, arcSize, style = stroke)
                            drawLine(
                                color = Color(0xFF4285F4),
                                start = androidx.compose.ui.geometry.Offset(size.width * .50f, size.height * .5f),
                                end = androidx.compose.ui.geometry.Offset(size.width * .98f, size.height * .5f),
                                strokeWidth = strokeWidth,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("Continue with Google", fontWeight = FontWeight.ExtraBold,
                            fontSize = if (compact) 15.sp else 17.sp)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text("18+ COMMUNITY • SAFE & VERIFIED", color = Color(0xFFB9A3CC),
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }

}
