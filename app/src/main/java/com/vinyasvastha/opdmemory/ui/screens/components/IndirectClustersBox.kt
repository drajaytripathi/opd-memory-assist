package com.vinyasvastha.opdmemory.ui.screens.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import com.vinyasvastha.opdmemory.ui.theme.AccentIndigo
import com.vinyasvastha.opdmemory.ui.theme.DarkBackground
import com.vinyasvastha.opdmemory.ui.theme.DarkCard
import com.vinyasvastha.opdmemory.ui.theme.TextMuted
import com.vinyasvastha.opdmemory.ui.theme.TextPrimary

@Composable
fun IndirectClustersBox(
    clusters: Map<String, List<IndirectConnection>>,
    onKeywordClick: (KeywordEntity) -> Unit,
    onPhotoClick: (KeywordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, AccentIndigo.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AccentIndigo)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BOX 2: INDIRECT CLUSTERS",
                        color = AccentIndigo,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                val totalCount = clusters.values.sumOf { it.size }
                Text(
                    text = "$totalCount indirect",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }

            Text(
                text = "Keywords where direct items above are also linked:",
                color = TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )

            if (clusters.isEmpty()) {
                Text(
                    text = "No secondary connections found for current direct items.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    clusters.forEach { (directConnector, indirectList) ->
                        ClusterGroupCard(
                            directConnector = directConnector,
                            indirectList = indirectList,
                            onKeywordClick = onKeywordClick,
                            onPhotoClick = onPhotoClick
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClusterGroupCard(
    directConnector: String,
    indirectList: List<IndirectConnection>,
    onKeywordClick: (KeywordEntity) -> Unit,
    onPhotoClick: (KeywordEntity) -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = "🔗 Via $directConnector:",
                    color = AccentIndigo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                indirectList.forEach { indirect ->
                    val entity = KeywordEntity(
                        id = indirect.indirectKeywordId,
                        title = indirect.indirectKeywordTitle,
                        imagePath = indirect.indirectImagePath
                    )
                    IndirectChip(
                        item = entity,
                        onClick = { onKeywordClick(entity) },
                        onPhotoClick = { onPhotoClick(entity) }
                    )
                }
            }
        }
    }
}

@Composable
private fun IndirectChip(
    item: KeywordEntity,
    onClick: () -> Unit,
    onPhotoClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "↳",
                color = AccentIndigo,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (!item.imagePath.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clickable { onPhotoClick() }
                    .background(Color(0xFFD97706).copy(alpha = 0.25f))
                    .padding(horizontal = 5.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "View Photo",
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
