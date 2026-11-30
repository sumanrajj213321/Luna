package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class StarPlanet(val id: String, val name: String, val multiplier: Int, val stars: Int, val hot: Boolean = false, val symbol: String)
private data class StarRoundResult(val round: Int, val planet: StarPlanet)
private data class DemoWinner(val name: String, val points: Long)

private val starPlanets = listOf(
    StarPlanet("p1", "Crimson Orb", 5, 1, symbol = "🔴"),
    StarPlanet("p2", "Pink Nebula", 10, 2, symbol = "🩷"),
    StarPlanet("p3", "Ringed Saturn", 25, 3, symbol = "🪐"),
    StarPlanet("p4", "Solar Core", 15, 2, symbol = "☀️"),
    StarPlanet("p5", "Amber Sun", 5, 1, hot = true, symbol = "🌞"),
    StarPlanet("p6", "Jade World", 5, 1, symbol = "🌍"),
    StarPlanet("p7", "Magenta Star", 50, 4, symbol = "💫"),
    StarPlanet("p8", "Aqua Planet", 5, 1, symbol = "🌐")
)
private val arcadePointPresets = listOf(10, 50, 100, 1000)

@Composable
fun StarTreasureScreen(onBack: () -> Unit) {
    // Local demo arcade points only. No VibePlay wallet, coin, Firebase or transfer APIs are used.
    var arcadePoints by remember { mutableLongStateOf(342_010L) }
    var round by remember { mutableIntStateOf(2497) }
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
                selecting = false
                val result = starPlanets[Random.nextInt(starPlanets.size)]
                winningPlanet = result
                history.add(0, StarRoundResult(round, result))
                showSummary = true
                secondsLeft = 4
            } else {
                round += 1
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

        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("GRAND" to "59,157", "MAJOR" to "12,686", "MINOR" to "1,599", "MINI" to "168").forEach { (name, value) ->
                Column(Modifier.weight(1f).border(1.dp, Color(0x66FFD75E), RoundedCornerShape(10.dp))
                    .background(Color(0x332C1A83), RoundedCornerShape(10.dp)).padding(vertical = 9.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(value, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(Modifier.fillMaxWidth().background(Color(0x55310E8C), RoundedCornerShape(12.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("RESULT", color = Color(0xFFFFD75E), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Text(
                winningPlanet?.let { it.symbol + "  " + it.name + "  x" + it.multiplier } ?: "★  🪐  ★  ☀️  ★",
                Modifier.weight(1f), color = Color.White
            )
            TextButton(onClick = { showHistory = true }, contentPadding = PaddingValues(0.dp)) {
                Text("History", color = Color(0xFFB8C7FF))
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
                Box(Modifier.size(82.dp).graphicsLayer { scaleX = revealScale; scaleY = revealScale }
                    .border(3.dp, if (winningPlanet != null) Color(0xFFFFD75E) else Color(0xFFB99BFF), CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF9B58FF), Color(0xFF160744))), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(winningPlanet?.symbol ?: if (selecting) secondsLeft.toString() else "✨",
                        color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                }
                if (winningPlanet != null) {
                    Text("ROUND RESULT · " + winningPlanet!!.name, color = Color(0xFFFFD75E), fontWeight = FontWeight.ExtraBold)
                    Text("WIN x" + winningPlanet!!.multiplier, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                for (row in 0..1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        starPlanets.subList(row * 4, row * 4 + 4).forEach { planet ->
                            val picked = picks[planet.id] ?: 0L
                            val isWinner = winningPlanet?.id == planet.id
                            Column(Modifier.weight(1f)
                                .graphicsLayer { scaleX = if (isWinner) revealScale else 1f; scaleY = if (isWinner) revealScale else 1f }
                                .border(if (isWinner) 3.dp else 1.dp,
                                    if (isWinner) Color(0xFFFFD75E) else if (picked > 0) Color(0xFFFFD75E) else Color(0x557D70C8),
                                    RoundedCornerShape(13.dp))
                                .background(if (isWinner) Color(0x995D3AA8) else Color(0x332E1A7B), RoundedCornerShape(13.dp))
                                .clickable(enabled = selecting) { selectedPlanet = planet }
                                .padding(vertical = 10.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (planet.hot) Text("HOT", color = Color(0xFFFF684D), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                Text(planet.symbol, style = MaterialTheme.typography.headlineMedium)
                                Text("WIN " + planet.multiplier + " TIMES", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("★".repeat(planet.stars), color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall)
                                if (picked > 0) Text("$picked pts", color = Color(0xFF7CFFB2), style = MaterialTheme.typography.labelSmall)
                                if (isWinner) Text("WINNER", color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    if (row == 0) Spacer(Modifier.height(8.dp))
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
        AlertDialog(
            onDismissRequest = { selectedPlanet = null },
            title = { Text(planet.name + " · x" + planet.multiplier) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose arcade points for this planet")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        arcadePointPresets.forEach { amount ->
                            OutlinedButton(onClick = { dialogAmount = amount.toString() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) { Text(amount.toString()) }
                        }
                    }
                    OutlinedTextField(value = dialogAmount, onValueChange = { value -> if (value.all(Char::isDigit) && value.length <= 9) dialogAmount = value },
                        label = { Text("Custom points") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amount = dialogAmount.toLongOrNull() ?: 0L
                    if (amount > 0 && amount <= arcadePoints && selecting) {
                        arcadePoints -= amount
                        picks[planet.id] = (picks[planet.id] ?: 0L) + amount
                        selectedPlanet = null
                    }
                }) { Text("CONFIRM") }
            },
            dismissButton = { TextButton(onClick = { selectedPlanet = null }) { Text("CANCEL") } }
        )
    }

    if (showSummary && winningPlanet != null) {
        val result = winningPlanet!!
        AlertDialog(
            onDismissRequest = { showSummary = false },
            title = { Text("Round $round Result") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(result.symbol, style = MaterialTheme.typography.headlineLarge)
                        Column {
                            Text(result.name, fontWeight = FontWeight.ExtraBold)
                            Text("Multiplier x" + result.multiplier, color = Color(0xFFB58B00), fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Top winners · demo preview", fontWeight = FontWeight.Bold)
                    listOf(DemoWinner("StarPilot 88", 1250), DemoWinner("NovaRider", 800), DemoWinner("CosmicAce", 450)).forEachIndexed { index, winner ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text((index + 1).toString() + ". " + winner.name)
                            Text(winner.points.toString() + " pts", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Demo leaderboard only; no real player payouts.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showSummary = false; selectedPlanet = result }) {
                    Text("FOLLOW THE MASTER TO PICK")
                }
            },
            dismissButton = { TextButton(onClick = { showSummary = false }) { Text("CLOSE") } }
        )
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
                            Text(item.planet.symbol, style = MaterialTheme.typography.titleLarge)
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
