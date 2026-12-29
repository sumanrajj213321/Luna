package com.example.tagsspace.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.tagsspace.model.BffSpaceData
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.ExclusiveBond
import com.example.tagsspace.ui.components.CpBannerCard
import com.example.tagsspace.ui.components.ExclusiveRelationshipCard
import com.example.tagsspace.ui.components.TagsGrid
import com.example.ui.components.VibeAvatar

@Composable
fun BffSpaceScreen(
    data: BffSpaceData,
    onNavigateToCoupleHome: () -> Unit,
    onNavigateToCpSpace: (ExclusiveBond) -> Unit,
    onNavigateToExclusiveSpace: (ExclusiveBond) -> Unit,
    onNavigateToTagSpace: (BondTag) -> Unit,
    onNavigateToTagsList: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onSendTagRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Header: "VIVAN'S BFF Space", counts, and top-right avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "${data.user.name.uppercase()}'S",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF7C3AED),
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Title with signature purple accent line
                        Column {
                            Text(
                                text = "BFF Space",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A),
                                letterSpacing = (-0.5).sp
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF7C3AED))
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${data.totalBondsCount} bonds · ${data.totalCpCount} CP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B)
                        )
                    }

                    // User Profile Avatar (clickable to view Profile Preview)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable(onClick = onNavigateToProfile)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .shadow(6.dp, CircleShape, spotColor = Color(0xFF7C3AED))
                                .border(2.5.dp, Color(0xFF7C3AED), CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFFE2E8F0))
                        ) {
                            VibeAvatar(
                                avatarUrl = data.user.avatarUrl.ifBlank { "firestore-avatar://${data.user.id}" },
                                username = data.user.name,
                                size = 52.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Text(
                            text = "Profile >",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7C3AED),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // Tag invitations are sent through the existing friend-only relationship flow.
            item {
                Button(
                    onClick = onSendTagRequest,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7C3AED),
                        contentColor = Color.White
                    )
                ) {
                    Text("Send Tag Request")
                }
            }

            // Section 1: CP Banner Card
            if (data.cpBond != null) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(title = "CP")

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "CP Space >",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEC4899),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFFDF2F8))
                                        .clickable { onNavigateToCpSpace(data.cpBond) }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                                Text(
                                    text = "Couple Home >",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7C3AED),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF3E8FF))
                                        .clickable(onClick = onNavigateToCoupleHome)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        CpBannerCard(
                            bond = data.cpBond,
                            onClick = onNavigateToCoupleHome
                        )
                    }
                }
            }

            // Section 2: Show every accepted non-CP relationship as a full couple-style card.
            val exclusiveTags = data.tags.filter { it.bondType != com.example.tagsspace.model.BondType.CP }
            if (exclusiveTags.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = "Exclusive relationships",
                            count = exclusiveTags.size
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        exclusiveTags.forEach { tag ->
                            ExclusiveRelationshipCard(
                                bond = com.example.tagsspace.model.ExclusiveBond(
                                    id = tag.id,
                                    partnerA = data.user,
                                    partnerB = com.example.tagsspace.model.BondUser(tag.userId, tag.name, tag.avatarUrl),
                                    bannerImageUrl = "",
                                    daysTogether = tag.daysTogether,
                                    level = tag.level,
                                    bondType = tag.bondType,
                                    intimacyPoints = tag.intimacyPoints,
                                    title = tag.bondType.label
                                ),
                                modifier = Modifier.padding(bottom = 10.dp),
                                onClick = { onNavigateToTagSpace(tag) }
                            )
                        }
                    }
                }
            }

            // Section 3: Tags Grid (68) with VIEW ALL
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Tags",
                            count = data.totalBondsCount
                        )

                        Text(
                            text = "VIEW ALL >",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7C3AED),
                            letterSpacing = 0.5.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onNavigateToTagsList)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TagsGrid(
                        tags = data.tags,
                        onTagClick = onNavigateToTagSpace
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF7C3AED))
        )

        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF0F172A)
        )

        if (count != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFF3E8FF))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$count",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF7C3AED)
                )
            }
        }
    }
}
