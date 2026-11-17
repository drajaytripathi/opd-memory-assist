package com.vinyasvastha.opdmemory.ui.screens.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vinyasvastha.opdmemory.data.entity.ReferenceIndicationEntity
import com.vinyasvastha.opdmemory.data.model.ReferenceDiseaseCount
import com.vinyasvastha.opdmemory.data.model.ReferenceSamples
import com.vinyasvastha.opdmemory.data.model.ReferenceSelection
import com.vinyasvastha.opdmemory.ui.theme.AccentAmber
import com.vinyasvastha.opdmemory.ui.theme.AccentBlue
import com.vinyasvastha.opdmemory.ui.theme.AccentEmerald
import com.vinyasvastha.opdmemory.ui.theme.DarkBorder
import com.vinyasvastha.opdmemory.ui.theme.DarkCard
import com.vinyasvastha.opdmemory.ui.theme.TextMuted
import com.vinyasvastha.opdmemory.ui.theme.TextPrimary

private val Class2Blue = Color(0xFF60A5FA)

// Common OPD conditions shown as shortcuts, when they exist in the data
private val commonConditions = listOf(
    "hypertension", "type 2 diabetes mellitus", "asthma", "chronic obstructive pulmonary disease",
    "allergic rhinitis", "migraine", "osteoarthritis", "rheumatoid arthritis", "gout",
    "hypothyroidism", "coronary artery disease", "epilepsy syndrome", "anemia", "malaria"
)

/** Shown capitalised; the stored name is kept as it is for lookups. */
private fun display(name: String) = name.replaceFirstChar { it.uppercaseChar() }

private const val SOURCE_NOTE = "Source: PharmacotherapyDB v1.0 (2016), public domain. Class 1 = disease-modifying, " +
    "class 2 = symptomatic; this is not a first-line / second-line ranking. US data, mostly chronic conditions."

@Composable
fun ReferenceSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    isDropdownOpen: Boolean,
    suggestions: List<ReferenceSelection>,
    selection: ReferenceSelection?,
    indications: List<ReferenceIndicationEntity>,
    diseaseCounts: List<ReferenceDiseaseCount>,
    onSelect: (ReferenceSelection) -> Unit,
    onHome: () -> Unit,
    onImportToKeywords: (disease: String, drug: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        ReferenceSearchBar(query, onQueryChange, onClearQuery, isDropdownOpen, suggestions, onSelect)
        Spacer(modifier = Modifier.height(12.dp))
        if (selection == null) {
            ReferenceHome(diseaseCounts, onSelect)
        } else {
            ReferenceDetail(selection, indications, diseaseCounts, onSelect, onHome, onImportToKeywords)
        }
    }
}

@Composable
private fun ReferenceSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    isDropdownOpen: Boolean,
    suggestions: List<ReferenceSelection>,
    onSelect: (ReferenceSelection) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search a condition or a drug", color = TextMuted, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = AccentBlue, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = onClearQuery) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkCard,
                unfocusedContainerColor = DarkCard,
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
        if (isDropdownOpen) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 58.dp)
                    .heightIn(max = 300.dp),
                shape = RoundedCornerShape(12.dp),
                color = DarkCard,
                border = BorderStroke(1.dp, DarkBorder),
                shadowElevation = 8.dp
            ) {
                if (suggestions.isEmpty()) {
                    Text("Not in the reference data", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                } else {
                    LazyColumn {
                        items(suggestions) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(item) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (item.isDrug) Icons.Default.LocalPharmacy else Icons.Default.MedicalServices,
                                    contentDescription = null,
                                    tint = if (item.isDrug) AccentEmerald else AccentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(display(item.name), color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                if (!item.isDrug && ReferenceSamples.isSample(item.name)) SampleBadge()
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (item.isDrug) "drug" else "condition", color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceHome(
    diseaseCounts: List<ReferenceDiseaseCount>,
    onSelect: (ReferenceSelection) -> Unit
) {
    val real = diseaseCounts.filter { !ReferenceSamples.isSample(it.name) }
    val samples = diseaseCounts.filter { ReferenceSamples.isSample(it.name) }
    val byName = real.associateBy { it.name.lowercase() }
    val shortcuts = commonConditions.mapNotNull { byName[it] }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (shortcuts.isNotEmpty()) {
            RefBox("Common in OPD", AccentBlue, null) {
                FlowRow {
                    shortcuts.forEach { d ->
                        RefChip(display(d.name), AccentBlue) { onSelect(ReferenceSelection(d.name, isDrug = false)) }
                    }
                }
            }
        }

        RefBox("All conditions", AccentBlue, real.size) {
            if (real.isEmpty()) {
                Text("The reference data is still loading.", color = TextMuted, fontSize = 13.sp)
            }
            real.forEach { d ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(ReferenceSelection(d.name, isDrug = false)) }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(display(d.name), color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text("${d.cnt} drugs", color = TextMuted, fontSize = 12.sp)
                }
            }
        }

        if (samples.isNotEmpty()) {
            RefBox("Sample entries", AccentAmber, samples.size) {
                Text(
                    "Added by hand by the app's earlier author, not taken from PharmacotherapyDB. Check before relying on them.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow {
                    samples.forEach { d ->
                        RefChip(display(d.name), AccentAmber) { onSelect(ReferenceSelection(d.name, isDrug = false)) }
                    }
                }
            }
        }

        Text(SOURCE_NOTE, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceDetail(
    selection: ReferenceSelection,
    indications: List<ReferenceIndicationEntity>,
    diseaseCounts: List<ReferenceDiseaseCount>,
    onSelect: (ReferenceSelection) -> Unit,
    onHome: () -> Unit,
    onImportToKeywords: (disease: String, drug: String) -> Unit
) {
    val context = LocalContext.current
    val class1 = indications.filter { it.indicationClass == "CLASS_1_DM" }
    val class2 = indications.filter { it.indicationClass == "CLASS_2_SYM" }
    val isSample = !selection.isDrug && ReferenceSamples.isSample(selection.name)
    val link: (ReferenceIndicationEntity) -> Unit = { row ->
        onImportToKeywords(row.diseaseName, row.drugName)
        Toast.makeText(
            context,
            "Linked ${display(row.diseaseName)} and ${row.drugName} in My keywords",
            Toast.LENGTH_SHORT
        ).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onHome() }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Home, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("All conditions", color = TextMuted, fontSize = 12.sp)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = DarkCard),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DarkBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (selection.isDrug) "DRUG" else "CONDITION",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        display(selection.name),
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isSample) {
                        Spacer(modifier = Modifier.width(8.dp))
                        SampleBadge()
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (selection.isDrug) "Used for ${indications.size} conditions" else "${indications.size} drugs",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
        }

        if (isSample) {
            val real = ReferenceSamples.realCounterpart[selection.name]
            val realCount = diseaseCounts.firstOrNull { it.name == real }?.cnt
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AccentAmber.copy(alpha = 0.10f)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Sample entry, added by hand by the app's earlier author. It is not from PharmacotherapyDB; check before relying on it.",
                        color = AccentAmber,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    if (real != null && realCount != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "See ${display(real)} from PharmacotherapyDB ($realCount drugs) ›",
                            color = AccentAmber,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelect(ReferenceSelection(real, isDrug = false)) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        ClassBox(
            title = if (selection.isDrug) "Class 1 for · Disease-modifying" else "Class 1 · Disease-modifying",
            hint = "Treats the condition itself or slows it",
            color = AccentEmerald,
            rows = class1,
            isDrugView = selection.isDrug,
            onOpen = onSelect,
            onLink = link
        )
        ClassBox(
            title = if (selection.isDrug) "Class 2 for · Symptomatic" else "Class 2 · Symptomatic",
            hint = "Relieves symptoms",
            color = Class2Blue,
            rows = class2,
            isDrugView = selection.isDrug,
            onOpen = onSelect,
            onLink = link
        )

        Text(
            "Tap a name to open it. Tap Link to add the pair to My keywords.",
            color = TextMuted,
            fontSize = 11.sp
        )
        Text(SOURCE_NOTE, color = TextMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

/** In a condition's view the chips are drugs; in a drug's view they are conditions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassBox(
    title: String,
    hint: String,
    color: Color,
    rows: List<ReferenceIndicationEntity>,
    isDrugView: Boolean,
    onOpen: (ReferenceSelection) -> Unit,
    onLink: (ReferenceIndicationEntity) -> Unit
) {
    RefBox(title, color, rows.size) {
        Text(hint, color = TextMuted, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(8.dp))
        if (rows.isEmpty()) {
            Text("None listed.", color = TextMuted, fontSize = 13.sp)
        } else {
            FlowRow {
                rows.forEach { row ->
                    val name = if (isDrugView) row.diseaseName else row.drugName
                    LinkableChip(
                        title = display(name),
                        color = color,
                        isSample = ReferenceSamples.isSample(row.diseaseName),
                        onOpen = { onOpen(ReferenceSelection(name, isDrug = !isDrugView)) },
                        onLink = { onLink(row) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RefBox(title: String, color: Color, count: Int?, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (count != null) Text(count.toString(), color = TextMuted, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun RefChip(title: String, color: Color, onClick: () -> Unit) {
    Text(
        text = title,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    )
}

@Composable
private fun LinkableChip(
    title: String,
    color: Color,
    isSample: Boolean,
    onOpen: () -> Unit,
    onLink: () -> Unit
) {
    Row(
        modifier = Modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clickable { onOpen() }
                .padding(start = 11.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (isSample) {
                Spacer(modifier = Modifier.width(5.dp))
                SampleBadge()
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
                .background(color.copy(alpha = 0.22f))
                .clickable { onLink() }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = "Link to My keywords", tint = color, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text("Link", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SampleBadge() {
    Text(
        text = "Sample",
        color = AccentAmber,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, AccentAmber.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
}

