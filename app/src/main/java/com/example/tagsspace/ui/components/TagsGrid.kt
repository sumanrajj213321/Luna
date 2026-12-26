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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.res.painterResource
import com.example.R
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
            .border(1.5.dp, BondThemes.getPrimaryColor(tag.bondType, currentLevel).copy(alpha = 0.82f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        // Large inset rounded-square panel inspired by the reference level cards.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.075f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(13.dp))
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Centered level badge with bold italic sans-serif typography.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(BondThemes.getPrimaryColor(tag.bondType, currentLevel).copy(alpha = 0.48f))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BondEmblemIcon(type = tag.bondType, size = 13.dp)
                        Text(
                            text = "LV$currentLevel",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    if (tag.bondType == com.example.tagsspace.model.BondType.CP) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.couple_card),
                            contentDescription = "Couple emblem",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        BondEmblemIcon(type = tag.bondType, size = 44.dp)
                    }
                }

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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
