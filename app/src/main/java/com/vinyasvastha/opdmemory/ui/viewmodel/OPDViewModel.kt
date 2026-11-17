package com.vinyasvastha.opdmemory.ui.viewmodel

import com.vinyasvastha.opdmemory.data.model.ReferenceSelection
import com.vinyasvastha.opdmemory.data.model.ReferenceDiseaseCount
import kotlinx.coroutines.flow.distinctUntilChanged
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.ReferenceIndicationEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import com.vinyasvastha.opdmemory.data.repository.KeywordRepository
import com.vinyasvastha.opdmemory.service.BackupManager
import com.vinyasvastha.opdmemory.service.BackupResult
import com.vinyasvastha.opdmemory.service.ImageStorageManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the Create / Edit entry screen starts from. [id] is null for a new entry. */
data class EntryDraft(
    val id: Long? = null,
    val title: String = "",
    val description: String = "",
    val links: List<String> = emptyList(),
    val tagIds: Set<Long> = emptySet(),
    val imagePath: String? = null
)

enum class MainTab {
    MY_KEYWORDS,
    REFERENCE_DB
}

@OptIn(ExperimentalCoroutinesApi::class)
class OPDViewModel(
    private val repository: KeywordRepository,
    private val imageStorageManager: ImageStorageManager,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchDropdownOpen = MutableStateFlow(false)
    val isSearchDropdownOpen: StateFlow<Boolean> = _isSearchDropdownOpen.asStateFlow()

    // null = home screen (Pinned / Recent / all keywords)
    private val _focusedKeyword = MutableStateFlow<KeywordEntity?>(null)
    val focusedKeyword: StateFlow<KeywordEntity?> = _focusedKeyword.asStateFlow()

    // Keywords opened one after another, oldest first; the last one is the focused keyword
    private val _trail = MutableStateFlow<List<KeywordEntity>>(emptyList())
    val trail: StateFlow<List<KeywordEntity>> = _trail.asStateFlow()

    val pinnedKeywords: StateFlow<List<KeywordEntity>> = repository.getPinnedKeywords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentKeywords: StateFlow<List<KeywordEntity>> = repository.getRecentKeywords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val focusedTags: StateFlow<List<GlobalTagEntity>> = _focusedKeyword
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getTagsForKeyword(id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Create / Edit entry screen: non-null while it is open
    val editorDraft = MutableStateFlow<EntryDraft?>(null)
    val isSavingEntry = MutableStateFlow(false)

    // Global Specialization Tags
    private val _selectedGlobalTag = MutableStateFlow<GlobalTagEntity?>(null)
    val selectedGlobalTag: StateFlow<GlobalTagEntity?> = _selectedGlobalTag.asStateFlow()

    val globalTags: StateFlow<List<GlobalTagEntity>> = repository.getAllGlobalTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Autocomplete suggestions scoped by selected tag
    @OptIn(ExperimentalCoroutinesApi::class)
    val autocompleteSuggestions: StateFlow<List<KeywordEntity>> = combine(_searchQuery, _selectedGlobalTag) { query, tag ->
        Pair(query, tag)
    }.flatMapLatest { (query, tag) ->
        if (query.isBlank()) {
            if (tag != null) repository.getKeywordsInTag(tag.id) else flowOf(emptyList())
        } else {
            if (tag != null) {
                repository.searchKeywordsInTag(tag.id, query)
            } else {
                repository.searchKeywords(query)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Box 1: Direct Connections for the focused keyword
    @OptIn(ExperimentalCoroutinesApi::class)
    val directConnections: StateFlow<List<KeywordEntity>> = _focusedKeyword
        .flatMapLatest { focused ->
            if (focused == null) {
                flowOf(emptyList())
            } else {
                repository.getDirectLinkedKeywords(focused.id)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 2-hop rows for the focused keyword; the screen splits them into Shared links and Indirect groups
    @OptIn(ExperimentalCoroutinesApi::class)
    val indirectLinks: StateFlow<List<IndirectConnection>> = _focusedKeyword
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getIndirectClusters(id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All keywords list for directory view, filtered by tag if selected
    @OptIn(ExperimentalCoroutinesApi::class)
    val allKeywords: StateFlow<List<KeywordEntity>> = _selectedGlobalTag
        .flatMapLatest { tag ->
            if (tag != null) {
                repository.getKeywordsInTag(tag.id)
            } else {
                repository.getAllKeywords()
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dialog & UI Visibility states
    val currentTab = MutableStateFlow(MainTab.MY_KEYWORDS)
    val showAboutDialog = MutableStateFlow(false)
    val showBackupDialog = MutableStateFlow(false)
    val showAllKeywordsDialog = MutableStateFlow(false)
    val showCreateTagDialog = MutableStateFlow(false)
    val photoViewerKeyword = MutableStateFlow<KeywordEntity?>(null)
    val backupMessage = MutableStateFlow<String?>(null)
    val isBackupLoading = MutableStateFlow(false)

    // Reference Database State (PharmacotherapyDB)
    private val _referenceQuery = MutableStateFlow("")
    val referenceQuery: StateFlow<String> = _referenceQuery.asStateFlow()

    private val _isReferenceDropdownOpen = MutableStateFlow(false)
    val isReferenceDropdownOpen: StateFlow<Boolean> = _isReferenceDropdownOpen.asStateFlow()

    // null = the reference home: shortcuts and every condition A-Z
    private val _referenceSelection = MutableStateFlow<ReferenceSelection?>(null)
    val referenceSelection: StateFlow<ReferenceSelection?> = _referenceSelection.asStateFlow()

    // Earlier selections, for the phone Back button
    private val referenceBackStack = ArrayDeque<ReferenceSelection>()

    private val _referenceSuggestions = MutableStateFlow<List<ReferenceSelection>>(emptyList())
    val referenceSuggestions: StateFlow<List<ReferenceSelection>> = _referenceSuggestions.asStateFlow()

    val referenceIndications: StateFlow<List<ReferenceIndicationEntity>> = _referenceSelection
        .flatMapLatest { sel ->
            when {
                sel == null -> flowOf(emptyList())
                sel.isDrug -> repository.getIndicationsForDrug(sel.name)
                else -> repository.getIndicationsForDisease(sel.name)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val referenceDiseaseCounts: StateFlow<List<ReferenceDiseaseCount>> = repository.getReferenceDiseaseCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setMainTab(tab: MainTab) {
        currentTab.value = tab
    }

    /** Suggests both conditions and drugs; names starting with the typed text come first. */
    fun onReferenceQueryChanged(query: String) {
        _referenceQuery.value = query
        _isReferenceDropdownOpen.value = query.isNotBlank()
        viewModelScope.launch {
            if (query.isBlank()) {
                _referenceSuggestions.value = emptyList()
                return@launch
            }
            val q = query.trim()
            val diseases = repository.getMatchingReferenceDiseases(q).map { ReferenceSelection(it, isDrug = false) }
            val drugs = repository.getMatchingReferenceDrugs(q).map { ReferenceSelection(it, isDrug = true) }
            if (_referenceQuery.value != query) return@launch
            _referenceSuggestions.value = (diseases + drugs)
                .sortedWith(compareBy({ !it.name.startsWith(q, ignoreCase = true) }, { it.name.lowercase() }))
                .take(20)
        }
    }

    fun selectReference(selection: ReferenceSelection) {
        _referenceSelection.value?.let { if (it != selection) referenceBackStack.addLast(it) }
        _referenceSelection.value = selection
        _referenceQuery.value = ""
        _isReferenceDropdownOpen.value = false
    }

    fun referenceHome() {
        referenceBackStack.clear()
        _referenceSelection.value = null
        _referenceQuery.value = ""
        _isReferenceDropdownOpen.value = false
    }

    /** Phone Back button inside the Reference DB tab. Returns false when already on its home. */
    fun onReferenceBack(): Boolean {
        when {
            _isReferenceDropdownOpen.value -> onReferenceQueryChanged("")
            referenceBackStack.isNotEmpty() -> _referenceSelection.value = referenceBackStack.removeLast()
            _referenceSelection.value != null -> referenceHome()
            else -> return false
        }
        return true
    }

    fun closeReferenceDropdown() {
        _isReferenceDropdownOpen.value = false
    }

    fun importReferenceIndicationToKeywords(diseaseName: String, drugName: String) {
        viewModelScope.launch {
            repository.linkKeywords(diseaseName, drugName)
            backupMessage.value = "Linked '$drugName' to '$diseaseName' in My Keywords"
        }
    }

    init {
        // Keep the focused keyword fresh when it is pinned, edited or deleted elsewhere
        viewModelScope.launch {
            _focusedKeyword
                .map { it?.id }
                .distinctUntilChanged()
                .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeKeyword(id).map { id to it } }
                .collect { pair ->
                    if (pair == null) return@collect
                    val (id, fresh) = pair
                    if (_focusedKeyword.value?.id != id) return@collect
                    if (fresh == null) goHome() else _focusedKeyword.value = fresh
                }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        _isSearchDropdownOpen.value = newQuery.isNotBlank()
    }

    fun selectKeyword(keyword: KeywordEntity) {
        _searchQuery.value = ""
        _isSearchDropdownOpen.value = false
        _focusedKeyword.value = keyword
        val at = _trail.value.indexOfFirst { it.id == keyword.id }
        _trail.value = if (at >= 0) _trail.value.take(at + 1) else _trail.value + keyword
        viewModelScope.launch { repository.markOpened(keyword.id) }
    }

    fun selectKeywordById(id: Long) {
        viewModelScope.launch {
            repository.getKeywordById(id)?.let { selectKeyword(it) }
        }
    }

    fun goHome() {
        _focusedKeyword.value = null
        _trail.value = emptyList()
        _searchQuery.value = ""
        _isSearchDropdownOpen.value = false
    }

    /** Phone Back button. Returns false when there is nothing left to step back from. */
    fun onBack(): Boolean {
        when {
            editorDraft.value != null -> editorDraft.value = null
            _isSearchDropdownOpen.value -> clearSearch()
            _trail.value.size > 1 -> {
                val shorter = _trail.value.dropLast(1)
                _trail.value = shorter
                _focusedKeyword.value = shorter.last()
            }
            _focusedKeyword.value != null -> goHome()
            else -> return false
        }
        return true
    }

    fun togglePinned() {
        val current = _focusedKeyword.value ?: return
        viewModelScope.launch { repository.setPinned(current.id, !current.pinned) }
    }

    // ---- Create / Edit entry screen ----

    fun openCreateEntry() {
        editorDraft.value = EntryDraft(tagIds = setOfNotNull(_selectedGlobalTag.value?.id))
    }

    fun openEditEntry(keyword: KeywordEntity) {
        viewModelScope.launch {
            val fresh = repository.getKeywordById(keyword.id) ?: return@launch
            editorDraft.value = EntryDraft(
                id = fresh.id,
                title = fresh.title,
                description = fresh.notes.orEmpty(),
                links = repository.getDirectLinkedKeywordsSnapshot(fresh.id).map { it.title },
                tagIds = repository.getTagsForKeywordSnapshot(fresh.id).map { it.id }.toSet(),
                imagePath = fresh.imagePath
            )
        }
    }

    fun closeEditor() {
        editorDraft.value = null
    }

    suspend fun findEntryByTitle(title: String): KeywordEntity? =
        if (title.isBlank()) null else repository.getKeywordByTitle(title)

    suspend fun suggestTitles(query: String): List<String> =
        if (query.isBlank()) emptyList()
        else repository.searchKeywords(query).firstOrNull().orEmpty().map { it.title }

    /** Saves the entry, then closes the editor and shows the entry in the viewer. */
    fun saveEntry(
        id: Long?,
        title: String,
        description: String,
        links: List<String>,
        tagIds: Set<Long>,
        newPhoto: Uri?,
        onDuplicateTitle: () -> Unit
    ) {
        if (title.isBlank() || isSavingEntry.value) return
        viewModelScope.launch {
            isSavingEntry.value = true
            try {
                val clash = repository.getKeywordByTitle(title)
                if (clash != null && clash.id != id) {
                    onDuplicateTitle()
                    return@launch
                }
                val imagePath = newPhoto?.let { imageStorageManager.saveAndCompressImage(it) }
                val savedId = repository.saveEntry(id, title, description, links, tagIds, imagePath)
                val saved = if (savedId > 0) repository.getKeywordById(savedId) else null
                if (saved == null) {
                    onDuplicateTitle()
                    return@launch
                }
                editorDraft.value = null
                currentTab.value = MainTab.MY_KEYWORDS
                _trail.value = emptyList()
                selectKeyword(saved)
            } finally {
                isSavingEntry.value = false
            }
        }
    }

    fun createTagInEditor(name: String, onCreated: (Long) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val tagId = repository.createGlobalTag(name)
            if (tagId > 0) onCreated(tagId)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            editorDraft.value = null
            repository.deleteKeyword(id)
            if (_focusedKeyword.value?.id == id) goHome()
            else _trail.value = _trail.value.filter { it.id != id }
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _isSearchDropdownOpen.value = false
    }

    fun selectGlobalTag(tag: GlobalTagEntity?) {
        _selectedGlobalTag.value = tag
        goHome()
    }

    fun createGlobalTag(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                val tagId = repository.createGlobalTag(name)
                val newTag = GlobalTagEntity(id = tagId, name = name.trim())
                _selectedGlobalTag.value = newTag
                showCreateTagDialog.value = false
            }
        }
    }

    fun closeDropdown() {
        _isSearchDropdownOpen.value = false
    }

    fun deleteKeyword(id: Long) {
        viewModelScope.launch {
            repository.deleteKeyword(id)
            if (_focusedKeyword.value?.id == id) goHome()
            else _trail.value = _trail.value.filter { it.id != id }
        }
    }

    fun getTempCameraUri(): Pair<Uri, java.io.File> {
        return imageStorageManager.createTempCameraUri()
    }

    fun performLocalBackup() {
        viewModelScope.launch {
            isBackupLoading.value = true
            when (val res = backupManager.exportToLocalFile()) {
                is BackupResult.Success -> {
                    backupMessage.value = "Saved to: ${res.message}"
                }
                is BackupResult.Error -> {
                    backupMessage.value = "Error: ${res.error}"
                }
            }
            isBackupLoading.value = false
        }
    }

    fun performLocalRestore(uri: Uri) {
        viewModelScope.launch {
            isBackupLoading.value = true
            when (val res = backupManager.importFromLocalUri(uri)) {
                is BackupResult.Success -> {
                    backupMessage.value = res.message
                    goHome()
                }
                is BackupResult.Error -> {
                    backupMessage.value = "Error: ${res.error}"
                }
            }
            isBackupLoading.value = false
        }
    }

    fun performGoogleDriveBackup(token: String) {
        viewModelScope.launch {
            isBackupLoading.value = true
            when (val res = backupManager.uploadToGoogleDrive(token)) {
                is BackupResult.Success -> {
                    backupMessage.value = res.message
                }
                is BackupResult.Error -> {
                    backupMessage.value = "Error: ${res.error}"
                }
            }
            isBackupLoading.value = false
        }
    }

    class Factory(
        private val repository: KeywordRepository,
        private val imageStorageManager: ImageStorageManager,
        private val backupManager: BackupManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OPDViewModel(repository, imageStorageManager, backupManager) as T
        }
    }
}
