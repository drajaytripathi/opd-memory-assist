package com.vinyasvastha.opdmemory.ui.screens.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import com.vinyasvastha.opdmemory.ui.theme.AccentAmber
import com.vinyasvastha.opdmemory.ui.theme.AccentBlue
import com.vinyasvastha.opdmemory.ui.theme.AccentEmerald
import com.vinyasvastha.opdmemory.ui.theme.DarkBorder
import com.vinyasvastha.opdmemory.ui.theme.DarkCard
import com.vinyasvastha.opdmemory.ui.theme.TextMuted
import com.vinyasvastha.opdmemory.ui.theme.TextPrimary
import com.vinyasvastha.opdmemory.ui.theme.TextSecondary
import java.io.File

private val LinkBlue = Color(0xFF60A5FA)

/**
 * The read-only side of "My keywords": home lists when nothing is focused,
 * otherwise the focused keyword with its Direct, Shared and Indirect boxes.
 * Nothing here creates or changes entries; that lives in CreateEntryScreen.
 */
@Composable
fun MyKeywordsViewer(
    focused: KeywordEntity?,
    trail: List<KeywordEntity>,
    focusedTags: List<GlobalTagEntity>,
    directList: List<KeywordEntity>,
    indirectLinks: List<IndirectConnection>,
    pinned: List<KeywordEntity>,
    recent: List<KeywordEntity>,
    allKeywords: List<KeywordEntity>,
    selectedTag: GlobalTagEntity?,
    onOpen: (KeywordEntity) -> Unit,
    onOpenId: (Long) -> Unit,
    onHome: () -> Unit,
    onTogglePinned: () -> Unit,
    onEdit: (KeywordEntity) -> Unit,
    onViewPhoto: (KeywordEntity) -> Unit,
    onCreateEntry: () -> Unit
) {
    if (focused == null) {
        HomeLists(pinned, recent, allKeywords, selectedTag, onOpen, onCreateEntry)
    } else {
        FocusedKeyword(
            focused, trail, focusedTags, directList, indirectLinks,
            onOpen, onOpenId, onHome, onTogglePinned, onEdit, onViewPhoto
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeLists(
    pinned: List<KeywordEntity>,
    recent: List<KeywordEntity>,
    allKeywords: List<KeywordEntity>,
    selectedTag: GlobalTagEntity?,
    onOpen: (KeywordEntity) -> Unit,
    onCreateEntry: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selectedTag == null) {
            if (pinned.isNotEmpty()) {
                SectionBox("Pinned", AccentAmber, pinned.size) {
                    FlowRow { pinned.forEach { KeywordChip(it.title, AccentAmber, it.hasPhoto) { onOpen(it) } } }
                }
            }
            if (recent.isNotEmpty()) {
                SectionBox("Recent", TextMuted, null) {
                    FlowRow { recent.forEach { KeywordChip(it.title, TextSecondary, it.hasPhoto) { onOpen(it) } } }
                }
            }
        }
        SectionBox(selectedTag?.let { "${it.name} keywords" } ?: "All keywords", LinkBlue, allKeywords.size) {
            if (allKeywords.isEmpty()) {
                Text(
                    text = if (selectedTag == null) "No entries yet." else "No entries in ${selectedTag.name} yet.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onCreateEntry,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create new entry", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            } else {
                FlowRow { allKeywords.forEach { KeywordChip(it.title, LinkBlue, it.hasPhoto) { onOpen(it) } } }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusedKeyword(
    focused: KeywordEntity,
    trail: List<KeywordEntity>,
    focusedTags: List<GlobalTagEntity>,
    directList: List<KeywordEntity>,
    indirectLinks: List<IndirectConnection>,
    onOpen: (KeywordEntity) -> Unit,
    onOpenId: (Long) -> Unit,
    onHome: () -> Unit,
    onTogglePinned: () -> Unit,
    onEdit: (KeywordEntity) -> Unit,
    onViewPhoto: (KeywordEntity) -> Unit
) {
    // A 2-hop keyword that is also a direct link is already in the Direct box
    val directIds = directList.map { it.id }.toSet()
    val twoHop = indirectLinks.filter { it.indirectKeywordId !in directIds }
    val routes = twoHop.groupBy { it.indirectKeywordId }
    // Reached through two or more direct links: the strongest associations
    val shared = routes.values.filter { it.size > 1 }.sortedBy { it.first().indirectKeywordTitle.lowercase() }
    val sharedIds = shared.map { it.first().indirectKeywordId }.toSet()
    val groups = twoHop.filter { it.indirectKeywordId !in sharedIds }.groupBy { it.directKeywordTitle }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TrailRow(trail, onOpen, onHome)

        // Focus card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCard),
            border = BorderStroke(1.dp, DarkBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = focused.title,
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onTogglePinned) {
                        Icon(
                            imageVector = if (focused.pinned) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = if (focused.pinned) "Unpin" else "Pin",
                            tint = if (focused.pinned) AccentAmber else TextMuted
                        )
                    }
                    IconButton(onClick = { onEdit(focused) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit entry", tint = TextMuted)
                    }
                }
                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = "${directList.size} direct · ${routes.size} indirect",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                    if (focusedTags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            focusedTags.forEach { TagPill(it.name) }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        if (focused.hasPhoto) {
                            AsyncImage(
                                model = File(focused.imagePath!!),
                                contentDescription = "Photo of ${focused.title}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, AccentAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .clickable { onViewPhoto(focused) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column {
                            Text("DESCRIPTION", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            if (focused.notes.isNullOrBlank()) {
                                Text("No description yet. Tap the pencil to add one.", color = TextMuted, fontSize = 13.sp)
                            } else {
                                Text(focused.notes, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }

        SectionBox("Direct", AccentEmerald, directList.size) {
            if (directList.isEmpty()) {
                Text("Nothing linked yet. Tap the pencil to link keywords.", color = TextMuted, fontSize = 13.sp)
            } else {
                FlowRow { directList.forEach { KeywordChip(it.title, AccentEmerald, it.hasPhoto) { onOpen(it) } } }
            }
        }

        if (shared.isNotEmpty()) {
            SectionBox("Shared links", AccentAmber, shared.size, hint = "reached 2+ ways") {
                shared.forEach { ways ->
                    val target = ways.first()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KeywordChip(target.indirectKeywordTitle, AccentAmber, !target.indirectImagePath.isNullOrBlank()) {
                            onOpenId(target.indirectKeywordId)
                        }
                        Text(
                            text = "via " + ways.joinToString(" + ") { it.directKeywordTitle },
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SectionBox("Indirect", LinkBlue, groups.values.sumOf { it.size }) {
            if (groups.isEmpty()) {
                Text("No other indirect links.", color = TextMuted, fontSize = 13.sp)
            } else {
                val collapsed = remember(focused.id) { mutableStateMapOf<String, Boolean>() }
                groups.forEach { (via, items) ->
                    val isCollapsed = collapsed[via] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { collapsed[via] = !isCollapsed }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = if (isCollapsed) "Show" else "Hide",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("via $via (${items.size})", color = TextSecondary, fontSize = 12.sp)
                    }
                    if (!isCollapsed) {
                        FlowRow {
                            items.forEach {
                                KeywordChip(it.indirectKeywordTitle, LinkBlue, !it.indirectImagePath.isNullOrBlank()) {
                                    onOpenId(it.indirectKeywordId)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Home › Heart Burn › Pantop DSR. Tapping a step jumps back to it. */
@Composable
private fun TrailRow(trail: List<KeywordEntity>, onOpen: (KeywordEntity) -> Unit, onHome: () -> Unit) {
    val scroll = rememberScrollState()
    LaunchedEffect(trail.size) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onHome() }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Home, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Home", color = TextMuted, fontSize = 12.sp)
        }
        trail.forEachIndexed { index, step ->
            val isLast = index == trail.lastIndex
            Text("›", color = TextMuted, fontSize = 12.sp)
            Text(
                text = step.title,
                color = if (isLast) TextPrimary else TextMuted,
                fontSize = 12.sp,
                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(enabled = !isLast) { onOpen(step) }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun SectionBox(
    title: String,
    color: Color,
    count: Int?,
    hint: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                val side = listOfNotNull(hint, count?.toString()).joinToString(" · ")
                if (side.isNotEmpty()) Text(side, color = TextMuted, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
internal fun KeywordChip(title: String, color: Color, hasPhoto: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasPhoto) {
            Icon(Icons.Default.CameraAlt, contentDescription = "Has photo", tint = AccentAmber, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TagPill(name: String) {
    Text(
        text = name,
        color = TextSecondary,
        fontSize = 11.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

private val KeywordEntity.hasPhoto: Boolean get() = !imagePath.isNullOrBlank()

/**
 * Search-only bar that sits at the bottom of the screen, in thumb reach.
 * Suggestions open above it. It never creates entries.
 */
@Composable
fun ViewerSearchBar(
    query: String,
    selectedTag: GlobalTagEntity?,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    isDropdownOpen: Boolean,
    suggestions: List<KeywordEntity>,
    onSelectSuggestion: (KeywordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (isDropdownOpen) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                border = BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                if (suggestions.isEmpty()) {
                    Text(
                        text = "No match for \"$query\". Use New entry to add it.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(suggestions, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSuggestion(item) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    if (!item.notes.isNullOrBlank()) {
                                        Text(item.notes, color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (!item.imagePath.isNullOrBlank()) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Has photo", tint = AccentAmber, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = if (selectedTag != null) "Search inside ${selectedTag.name}" else "Search keyword or description",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkCard,
                unfocusedContainerColor = DarkCard,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = DarkBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
