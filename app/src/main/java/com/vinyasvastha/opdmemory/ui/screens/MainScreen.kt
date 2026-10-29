package com.vinyasvastha.opdmemory.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.filled.FormatListBulleted
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.ui.screens.components.DirectConnectionsBox
import com.vinyasvastha.opdmemory.ui.screens.components.GlobalTagsBar
import com.vinyasvastha.opdmemory.ui.screens.components.IndirectClustersBox
import com.vinyasvastha.opdmemory.ui.screens.components.ReferenceSection
import com.vinyasvastha.opdmemory.ui.screens.dialogs.AboutDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.AccentRed
import com.vinyasvastha.opdmemory.ui.screens.dialogs.AllKeywordsDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.BackupDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.CreateTagDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.LinkKeywordDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.PhotoCaptureDialog
import com.vinyasvastha.opdmemory.ui.screens.dialogs.PhotoViewerDialog
import com.vinyasvastha.opdmemory.ui.theme.AccentAmber
import com.vinyasvastha.opdmemory.ui.theme.AccentBlue
import com.vinyasvastha.opdmemory.ui.theme.AccentEmerald
import com.vinyasvastha.opdmemory.ui.theme.DarkBackground
import com.vinyasvastha.opdmemory.ui.theme.DarkBorder
import com.vinyasvastha.opdmemory.ui.theme.DarkCard
import com.vinyasvastha.opdmemory.ui.theme.TextMuted
import com.vinyasvastha.opdmemory.ui.theme.TextPrimary
import com.vinyasvastha.opdmemory.ui.viewmodel.MainTab
import com.vinyasvastha.opdmemory.ui.viewmodel.OPDViewModel

@Composable
fun MainScreen(viewModel: OPDViewModel) {
    val currentTab by viewModel.currentTab.collectAsState()
    val showAboutDialog by viewModel.showAboutDialog.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isDropdownOpen by viewModel.isSearchDropdownOpen.collectAsState()
    val focusedKeyword by viewModel.focusedKeyword.collectAsState()
    val suggestions by viewModel.autocompleteSuggestions.collectAsState()
    val directList by viewModel.directConnections.collectAsState()
    val indirectClusters by viewModel.indirectClusters.collectAsState()

    val showLinkDialog by viewModel.showLinkDialog.collectAsState()
    val showPhotoDialog by viewModel.showPhotoDialog.collectAsState()
    val showBackupDialog by viewModel.showBackupDialog.collectAsState()
    val showAllKeywordsDialog by viewModel.showAllKeywordsDialog.collectAsState()
    val allKeywordsList by viewModel.allKeywords.collectAsState()
    val selectedGlobalTag by viewModel.selectedGlobalTag.collectAsState()
    val globalTagsList by viewModel.globalTags.collectAsState()
    val showCreateTagDialog by viewModel.showCreateTagDialog.collectAsState()
    val photoViewerKeyword by viewModel.photoViewerKeyword.collectAsState()
    val isBackupLoading by viewModel.isBackupLoading.collectAsState()
    val backupMessage by viewModel.backupMessage.collectAsState()

    // Reference DB states
    val referenceQuery by viewModel.referenceQuery.collectAsState()
    val isReferenceDropdownOpen by viewModel.isReferenceDropdownOpen.collectAsState()
    val selectedReferenceDisease by viewModel.selectedReferenceDisease.collectAsState()
    val referenceSuggestions by viewModel.referenceSuggestions.collectAsState()
    val referenceIndications by viewModel.referenceIndications.collectAsState()

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            Column(
                modifier = Modifier
                    .background(DarkCard)
                    .statusBarsPadding()
            ) {
                TopAppBar(
                    onAllKeywordsClick = { viewModel.showAllKeywordsDialog.value = true },
                    onPhotoClick = { viewModel.showPhotoDialog.value = true },
                    onSyncClick = { viewModel.showBackupDialog.value = true },
                    onAboutClick = { viewModel.showAboutDialog.value = true },
                    onLinkClick = { viewModel.showLinkDialog.value = true }
                )
                SegmentedModeSwitch(
                    currentTab = currentTab,
                    onTabSelected = { viewModel.setMainTab(it) }
                )
                if (currentTab == MainTab.MY_KEYWORDS) {
                    GlobalTagsBar(
                        tags = globalTagsList,
                        selectedTag = selectedGlobalTag,
                        onSelectTag = { tag -> viewModel.selectGlobalTag(tag) },
                        onAddTagClick = { viewModel.showCreateTagDialog.value = true }
                    )
                }
            }
        },
        bottomBar = {
            BottomStatusBar()
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (currentTab == MainTab.MY_KEYWORDS) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(60.dp)) // Space for floating search bar

                    // Focus Keyword Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "FOCUS:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentBlue.copy(alpha = 0.2f))
                                    .border(1.dp, AccentBlue.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = focusedKeyword?.title ?: "Select a keyword",
                                    color = Color(0xFF60A5FA),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val totalIndirect = indirectClusters.values.sumOf { it.size }
                        Text(
                            text = "${directList.size} Direct · $totalIndirect Indirect",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Box 1: Direct Connections
                    DirectConnectionsBox(
                        focusedKeyword = focusedKeyword,
                        directList = directList,
                        onKeywordClick = { selected -> viewModel.selectKeyword(selected) },
                        onPhotoClick = { selected -> viewModel.photoViewerKeyword.value = selected },
                        onAddLinkClick = { viewModel.showLinkDialog.value = true }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Box 2: Indirect Connections (Clusters)
                    IndirectClustersBox(
                        clusters = indirectClusters,
                        onKeywordClick = { selected -> viewModel.selectKeyword(selected) },
                        onPhotoClick = { selected -> viewModel.photoViewerKeyword.value = selected }
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Google-Style Search Bar with Autocomplete Dropdown (Floats above content)
                SearchBarSection(
                    query = searchQuery,
                    selectedTag = selectedGlobalTag,
                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                    onClear = { viewModel.clearSearch() },
                    isDropdownOpen = isDropdownOpen,
                    suggestions = suggestions,
                    onSelectSuggestion = { selected -> viewModel.selectKeyword(selected) },
                    onAddNewKeyword = { name ->
                        viewModel.selectKeyword(KeywordEntity(title = name))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .zIndex(10f)
                )
            } else {
                // Reference DB Mode
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    ReferenceSection(
                        query = referenceQuery,
                        onQueryChange = { viewModel.onReferenceQueryChanged(it) },
                        onClearQuery = { viewModel.onReferenceQueryChanged("") },
                        isDropdownOpen = isReferenceDropdownOpen,
                        suggestions = referenceSuggestions,
                        onSelectSuggestion = { viewModel.selectReferenceDisease(it) },
                        selectedDisease = selectedReferenceDisease,
                        indications = referenceIndications,
                        onImportToKeywords = { disease, drug ->
                            viewModel.importReferenceIndicationToKeywords(disease, drug)
                        }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Dialogs
    if (showLinkDialog) {
        LinkKeywordDialog(
            initialKeywordA = focusedKeyword?.title ?: "",
            onDismiss = { viewModel.showLinkDialog.value = false },
            onSaveLink = { a, b -> viewModel.linkKeywords(a, b) }
        )
    }

    if (showPhotoDialog) {
        PhotoCaptureDialog(
            initialKeyword = focusedKeyword?.title ?: "",
            onGetTempCameraUri = { viewModel.getTempCameraUri() },
            onDismiss = { viewModel.showPhotoDialog.value = false },
            onSavePhoto = { title, uri -> viewModel.createAndLinkPhoto(title, uri) }
        )
    }

    if (photoViewerKeyword != null) {
        PhotoViewerDialog(
            keyword = photoViewerKeyword!!,
            onDismiss = { viewModel.photoViewerKeyword.value = null }
        )
    }

    if (showBackupDialog) {
        BackupDialog(
            isLoading = isBackupLoading,
            statusMessage = backupMessage,
            onLocalBackup = { viewModel.performLocalBackup() },
            onLocalRestore = { uri -> viewModel.performLocalRestore(uri) },
            onGoogleDriveBackup = { token -> viewModel.performGoogleDriveBackup(token) },
            onDismiss = {
                viewModel.showBackupDialog.value = false
                viewModel.backupMessage.value = null
            }
        )
    }

    if (showAllKeywordsDialog) {
        AllKeywordsDialog(
            keywordsList = allKeywordsList,
            onSelectKeyword = { selected ->
                viewModel.selectKeyword(selected)
                viewModel.showAllKeywordsDialog.value = false
            },
            onDeleteKeyword = { id -> viewModel.deleteKeyword(id) },
            onDismiss = { viewModel.showAllKeywordsDialog.value = false }
        )
    }

    if (showCreateTagDialog) {
        CreateTagDialog(
            onDismiss = { viewModel.showCreateTagDialog.value = false },
            onSaveTag = { name -> viewModel.createGlobalTag(name) }
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { viewModel.showAboutDialog.value = false }
        )
    }
}

@Composable
private fun TopAppBar(
    onAllKeywordsClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onSyncClick: () -> Unit,
    onAboutClick: () -> Unit,
    onLinkClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkCard)
            .border(1.dp, DarkBorder)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(end = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AccentEmerald),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Rx",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "OPD Drugs",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
                maxLines = 1
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // List All Keywords (Tugged up in Red)
            Button(
                onClick = onAllKeywordsClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FormatListBulleted,
                    contentDescription = "List All",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("All", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            // Camera / Photo Action
            Button(
                onClick = onPhotoClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentAmber.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Photo", color = AccentAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            // Sync / Backup Action
            Button(
                onClick = onSyncClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = AccentEmerald,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Sync", color = AccentEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }

            // About & Foundation Information
            Button(
                onClick = onAboutClick,
                colors = ButtonDefaults.buttonColors(containerColor = DarkBorder.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "About",
                    tint = TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }

            // + Link Action
            Button(
                onClick = onLinkClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Link", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SegmentedModeSwitch(
    currentTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkBackground)
            .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val isMySelected = currentTab == MainTab.MY_KEYWORDS
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isMySelected) AccentBlue.copy(alpha = 0.25f) else Color.Transparent)
                .border(
                    if (isMySelected) 1.dp else 0.dp,
                    if (isMySelected) AccentBlue.copy(alpha = 0.6f) else Color.Transparent,
                    RoundedCornerShape(9.dp)
                )
                .clickable { onTabSelected(MainTab.MY_KEYWORDS) }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "My keywords",
                color = if (isMySelected) TextPrimary else TextMuted,
                fontSize = 13.sp,
                fontWeight = if (isMySelected) FontWeight.Bold else FontWeight.Medium
            )
        }

        val isRefSelected = currentTab == MainTab.REFERENCE_DB
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(if (isRefSelected) AccentBlue.copy(alpha = 0.25f) else Color.Transparent)
                .border(
                    if (isRefSelected) 1.dp else 0.dp,
                    if (isRefSelected) AccentBlue.copy(alpha = 0.6f) else Color.Transparent,
                    RoundedCornerShape(9.dp)
                )
                .clickable { onTabSelected(MainTab.REFERENCE_DB) }
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Reference DB",
                color = if (isRefSelected) TextPrimary else TextMuted,
                fontSize = 13.sp,
                fontWeight = if (isRefSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SearchBarSection(
    query: String,
    selectedTag: GlobalTagEntity?,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    isDropdownOpen: Boolean,
    suggestions: List<KeywordEntity>,
    onSelectSuggestion: (KeywordEntity) -> Unit,
    onAddNewKeyword: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val placeholderText = if (selectedTag != null) {
        "Search inside ${selectedTag.name}..."
    } else {
        "Search disease, drug, sign, symptom..."
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(placeholderText, color = TextMuted, fontSize = 13.sp) },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted, modifier = Modifier.size(18.dp))
            },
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

        // Dropdown Suggestions
        if (isDropdownOpen) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                if (suggestions.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No match for \"$query\"",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "+ Add to Memory",
                            color = AccentBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onAddNewKeyword(query) }
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                        items(suggestions) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectSuggestion(item) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.title,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                if (!item.imagePath.isNullOrBlank()) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Has Photo",
                                        tint = AccentAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomStatusBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkCard)
            .border(1.dp, DarkBorder)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "💡 Tap any chip to jump to its connections",
            color = TextMuted,
            fontSize = 11.sp
        )
        Text(
            text = "Local DB (Offline)",
            color = AccentEmerald,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
