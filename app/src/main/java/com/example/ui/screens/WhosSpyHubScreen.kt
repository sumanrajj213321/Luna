package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WhosSpyHubScreen(
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val background = Color(0xFF100B1D)
    val gold = Color(0xFFE7B85C)
    Column(
        modifier = Modifier.fillMaxSize().background(background).padding(20.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Spacer(Modifier.height(28.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF211832),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF60456F))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(gold, Color(0xFFC47BCB))), RoundedCornerShape(28.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = Color(0xFF211832))
                }
                Spacer(Modifier.height(24.dp))
                Text("YUNA PARTY GAME", color = gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("Who's the Spy?", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(14.dp))
                Text(
                    "Find the spy before the spy figures out the secret word. Create a room, invite friends, give clues and vote together.",
                    color = Color(0xFFD1C5DC),
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(30.dp))
                Button(
                    onClick = onPlay,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color(0xFF211832))
                ) {
                    Text("Play Who's the Spy", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Play fair · Keep your secret word private",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF8D7C9E),
            style = MaterialTheme.typography.bodySmall
        )
    }
}
