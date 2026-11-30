package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class StarPlanet(val id: String, val name: String, val multiplier: Int, val stars: Int, val hot: Boolean = false, val base: Color, val accent: Color, val ringed: Boolean = false)
private data class StarRoundResult(val round: Int, val planet: StarPlanet)
private data class DemoWinner(val name: String, val points: Long)

private val starPlanets = listOf(
    StarPlanet("p1", "Purple Nebula Orb", 5, 1, base = Color(0xFF7546D8), accent = Color(0xFFD6B8FF)),
    StarPlanet("p2", "Pink Rose Planet", 10, 2, base = Color(0xFFE85C9D), accent = Color(0xFFFFD1E5)),
    StarPlanet("p3", "Violet Ringed Saturn", 25, 3, base = Color(0xFF7852C8), accent = Color(0xFFE0C9FF), ringed = true),
    StarPlanet("p4", "Golden Sun Sphere", 15, 2, base = Color(0xFFFFB52E), accent = Color(0xFFFFF0A6)),
    StarPlanet("p5", "Amber Mars Sun", 5, 1, base = Color(0xFFE87532), accent = Color(0xFFFFD08A)),
    StarPlanet("p6", "Teal-Green Jade Planet", 5, 1, base = Color(0xFF249B83), accent = Color(0xFFB9F5D9)),
    StarPlanet("p7", "Magenta Cosmic Star", 50, 4, base = Color(0xFFD83BBD), accent = Color(0xFFFFB8F5), ringed = true),
    StarPlanet("p8", "Cyan Aqua Ice Planet", 5, 1, base = Color(0xFF35B9D6), accent = Color(0xFFC7F8FF))
)
private val arcadePointPresets = listOf(10, 50, 100, 1000)


@Composable
private fun PlanetOrb(planet: StarPlanet, miniature: Boolean = false, glow: Boolean = false) {
    val motion = rememberInfiniteTransition(label = "planet_orb")
    val ringTurn by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "ring_turn")
    val pulse by motion.animateFloat(0.94f, 1.06f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "orb_pulse")
    Canvas(Modifier.size(if (miniature) 34.dp else 58.dp).graphicsLayer { if (glow) { scaleX = pulse; scaleY = pulse } }) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * if (planet.ringed) 0.31f else 0.37f
        drawCircle(Brush.radialGradient(listOf(planet.accent.copy(alpha = 0.5f), planet.base.copy(alpha = 0.12f), Color.Transparent), center, radius * 2.5f), radius * 2.5f, center)
        if (planet.ringed) rotate(-22f + ringTurn * 0.12f, center) {
            drawOval(planet.accent.copy(alpha = 0.72f), Offset(center.x - radius * 1.75f, center.y - radius * 0.48f), Size(radius * 3.5f, radius * 0.96f), style = Stroke(radius * 0.2f))
        }
        drawCircle(Brush.radialGradient(listOf(planet.accent, planet.base, planet.base.copy(alpha = 0.82f), Color(0xFF09051D)), Offset(center.x - radius * 0.35f, center.y - radius * 0.42f), radius * 2f), radius, center)
        drawCircle(planet.accent.copy(alpha = 0.18f), radius * 0.16f, Offset(center.x + radius * 0.28f, center.y + radius * 0.2f))
        drawCircle(planet.base.copy(alpha = 0.28f), radius * 0.1f, Offset(center.x - radius * 0.3f, center.y + radius * 0.12f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.12f), Color.Transparent), Offset(center.x - radius * 0.36f, center.y - radius * 0.42f), radius * 0.75f), radius * 0.42f, Offset(center.x - radius * 0.36f, center.y - radius * 0.42f))
        if (planet.ringed) rotate(-22f + ringTurn * 0.12f, center) {
            drawOval(planet.accent, Offset(center.x - radius * 1.75f, center.y - radius * 0.48f), Size(radius * 3.5f, radius * 0.96f), style = Stroke(radius * 0.07f))
        }
    }
}

@Composable
private fun CosmicVortex(seconds: Int, selecting: Boolean, modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "vortex")
    val rotation by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(if (selecting) 9000 else 650, easing = LinearEasing)), label = "vortex_rotation")
    Canvas(modifier.size(108.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.38f
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB56BFF).copy(alpha = 0.5f), Color.Transparent), center, radius * 1.8f), radius * 1.8f, center)
        rotate(rotation, center) {
            drawArc(Brush.sweepGradient(listOf(Color.Transparent, Color(0xFF8E4DFF), Color(0xFFFFD86B), Color.Transparent), center), 0f, 300f, false, Offset(center.x-radius, center.y-radius), Size(radius*2, radius*2), style = Stroke(5.dp.toPx()))
        }
        drawCircle(Brush.radialGradient(listOf(Color(0xFF16072D), Color.Black, Color(0xFF482078)), center, radius), radius * 0.76f, center)
        drawCircle(Color(0xFFFFD76B), radius * 0.82f, center, style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
fun StarTreasureScreen(onBack: () -> Unit) {
    // Local demo arcade points only. No VibePlay wallet, coin, Firebase or transfer APIs are used.
    var arcadePoints by remember { mutableLongStateOf(342_010L) }
    var round by remember { mutableIntStateOf(1) }
    var hotPlanetId by remember { mutableStateOf(starPlanets[4].id) }
    var secondsLeft by remember { mutableIntStateOf(25) }
    var selecting by remember { mutableStateOf(true) }
    var selectedPlanet by remember { mutableStateOf<StarPlanet?>(null) }
    var winningPlanet by remember { mutableStateOf<StarPlanet?>(null) }
    var showSummary by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var rulesStep by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<StarRoundResult>() }
    val picks = remember { mutableStateMapOf<String, Long>() }
    val totalPicked = picks.values.sum()
    val floatPhase by rememberInfiniteTransition(label = "orbit_float").animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "orbit_float_phase")
    val beamAngle by rememberInfiniteTransition(label = "reveal_beam").animateFloat(0f, 360f, infiniteRepeatable(tween(720, easing = LinearEasing)), label = "reveal_beam_angle")
    val revealScale by animateFloatAsState(
        targetValue = if (!selecting && winningPlanet != null) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 260f),
        label = "star_reveal_scale"
    )

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else if (selecting) {
                // Run the portal/COMING animation before choosing a winner.
                selecting = false
                winningPlanet = null
                showSummary = false
                secondsLeft = 4
            } else if (winningPlanet == null) {
                // Lock the reveal beam onto exactly one planet after the sweep.
                val result = starPlanets[Random.nextInt(starPlanets.size)]
                winningPlanet = result
                history.add(0, StarRoundResult(round, result))
                showSummary = true
                secondsLeft = 4
            } else {
                round += 1
                hotPlanetId = starPlanets[round % starPlanets.size].id
                picks.clear()
                winningPlanet = null
                showSummary = false
                selecting = true
                secondsLeft = 25
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF080B46), Color(0xFF19086C), Color(0xFF090640))))
            .verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
            Text("STAR TREASURE", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Column(horizontalAlignment = Alignment.End) {
                Text("ARCADE POINTS", color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall)
                Text(arcadePoints.toString(), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Row(Modifier.fillMaxWidth().background(Color(0x55310E8C), RoundedCornerShape(12.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("RESULT", color = Color(0xFFFFD75E), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            if (winningPlanet != null) {
                PlanetOrb(winningPlanet!!, miniature = true)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                winningPlanet?.let { it.name + "  x" + it.multiplier } ?: "Waiting for the first result",
                Modifier.weight(1f), color = Color.White
            )
            TextButton(onClick = { showHistory = true }, contentPadding = PaddingValues(0.dp)) {
                Text("More >", color = Color(0xFFB8C7FF), fontWeight = FontWeight.Bold)
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Today's $round Round", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Current selection: $totalPicked points", color = Color(0xFFCEC5FF), style = MaterialTheme.typography.labelSmall)
            }
            Surface(color = if (selecting) Color(0xFF3C258F) else Color(0xFF8B3D4D), shape = RoundedCornerShape(20.dp)) {
                Text(if (selecting) "SELECT TIME 00:" + secondsLeft.toString().padStart(2, '0') else "REVEAL 00:" + secondsLeft.toString().padStart(2, '0'),
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }

        Box(Modifier.fillMaxWidth().background(Brush.radialGradient(listOf(Color(0xFF5522A8), Color(0xFF1A0A59), Color(0xFF09063B))), RoundedCornerShape(22.dp))
            .border(1.dp, Color(0x66B99BFF), RoundedCornerShape(22.dp)).padding(12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.fillMaxWidth().height(440.dp)) {
                    val cx = maxWidth / 2
                    val cy = 210.dp
                    // One shared radius keeps all eight planet centers and the track on a true circle.
                    val orbitRadius = minOf(maxWidth * 0.36f, 142.dp)
                    val rx = orbitRadius
                    val ry = orbitRadius
                    Canvas(Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, cy.toPx())
                        val radiusPx = orbitRadius.toPx()
                        val ringTopLeft = Offset(center.x - radiusPx, center.y - radiusPx)
                        val ringSize = Size(radiusPx * 2f, radiusPx * 2f)
                        drawCircle(
                            color = Color(0x665B43C4),
                            radius = radiusPx,
                            center = center,
                            style = Stroke(1.5.dp.toPx())
                        )
                        if (!selecting) rotate(beamAngle, center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(Color.Transparent, Color(0xFF5DEBFF), Color(0xFFFFE16B), Color.Transparent),
                                    center
                                ),
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = ringTopLeft,
                                size = ringSize,
                                style = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                    Box(Modifier.offset(x = cx - 54.dp, y = cy - 54.dp).size(108.dp), contentAlignment = Alignment.Center) {
                        CosmicVortex(secondsLeft, selecting, Modifier.fillMaxSize())
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (selecting) "Select time" else if (winningPlanet == null) "COMING" else "WINNER",
                                color = Color(0xFFE5D4FF), style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold)
                            Text(if (selecting) secondsLeft.toString() else if (winningPlanet == null) "•••" else "★",
                                color = Color.White, style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black)
                        }
                    }
                    starPlanets.forEachIndexed { index, planet ->
                        val orbitSpin = if (!selecting && winningPlanet == null) beamAngle.toDouble() * PI / 180.0 else 0.0
                        val angle = (index * 45.0 - 90.0) * PI / 180.0 + orbitSpin
                        val floatY = if (selecting) sin(floatPhase + index * 0.9f) * 4f else 0f
                        val px = cx + rx * cos(angle).toFloat() - 38.dp
                        val py = cy + ry * sin(angle).toFloat() - 55.dp + floatY.dp
                            val picked = picks[planet.id] ?: 0L
                            val isWinner = winningPlanet?.id == planet.id
                            Column(Modifier.offset(x = px, y = py).width(76.dp)
                                .zIndex(if (picked > 0L || isWinner) 3f else 1f)
                                .graphicsLayer { scaleX = if (isWinner) revealScale else 1f; scaleY = if (isWinner) revealScale else 1f }
                                .clickable(enabled = selecting) { selectedPlanet = planet }
                                .padding(vertical = 4.dp, horizontal = 1.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                if (hotPlanetId == planet.id) Surface(color = Color(0xFFE94A43), shape = RoundedCornerShape(8.dp)) {
                                    Text("HOT", Modifier.padding(horizontal = 6.dp, vertical = 1.dp), color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                }
                                PlanetOrb(planet, glow = isWinner)
                                Text("win " + planet.multiplier + " times", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("★".repeat(planet.stars), color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall)
                                if (picked > 0L) Surface(
                                    color = Color(0xFF062F27),
                                    contentColor = Color(0xFF9BFFD7),
                                    shape = RoundedCornerShape(12.dp),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.zIndex(4f)
                                ) {
                                    Text(
                                        "$picked pts",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        color = Color(0xFF9BFFD7),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                                if (isWinner) Text("WINNER", color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }

        Button(onClick = {
            if (selecting && picks.isEmpty() && arcadePoints >= 10) {
                arcadePoints -= 10
                picks[starPlanets.first().id] = 10
            }
        }, enabled = selecting, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A24), contentColor = Color.White)) {
            Text("ONE-CLICK PICK", fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Account Balance", color = Color(0xFFD9D0FF))
            Text("$arcadePoints arcade points", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showHistory = true }, modifier = Modifier.weight(1f)) { Text("ROUND HISTORY") }
            OutlinedButton(onClick = { rulesStep = 0; showRules = true }, modifier = Modifier.weight(1f)) { Text("RULES INTRO") }
        }
        Text("Points are for fun only and have no cash or transfer value.", color = Color(0xFFB9B0E8), style = MaterialTheme.typography.labelSmall)
    }

    selectedPlanet?.let { planet ->
        var dialogAmount by remember(planet.id) { mutableStateOf("10") }
        val gold = Color(0xFFFFC247)
        val goldBrush = Brush.horizontalGradient(listOf(Color(0xFFFFD95A), Color(0xFFFF9800), Color(0xFFFFC247)))
        Dialog(onDismissRequest = { selectedPlanet = null }) {
            Box(
                Modifier.fillMaxWidth().widthIn(max = 360.dp)
                    .shadow(22.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F36B8), Color(0xFF151C7A), Color(0xFF0F1254))))
                    .border(2.dp, goldBrush, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Text("✦  STAR TREASURE  ✦", Modifier.align(Alignment.Center), color = gold, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                        Box(Modifier.align(Alignment.TopEnd).size(32.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFB88BFF), Color(0xFF542B9D))))
                            .border(1.dp, gold, CircleShape).clickable { selectedPlanet = null },
                            contentAlignment = Alignment.Center) {
                            Text("✕", color = Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                    PlanetOrb(planet, glow = true)
                    Text("How many points for", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(planet.name, color = Color(0xFFFFE08A), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
                    Surface(color = Color(0xFF3B2A83), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, gold)) {
                        Text("WIN  x${planet.multiplier}", Modifier.padding(horizontal = 18.dp, vertical = 6.dp), color = gold, fontWeight = FontWeight.Black)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        arcadePointPresets.forEach { amount ->
                            val active = dialogAmount == amount.toString()
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (active) goldBrush else Brush.verticalGradient(listOf(Color(0xFF304CBF), Color(0xFF17236D))))
                                .border(1.dp, if (active) Color(0xFFFFF0A8) else gold.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                                .clickable { dialogAmount = amount.toString() }.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center) {
                                Text(amount.toString(), color = if (active) Color(0xFF20134F) else Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = dialogAmount,
                        onValueChange = { value -> if (value.all(Char::isDigit) && value.length <= 9) dialogAmount = value },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Text("✦", color = gold, fontWeight = FontWeight.Black) },
                        label = { Text("Custom arcade points", color = Color(0xFFFFD77A)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF080F42), unfocusedContainerColor = Color(0xFF080F42),
                            focusedBorderColor = gold, unfocusedBorderColor = Color(0xFF8B76D8),
                            cursorColor = gold
                        )
                    )
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFD34F), Color(0xFFFFB300), Color(0xFFFF6F00))))
                        .border(1.dp, Color(0xFFFFE9A3), RoundedCornerShape(18.dp))
                        .clickable {
                            val amount = dialogAmount.toLongOrNull() ?: 0L
                            if (amount > 0 && amount <= arcadePoints && selecting) {
                                arcadePoints -= amount
                                picks[planet.id] = (picks[planet.id] ?: 0L) + amount
                                selectedPlanet = null
                            }
                        }.padding(vertical = 15.dp), contentAlignment = Alignment.Center) {
                        Text("CONFIRM PICK", color = Color(0xFF24134F), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                    }
                    Text("Balance: $arcadePoints local arcade points", color = Color(0xFFD9D5FF), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    if (showSummary && winningPlanet != null) {
        val result = winningPlanet!!
        val winningPick = picks[result.id] ?: 0L
        val otherPicks = totalPicked - winningPick
        val ownSummary = when {
            winningPick > 0L -> "Your pick matched the winning planet: $winningPick points selected."
            otherPicks > 0L -> "You picked another planet ($otherPicks points). This round's winner was different."
            else -> "You skipped this round — no points were selected."
        }
        val goldBrush = Brush.horizontalGradient(listOf(Color(0xFFFFE16A), Color(0xFFFFB300), Color(0xFFFF7A00)))
        Dialog(onDismissRequest = { showSummary = false }) {
            Box(
                Modifier.fillMaxWidth().widthIn(max = 360.dp)
                    .shadow(24.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F36B8), Color(0xFF151C7A), Color(0xFF0F1254))))
                    .border(2.dp, goldBrush, RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 590.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Text("✦  ROUND $round WINNER  ✦", Modifier.align(Alignment.Center), color = Color(0xFFFFD66B), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        Box(Modifier.align(Alignment.TopEnd).size(32.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFB88BFF), Color(0xFF542B9D))))
                            .border(1.dp, Color(0xFFFFC247), CircleShape).clickable { showSummary = false },
                            contentAlignment = Alignment.Center) {
                            Text("✕", color = Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                    Box(contentAlignment = Alignment.Center) {
                        Box(Modifier.size(124.dp).background(Brush.radialGradient(listOf(Color(0xFFFFD45A).copy(alpha = 0.5f), Color(0xFF9C63FF).copy(alpha = 0.18f), Color.Transparent)), CircleShape))
                        PlanetOrb(result, glow = true)
                    }
                    Text(result.name, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
                    Surface(color = Color(0xFF463078), shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD45A))) {
                        Text("WIN x${result.multiplier}", Modifier.padding(horizontal = 18.dp, vertical = 7.dp), color = Color(0xFFFFE28A), fontWeight = FontWeight.Black)
                    }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(Color(0x664B50B8)).border(1.dp, Color(0x887F8CFF), RoundedCornerShape(14.dp)).padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YOUR ROUND SUMMARY", color = Color(0xFFFFD66B), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                        Text(ownSummary, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("TOP WINNERS  ·  DEMO PREVIEW", color = Color(0xFFFFD66B), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                    listOf(DemoWinner("StarPilot 88", 1250), DemoWinner("NovaRider", 800), DemoWinner("CosmicAce", 450)).forEachIndexed { index, winner ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0x884D57C5), Color(0x665C2E9B))))
                                .border(1.dp, Color(0x668F9BFF), RoundedCornerShape(14.dp)).padding(9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(Modifier.size(30.dp).background(goldBrush, CircleShape), contentAlignment = Alignment.Center) {
                                Text((index + 1).toString(), color = Color(0xFF25134F), fontWeight = FontWeight.Black)
                            }
                            Box(Modifier.size(34.dp).background(Brush.radialGradient(listOf(Color(0xFFB7C9FF), Color(0xFF5344A4))), CircleShape), contentAlignment = Alignment.Center) {
                                Text(winner.name.take(1), color = Color.White, fontWeight = FontWeight.Black)
                            }
                            Text(winner.name, Modifier.weight(1f), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                            Surface(color = Color(0xFF33245F), shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFC247))) {
                                Text(String.format("%,d pts", winner.points), Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Color(0xFFFFE08A), fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text("Demo leaderboard only; no real player payouts.", color = Color(0xFFD0CCFF), style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(Color(0xFFFFD34F), Color(0xFFFFB300), Color(0xFFFF6F00))))
                        .border(1.dp, Color(0xFFFFE9A3), RoundedCornerShape(18.dp))
                        .clickable { showSummary = false; selectedPlanet = result }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text("FOLLOW THE MASTER TO PICK", color = Color(0xFF24134F), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = { Text("Round History") },
            text = {
                if (history.isEmpty()) Text("No completed rounds yet. Results will appear here after each 25-second selection.")
                else Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    history.forEach { item ->
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            PlanetOrb(item.planet, miniature = true)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Round " + item.round, fontWeight = FontWeight.Bold)
                                Text(item.planet.name, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("x" + item.planet.multiplier, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("DONE") } }
        )
    }

    if (showRules) {
        val ruleTitles = listOf("Choose a planet", "Pick arcade points", "Wait for the reveal", "Check the result")
        val ruleDescriptions = listOf(
            "Tap any of the 8 planets while the 25-second selection timer is running.",
            "Choose a preset or enter a custom amount of local arcade points. Your selection uses only this game's demo points.",
            "When the timer reaches zero, one planet is selected for the round and highlighted.",
            "See the round result and history. Arcade points are non-transferable, have no cash value, and never affect VibePlay coins."
        )
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("Rules Introduction · Step " + (rulesStep + 1) + " of 4") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(4) { index ->
                            Box(Modifier.weight(1f).height(5.dp).background(if (index <= rulesStep) Color(0xFF7C4DFF) else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
                        }
                    }
                    Text(ruleTitles[rulesStep], fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(ruleDescriptions[rulesStep])
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (rulesStep < 3) rulesStep++ else showRules = false
                }) { Text(if (rulesStep < 3) "NEXT" else "GOT IT") }
            },
            dismissButton = { TextButton(onClick = { if (rulesStep > 0) rulesStep-- else showRules = false }) { Text(if (rulesStep > 0) "BACK" else "CLOSE") } }
        )
    }
}
