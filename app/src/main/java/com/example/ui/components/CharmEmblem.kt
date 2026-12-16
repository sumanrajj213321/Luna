package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.data.model.CharmProgression

/**
 * Uses the uploaded artwork for Charm Levels 1–12.
 * Levels above 12 retain the Level 12 artwork until their matching artwork is supplied.
 */
@Composable
fun CharmEmblem(
    level: Int = 1,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    showLevel: Boolean = false,
    showRankLabel: Boolean = false
) {
    val rank = level.coerceIn(1, 21)
    val artwork = when (rank) {
        1 -> R.drawable.charm1
        2 -> R.drawable.charm2
        3 -> R.drawable.charm3
        4 -> R.drawable.charm4
        5 -> R.drawable.charm5
        6 -> R.drawable.charm6
        7 -> R.drawable.charm7
        8 -> R.drawable.charm8
        9 -> R.drawable.charm9
        10 -> R.drawable.charm10
        11 -> R.drawable.charm11
        else -> R.drawable.charm_level_12
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Image(
            painter = painterResource(artwork),
            contentDescription = "Charm level $rank badge",
            modifier = Modifier.size(size * 1.38f),
            contentScale = ContentScale.Fit
        )
        if (showLevel) {
            Text("Lv.$rank", color = Color(0xFFFFE6B0), fontSize = (size.value * .28f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        if (showRankLabel) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF21152F),
                border = BorderStroke(1.dp, Color(0xFFB98B66))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text("Lv.$rank", color = Color(0xFFFFF4E4), fontSize = (size.value * .25f).sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(CharmProgression.nameForLevel(rank.toLong()), color = Color(0xFFFFDDA8), fontSize = (size.value * .23f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
