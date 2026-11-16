package com.vinyasvastha.opdmemory.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.ui.screens.dialogs.AccentRed
import com.vinyasvastha.opdmemory.ui.screens.dialogs.CreateTagDialog
import com.vinyasvastha.opdmemory.ui.theme.AccentAmber
import com.vinyasvastha.opdmemory.ui.theme.AccentBlue
import com.vinyasvastha.opdmemory.ui.theme.AccentEmerald
import com.vinyasvastha.opdmemory.ui.theme.DarkBackground
import com.vinyasvastha.opdmemory.ui.theme.DarkBorder
import com.vinyasvastha.opdmemory.ui.theme.DarkCard
import com.vinyasvastha.opdmemory.ui.theme.TextMuted
import com.vinyasvastha.opdmemory.ui.theme.TextPrimary
import com.vinyasvastha.opdmemory.ui.theme.TextSecondary
import com.vinyasvastha.opdmemory.ui.viewmodel.EntryDraft
import com.vinyasvastha.opdmemory.ui.viewmodel.OPDViewModel
import kotlinx.coroutines.delay
import java.io.File

/**
 * The only place entries are created or changed: title, description, links, tags and photo.
 * Opened by "New entry" (empty [draft]) or by the pencil on a keyword ([draft] has an id).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateEntryScreen(
    draft: EntryDraft,
    allTags: List<GlobalTagEntity>,
    isSaving: Boolean,
    viewModel: OPDViewModel
) {
    val isEdit = draft.id != null
    var title by rememberSaveable { mutableStateOf(draft.title) }
    var description by rememberSaveable { mutableStateOf(draft.description) }
    var links by rememberSaveable { mutableStateOf(draft.links) }
    var linkInput by rememberSaveable { mutableStateOf("") }
    var tagIds by rememberSaveable { mutableStateOf(draft.tagIds) }
    var newPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }
    var cameraTemp by rememberSaveable { mutableStateOf<Uri?>(null) }

    var existing by remember { mutableStateOf<KeywordEntity?>(null) }
    var linkSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var showTagDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) newPhoto = cameraTemp
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) newPhoto = uri
    }

    fun addLinks(text: String) {
        val known = links.map { it.lowercase() }.toMutableSet()
        val added = text.split(',').map { it.trim() }.filter {
            it.isNotEmpty() && !it.equals(title.trim(), ignoreCase = true) && known.add(it.lowercase())
        }
        links = links + added
    }

    val isDirty = title != draft.title || description != draft.description || links != draft.links ||
        tagIds != draft.tagIds || newPhoto != null || linkInput.isNotBlank()

    fun close() {
        if (isDirty) confirmDiscard = true else viewModel.closeEditor()
    }

    fun save() {
        if (title.isBlank()) {
            titleError = "Enter a title"
            return
        }
        if (linkInput.isNotBlank()) {
            addLinks(linkInput)
            linkInput = ""
        }
        viewModel.saveEntry(draft.id, title, description, links, tagIds, newPhoto) {
            titleError = "An entry with this title already exists"
        }
    }

    BackHandler { close() }

    // Warn about a duplicate title while typing, before the user fills in the rest
    LaunchedEffect(title) {
        delay(250)
        existing = viewModel.findEntryByTitle(title.trim())?.takeIf { it.id != draft.id }
    }
    // Suggest existing keywords for the name being typed after the last comma
    LaunchedEffect(linkInput, links) {
        val part = linkInput.substringAfterLast(',').trim()
        linkSuggestions = viewModel.suggestTitles(part)
            .filter { s -> !s.equals(title.trim(), ignoreCase = true) && links.none { it.equals(s, ignoreCase = true) } }
            .take(6)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkCard)
                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { close() }) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary)
            }
            Text(
                text = if (isEdit) "Edit entry" else "Create new entry",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { save() },
                enabled = !isSaving && existing == null,
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald, disabledContainerColor = DarkBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (isSaving) "Saving…" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Title
            FieldLabel("TITLE")
            val titleFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) { if (!isEdit) titleFocus.requestFocus() }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleError = null },
                placeholder = { Text("Disease, drug, brand, sign, symptom or advice", color = TextMuted, fontSize = 14.sp) },
                singleLine = true,
                isError = titleError != null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp),
                colors = entryFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocus)
            )
            titleError?.let { Text(it, color = AccentRed, fontSize = 12.sp) }

            val duplicate = existing
            if (duplicate != null) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AccentAmber.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "\"${duplicate.title}\" already exists.",
                            color = AccentAmber,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.openEditEntry(duplicate) }) {
                            Text("Edit that entry", color = AccentAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Description opens as soon as a title is being typed
            AnimatedVisibility(visible = isEdit || title.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FieldLabel("DESCRIPTION")
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text("Dose, when to use, cautions, anything to remember", color = TextMuted, fontSize = 14.sp) },
                        minLines = 3,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(12.dp),
                        colors = entryFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Links
            Spacer(modifier = Modifier.height(6.dp))
            FieldLabel("LINK TO")
            if (links.isNotEmpty()) {
                FlowRow {
                    links.forEach { name ->
                        RemovableChip(name) { links = links - name }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    placeholder = { Text("Keywords, separated by commas", color = TextMuted, fontSize = 14.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addLinks(linkInput); linkInput = "" }),
                    shape = RoundedCornerShape(12.dp),
                    colors = entryFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { addLinks(linkInput); linkInput = "" },
                    border = BorderStroke(1.dp, AccentEmerald),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Add", color = AccentEmerald, fontWeight = FontWeight.Bold)
                }
            }
            if (linkSuggestions.isNotEmpty()) {
                FlowRow {
                    linkSuggestions.forEach { name ->
                        SelectChip(name, selected = false, color = TextSecondary) {
                            addLinks(name)
                            // keep whatever was typed before the last comma
                            linkInput = linkInput.substringBeforeLast(',', "").let { if (it.isBlank()) "" else "$it, " }
                        }
                    }
                }
            }
            Text("New names are created as entries when you save.", color = TextMuted, fontSize = 11.sp)

            // Tags
            Spacer(modifier = Modifier.height(6.dp))
            FieldLabel("TAGS")
            FlowRow {
                allTags.forEach { tag ->
                    val on = tag.id in tagIds
                    SelectChip(tag.name, selected = on, color = AccentBlue) {
                        tagIds = if (on) tagIds - tag.id else tagIds + tag.id
                    }
                }
                SelectChip("+ Tag", selected = false, color = TextMuted) { showTagDialog = true }
            }

            // Photo
            Spacer(modifier = Modifier.height(6.dp))
            FieldLabel("PHOTO")
            Row(verticalAlignment = Alignment.CenterVertically) {
                val shown: Any? = newPhoto ?: draft.imagePath?.takeIf { it.isNotBlank() }?.let { File(it) }
                if (shown != null) {
                    AsyncImage(
                        model = shown,
                        contentDescription = "Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, AccentAmber.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                OutlinedButton(
                    onClick = {
                        val (uri, _) = viewModel.getTempCameraUri()
                        cameraTemp = uri
                        cameraLauncher.launch(uri)
                    },
                    border = BorderStroke(1.dp, AccentAmber),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Camera", color = AccentAmber)
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, AccentAmber),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Gallery", color = AccentAmber)
                }
            }

            if (isEdit) {
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    border = BorderStroke(1.dp, AccentRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = AccentRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete entry", color = AccentRed)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTagDialog) {
        CreateTagDialog(
            onDismiss = { showTagDialog = false },
            onSaveTag = { name ->
                viewModel.createTagInEditor(name) { id -> tagIds = tagIds + id }
                showTagDialog = false
            }
        )
    }
    if (confirmDiscard) {
        ConfirmDialog(
            title = "Discard changes?",
            text = "What you typed here will not be saved.",
            confirmLabel = "Discard",
            onConfirm = { confirmDiscard = false; viewModel.closeEditor() },
            onDismiss = { confirmDiscard = false }
        )
    }
    if (confirmDelete && draft.id != null) {
        ConfirmDialog(
            title = "Delete \"${draft.title}\"?",
            text = "The entry, its description and all its links are removed. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = { confirmDelete = false; viewModel.deleteEntry(draft.id) },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
}

@Composable
private fun entryFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = DarkCard,
    unfocusedContainerColor = DarkCard,
    errorContainerColor = DarkCard,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    errorTextColor = TextPrimary,
    focusedBorderColor = AccentBlue,
    unfocusedBorderColor = DarkBorder,
    errorBorderColor = AccentRed,
    cursorColor = AccentBlue
)

@Composable
private fun RemovableChip(title: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AccentEmerald.copy(alpha = 0.10f))
            .border(1.dp, AccentEmerald.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(start = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AccentEmerald, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Remove link to $title",
            tint = AccentEmerald,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { onRemove() }
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .size(14.dp)
        )
    }
}

@Composable
private fun SelectChip(title: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) color else Color.Transparent)
            .border(1.dp, if (selected) color else DarkBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (title == "+ Tag") {
            Icon(Icons.Default.Add, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Tag", color = color, fontSize = 13.sp)
        } else {
            Text(title, color = if (selected) Color.White else color, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCard,
        title = { Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = { Text(text, color = TextSecondary, fontSize = 14.sp) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = AccentRed, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextMuted) } }
    )
}
