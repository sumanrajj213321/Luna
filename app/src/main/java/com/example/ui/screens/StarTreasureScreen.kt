package com.example.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private data class StarPlanet(val id: String, val name: String, val multiplier: Int, val stars: Int, val hot: Boolean = false, val symbol: String)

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
    // Game-only points are local to this screen and never touch the user's VibePlay coin balance.
    var arcadePoints by remember { mutableLongStateOf(342_010L) }
    var round by remember { mutableIntStateOf(2497) }
    var secondsLeft by remember { mutableIntStateOf(25) }
    var selecting by remember { mutableStateOf(true) }
    var selectedPlanet by remember { mutableStateOf<StarPlanet?>(null) }
    val picks = remember { mutableStateMapOf<String, Long>() }
    val totalPicked = picks.values.sum()

    LaunchedEffect(round, selecting) {
        while (true) {
            delay(1_000)
            if (secondsLeft > 1) secondsLeft -= 1
            else if (selecting) {
                selecting = false
                secondsLeft = 4
            } else {
                round += 1
                picks.clear()
                selecting = true
                secondsLeft = 25
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080B46), Color(0xFF19086C), Color(0xFF090640))))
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

        Row(Modifier.fillMaxWidth().background(Color(0x55310E8C), RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("RESULT", color = Color(0xFFFFD75E), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(12.dp))
            Text("★  🪐  ★  ☀️  ★", Modifier.weight(1f), color = Color.White)
            Text("More >", color = Color(0xFFB8C7FF))
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Today's " + round + " Round", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Current selection: " + totalPicked + " points", color = Color(0xFFCEC5FF), style = MaterialTheme.typography.labelSmall)
            }
            Surface(color = if (selecting) Color(0xFF3C258F) else Color(0xFF8B3D4D), shape = RoundedCornerShape(20.dp)) {
                Text(if (selecting) "SELECT TIME 00:" + secondsLeft.toString().padStart(2, '0') else "REVEAL 00:" + secondsLeft.toString().padStart(2, '0'),
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
        }

        Box(Modifier.fillMaxWidth().background(Brush.radialGradient(listOf(Color(0xFF5522A8), Color(0xFF1A0A59), Color(0xFF09063B))), RoundedCornerShape(22.dp))
            .border(1.dp, Color(0x66B99BFF), RoundedCornerShape(22.dp)).padding(12.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(82.dp).border(3.dp, Color(0xFFFFD75E), CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF9B58FF), Color(0xFF160744))), CircleShape), contentAlignment = Alignment.Center) {
                    Text(if (selecting) secondsLeft.toString() else "✨", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(12.dp))
                for (row in 0..1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        starPlanets.subList(row * 4, row * 4 + 4).forEach { planet ->
                            val picked = picks[planet.id] ?: 0L
                            Column(Modifier.weight(1f).border(1.dp, if (picked > 0) Color(0xFFFFD75E) else Color(0x557D70C8), RoundedCornerShape(13.dp))
                                .background(Color(0x332E1A7B), RoundedCornerShape(13.dp))
                                .clickable(enabled = selecting) { selectedPlanet = planet }
                                .padding(vertical = 10.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (planet.hot) Text("HOT", color = Color(0xFFFF684D), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                Text(planet.symbol, style = MaterialTheme.typography.headlineMedium)
                                Text("WIN " + planet.multiplier + " TIMES", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("★".repeat(planet.stars), color = Color(0xFFFFD75E), style = MaterialTheme.typography.labelSmall)
                                if (picked > 0) Text(picked.toString() + " pts", color = Color(0xFF7CFFB2), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (row == 0) Spacer(Modifier.height(8.dp))
                }
            }
        }

        Button(onClick = {
            if (selecting) {
                if (picks.isEmpty() && arcadePoints >= 10) {
                    arcadePoints -= 10
                    picks[starPlanets.first().id] = 10
                }
            }
        }, enabled = selecting, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8A24), contentColor = Color.White)) {
            Text("ONE-CLICK PICK", fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Account Balance", color = Color(0xFFD9D0FF))
            Text(arcadePoints.toString() + " arcade points", color = Color.White, fontWeight = FontWeight.Bold)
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
}
