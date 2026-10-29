package com.vinyasvastha.opdmemory.ui.viewmodel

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

enum class MainTab {
    MY_KEYWORDS,
    REFERENCE_DB
}

class OPDViewModel(
    private val repository: KeywordRepository,
    private val imageStorageManager: ImageStorageManager,
    private val backupManager: BackupManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("Heart Burn")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchDropdownOpen = MutableStateFlow(false)
    val isSearchDropdownOpen: StateFlow<Boolean> = _isSearchDropdownOpen.asStateFlow()

    private val _focusedKeyword = MutableStateFlow<KeywordEntity?>(null)
    val focusedKeyword: StateFlow<KeywordEntity?> = _focusedKeyword.asStateFlow()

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

    // Box 2: Indirect Connections (2-hop clusters), grouped by the direct connecting keyword
    @OptIn(ExperimentalCoroutinesApi::class)
    val indirectClusters: StateFlow<Map<String, List<IndirectConnection>>> = _focusedKeyword
        .flatMapLatest { focused ->
            if (focused == null) {
                flowOf(emptyMap())
            } else {
                repository.getIndirectClusters(focused.id).map { list ->
                    list.groupBy { it.directKeywordTitle }
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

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
    val showLinkDialog = MutableStateFlow(false)
    val showPhotoDialog = MutableStateFlow(false)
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

    private val _selectedReferenceDisease = MutableStateFlow<String?>("Gastroesophageal Reflux Disease (GERD)")
    val selectedReferenceDisease: StateFlow<String?> = _selectedReferenceDisease.asStateFlow()

    private val _referenceSuggestions = MutableStateFlow<List<String>>(emptyList())
    val referenceSuggestions: StateFlow<List<String>> = _referenceSuggestions.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val referenceIndications: StateFlow<List<ReferenceIndicationEntity>> = _selectedReferenceDisease
        .flatMapLatest { disease ->
            if (disease == null || disease.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.getIndicationsForDisease(disease)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allReferenceDiseases: StateFlow<List<String>> = repository.getAllReferenceDiseases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setMainTab(tab: MainTab) {
        currentTab.value = tab
    }

    fun onReferenceQueryChanged(query: String) {
        _referenceQuery.value = query
        _isReferenceDropdownOpen.value = query.isNotBlank()
        viewModelScope.launch {
            if (query.isNotBlank()) {
                val matches = repository.getMatchingReferenceDiseases(query)
                _referenceSuggestions.value = matches
            } else {
                _referenceSuggestions.value = emptyList()
            }
        }
    }

    fun selectReferenceDisease(disease: String) {
        _selectedReferenceDisease.value = disease
        _referenceQuery.value = disease
        _isReferenceDropdownOpen.value = false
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
        // Try focusing initial keyword "Heart Burn"
        viewModelScope.launch {
            val initial = repository.getKeywordByTitle("Heart Burn")
            if (initial != null) {
                _focusedKeyword.value = initial
            }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        _isSearchDropdownOpen.value = newQuery.isNotBlank()
    }

    fun selectKeyword(keyword: KeywordEntity) {
        _searchQuery.value = keyword.title
        _focusedKeyword.value = keyword
        _isSearchDropdownOpen.value = false
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _isSearchDropdownOpen.value = false
    }

    fun selectGlobalTag(tag: GlobalTagEntity?) {
        _selectedGlobalTag.value = tag
        if (tag != null) {
            viewModelScope.launch {
                val tagKeywords = repository.getKeywordsInTag(tag.id).firstOrNull() ?: emptyList()
                if (tagKeywords.isNotEmpty()) {
                    selectKeyword(tagKeywords.first())
                }
            }
        }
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

    fun linkKeywords(keywordA: String, keywordB: String) {
        viewModelScope.launch {
            if (keywordA.isNotBlank() && keywordB.isNotBlank()) {
                val (idA, _) = repository.linkKeywords(keywordA, keywordB)
                val updatedA = repository.getKeywordById(idA)
                if (updatedA != null) {
                    _focusedKeyword.value = updatedA
                    _searchQuery.value = updatedA.title
                }
                showLinkDialog.value = false
            }
        }
    }

    fun createAndLinkPhoto(keywordName: String, sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = imageStorageManager.saveAndCompressImage(sourceUri)
            val keywordId = repository.attachImageToKeyword(keywordName, savedPath)
            val updated = repository.getKeywordById(keywordId)
            if (updated != null) {
                _focusedKeyword.value = updated
                _searchQuery.value = updated.title
            }
            showPhotoDialog.value = false
        }
    }

    fun deleteKeyword(id: Long) {
        viewModelScope.launch {
            repository.deleteKeyword(id)
            if (_focusedKeyword.value?.id == id) {
                _focusedKeyword.value = null
                _searchQuery.value = ""
            }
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
                    // Refresh current focus
                    val first = repository.getKeywordByTitle(_searchQuery.value)
                    _focusedKeyword.value = first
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
