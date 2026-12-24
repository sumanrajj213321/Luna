package com.example.tagsspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.theme.BondThemes

@Composable
fun TagsGrid(
    tags: List<BondTag>,
    modifier: Modifier = Modifier,
    onTagClick: (BondTag) -> Unit
) {
    // 3 columns layout using Column and Rows
    val chunkedTags = tags.chunked(3)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        chunkedTags.forEach { rowTags ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowTags.forEach { tag ->
                    Box(modifier = Modifier.weight(1f)) {
                        TagCard(tag = tag, onClick = { onTagClick(tag) })
                    }
                }
                // Fill empty slots if row has fewer than 3 items
                val remaining = 3 - rowTags.size
                if (remaining > 0) {
                    repeat(remaining) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun TagCard(
    tag: BondTag,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currentLevel = BondThemes.calculateLevelFromPoints(tag.intimacyPoints).coerceAtLeast(tag.level)
    val gradient = BondThemes.getCardGradient(tag.bondType, currentLevel)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = BondThemes.getPrimaryColor(tag.bondType, currentLevel))
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top-Left Level Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (currentLevel >= 16) Color.Black.copy(alpha = 0.35f)
                            else Color.White.copy(alpha = 0.22f)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (currentLevel >= 16) "💎" else tag.bondType.emoji,
                            fontSize = 9.sp
                        )
                        Text(
                            text = "LV$currentLevel",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Centered 3D Emblem Symbol
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                BondEmblemIcon(type = tag.bondType, size = 42.dp)
            }

            // Bottom Avatar & Username
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(2.dp, CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    AsyncImage(
                        model = tag.avatarUrl,
                        contentDescription = tag.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = tag.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                )
            }
        }
    }
}
