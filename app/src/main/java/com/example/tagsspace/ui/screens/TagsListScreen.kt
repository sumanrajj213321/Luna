package com.example.tagsspace.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tagsspace.model.BondTag
import com.example.tagsspace.model.BondType
import com.example.tagsspace.ui.components.TagsGrid
import com.example.tagsspace.ui.components.BondEmblemIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsListScreen(
    tags: List<BondTag>,
    onTagClick: (BondTag) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedFilter by remember { mutableStateOf<BondType?>(null) }

    val filteredTags = remember(selectedFilter, tags) {
        if (selectedFilter == null) tags
        else tags.filter { it.bondType == selectedFilter }
    }

    val filterChips = listOf(
        Triple<BondType?, String, String>(null, "All", "ALL"),
        Triple(BondType.BRO, "Bro", "BRO"),
        Triple(BondType.BESTIE, "Bestie", "BESTIE"),
        Triple(BondType.CONFIDENT, "Confidant", "CONFIDENT"),
        Triple(BondType.CP, "Couple", "COUPLE")
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            TopAppBar(
                title = {
                    Row(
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
                            text = "Tags",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF3E8FF))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${filteredTags.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Horizontal Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterChips) { (type, label, iconKey) ->
                        val isSelected = selectedFilter == type
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) Color(0xFF7C3AED) else Color.White
                                )
                                .clickable { selectedFilter = type }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (type == null) {
                                    AllTagsEmblem(modifier = Modifier.size(21.dp))
                                } else {
                                    BondEmblemIcon(type = type, size = 22.dp)
                                }
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            }

            // 3-Column Tags Grid
            item {
                TagsGrid(
                    tags = filteredTags,
                    onTagClick = onTagClick
                )
            }
        }
    }
}


@Composable
private fun AllTagsEmblem(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = androidx.compose.ui.geometry.Offset(w / 2f, h / 2f)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x, h * 0.04f)
            cubicTo(w * 0.59f, h * 0.34f, w * 0.67f, h * 0.41f, w * 0.96f, center.y)
            cubicTo(w * 0.67f, h * 0.59f, w * 0.59f, h * 0.67f, center.x, h * 0.96f)
            cubicTo(w * 0.41f, h * 0.67f, w * 0.33f, h * 0.59f, w * 0.04f, center.y)
            cubicTo(w * 0.33f, h * 0.41f, w * 0.41f, h * 0.33f, center.x, h * 0.04f)
            close()
        }
        drawPath(path, androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(Color(0xFFFFD76A), Color(0xFFFF8A3D), Color(0xFFB45CFF), Color(0xFF54D8FF))
        ))
        drawCircle(Color.White.copy(alpha = 0.9f), radius = w * 0.09f, center = center)
    }
}
