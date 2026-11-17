package com.vinyasvastha.opdmemory.data.repository

import com.vinyasvastha.opdmemory.data.model.ReferenceDiseaseCount
import com.vinyasvastha.opdmemory.data.dao.KeywordDao
import com.vinyasvastha.opdmemory.data.dao.ReferenceDao
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordTagCrossRef
import com.vinyasvastha.opdmemory.data.entity.ReferenceIndicationEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class KeywordRepository(
    private val dao: KeywordDao,
    private val referenceDao: ReferenceDao
) {

    fun searchKeywords(query: String): Flow<List<KeywordEntity>> {
        val pattern = "%${query.trim()}%"
        return dao.searchKeywords(pattern)
    }

    fun getAllKeywords(): Flow<List<KeywordEntity>> {
        return dao.getAllKeywords()
    }

    suspend fun getKeywordByTitle(title: String): KeywordEntity? {
        return dao.getKeywordByTitle(title.trim())
    }

    suspend fun getKeywordById(id: Long): KeywordEntity? {
        return dao.getKeywordById(id)
    }

    fun getDirectLinkedKeywords(nodeId: Long): Flow<List<KeywordEntity>> {
        return dao.getDirectLinkedKeywords(nodeId)
    }

    fun getIndirectClusters(rootId: Long): Flow<List<IndirectConnection>> {
        return dao.getIndirectClusters(rootId)
    }

    suspend fun linkKeywords(
        nameA: String,
        nameB: String,
        imagePathA: String? = null,
        imagePathB: String? = null
    ): Pair<Long, Long> = withContext(Dispatchers.IO) {
        val trimmedA = nameA.trim()
        val trimmedB = nameB.trim()

        require(trimmedA.isNotBlank() && trimmedB.isNotBlank()) {
            "Both keywords must be non-empty"
        }

        // Get or create Keyword A
        var entityA = dao.getKeywordByTitle(trimmedA)
        val idA = if (entityA == null) {
            dao.insertKeyword(KeywordEntity(title = trimmedA, imagePath = imagePathA))
        } else {
            if (imagePathA != null && entityA.imagePath == null) {
                dao.updateKeyword(entityA.copy(imagePath = imagePathA))
            }
            entityA.id
        }

        // Get or create Keyword B
        var entityB = dao.getKeywordByTitle(trimmedB)
        val idB = if (entityB == null) {
            dao.insertKeyword(KeywordEntity(title = trimmedB, imagePath = imagePathB))
        } else {
            if (imagePathB != null && entityB.imagePath == null) {
                dao.updateKeyword(entityB.copy(imagePath = imagePathB))
            }
            entityB.id
        }

        // Link them if not already linked and not same
        if (idA > 0 && idB > 0 && idA != idB) {
            if (!dao.linkExists(idA, idB)) {
                dao.insertLink(KeywordLinkEntity(nodeAId = idA, nodeBId = idB))
            }
        }

        Pair(idA, idB)
    }

    fun getPinnedKeywords(): Flow<List<KeywordEntity>> = dao.getPinnedKeywords()

    fun getRecentKeywords(): Flow<List<KeywordEntity>> = dao.getRecentKeywords()

    fun observeKeyword(id: Long): Flow<KeywordEntity?> = dao.observeKeyword(id)

    suspend fun setPinned(id: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setPinned(id, pinned)
    }

    suspend fun markOpened(id: Long) = withContext(Dispatchers.IO) {
        dao.setLastOpened(id, System.currentTimeMillis())
    }

    suspend fun getDirectLinkedKeywordsSnapshot(nodeId: Long): List<KeywordEntity> = withContext(Dispatchers.IO) {
        dao.getDirectLinkedKeywordsSnapshot(nodeId)
    }

    suspend fun getTagsForKeywordSnapshot(keywordId: Long): List<GlobalTagEntity> = withContext(Dispatchers.IO) {
        dao.getTagsForKeywordSnapshot(keywordId)
    }

    /**
     * Saves everything the Create / Edit entry screen holds, in one go.
     * [originalId] is null for a new entry. [linkTitles] and [tagIds] are the complete
     * wanted sets: links and tags not listed are removed, missing link targets are created.
     * Returns the entry's id, or -1 when [title] already belongs to another entry.
     */
    suspend fun saveEntry(
        originalId: Long?,
        title: String,
        description: String,
        linkTitles: List<String>,
        tagIds: Set<Long>,
        newImagePath: String?
    ): Long = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanNotes = description.trim().ifBlank { null }
        val clash = dao.getKeywordByTitle(cleanTitle)
        if (clash != null && clash.id != originalId) return@withContext -1L

        val id = if (originalId == null) {
            dao.insertKeyword(KeywordEntity(title = cleanTitle, notes = cleanNotes, imagePath = newImagePath))
        } else {
            val current = dao.getKeywordById(originalId) ?: return@withContext -1L
            dao.updateKeyword(
                current.copy(title = cleanTitle, notes = cleanNotes, imagePath = newImagePath ?: current.imagePath)
            )
            originalId
        }

        val wanted = linkTitles.map { it.trim() }.filter { it.isNotBlank() && !it.equals(cleanTitle, ignoreCase = true) }
        val wantedIds = wanted.map { name ->
            dao.getKeywordByTitle(name)?.id ?: dao.insertKeyword(KeywordEntity(title = name))
        }.toSet()
        dao.getDirectLinkedKeywordsSnapshot(id).forEach { old ->
            if (old.id !in wantedIds) dao.deleteLink(id, old.id)
        }
        wantedIds.forEach { other ->
            if (other > 0 && other != id && !dao.linkExists(id, other)) {
                dao.insertLink(KeywordLinkEntity(nodeAId = id, nodeBId = other))
            }
        }

        dao.clearTagsForKeyword(id)
        dao.insertKeywordTags(tagIds.map { KeywordTagCrossRef(keywordId = id, tagId = it) })
        id
    }

    suspend fun attachImageToKeyword(title: String, imagePath: String): Long = withContext(Dispatchers.IO) {
        val trimmed = title.trim()
        val existing = dao.getKeywordByTitle(trimmed)
        if (existing != null) {
            dao.updateKeyword(existing.copy(imagePath = imagePath))
            existing.id
        } else {
            dao.insertKeyword(KeywordEntity(title = trimmed, imagePath = imagePath))
        }
    }

    suspend fun deleteKeyword(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteKeywordById(id)
    }

    suspend fun deleteLink(nodeA: Long, nodeB: Long) = withContext(Dispatchers.IO) {
        dao.deleteLink(nodeA, nodeB)
    }

    // --- Global Specialization Tags ---

    fun getAllGlobalTags(): Flow<List<GlobalTagEntity>> {
        return dao.getAllGlobalTags()
    }

    suspend fun createGlobalTag(name: String, colorHex: String? = null): Long = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        val existing = dao.getTagByName(trimmed)
        if (existing != null) {
            existing.id
        } else {
            dao.insertGlobalTag(GlobalTagEntity(name = trimmed, colorHex = colorHex))
        }
    }

    suspend fun assignTagToKeyword(keywordId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        dao.insertKeywordTag(KeywordTagCrossRef(keywordId = keywordId, tagId = tagId))
    }

    suspend fun removeTagFromKeyword(keywordId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        dao.deleteKeywordTag(keywordId, tagId)
    }

    fun getTagsForKeyword(keywordId: Long): Flow<List<GlobalTagEntity>> {
        return dao.getTagsForKeyword(keywordId)
    }

    fun searchKeywordsInTag(tagId: Long, query: String): Flow<List<KeywordEntity>> {
        val pattern = "%${query.trim()}%"
        return dao.searchKeywordsInTag(tagId, pattern)
    }

    fun getKeywordsInTag(tagId: Long): Flow<List<KeywordEntity>> {
        return dao.getKeywordsInTag(tagId)
    }

    suspend fun deleteGlobalTag(tagId: Long) = withContext(Dispatchers.IO) {
        dao.deleteGlobalTagById(tagId)
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val keywords = dao.getAllKeywordsSnapshot()
        val links = dao.getAllLinksSnapshot()
        val tags = dao.getAllGlobalTagsSnapshot()
        val tagLinks = dao.getAllKeywordTagLinksSnapshot()

        val root = JSONObject()
        root.put("version", 2)
        root.put("timestamp", System.currentTimeMillis())

        val keywordsArray = JSONArray()
        keywords.forEach { k ->
            val obj = JSONObject()
            obj.put("id", k.id)
            obj.put("title", k.title)
            obj.put("image_path", k.imagePath ?: JSONObject.NULL)
            obj.put("notes", k.notes ?: JSONObject.NULL)
            obj.put("created_at", k.createdAt)
            obj.put("pinned", k.pinned)
            keywordsArray.put(obj)
        }
        root.put("keywords", keywordsArray)

        val linksArray = JSONArray()
        links.forEach { l ->
            val obj = JSONObject()
            obj.put("node_a_id", l.nodeAId)
            obj.put("node_b_id", l.nodeBId)
            linksArray.put(obj)
        }
        root.put("links", linksArray)

        val tagsArray = JSONArray()
        tags.forEach { t ->
            val obj = JSONObject()
            obj.put("id", t.id)
            obj.put("name", t.name)
            obj.put("color_hex", t.colorHex ?: JSONObject.NULL)
            tagsArray.put(obj)
        }
        root.put("tags", tagsArray)

        val tagLinksArray = JSONArray()
        tagLinks.forEach { tl ->
            val obj = JSONObject()
            obj.put("keyword_id", tl.keywordId)
            obj.put("tag_id", tl.tagId)
            tagLinksArray.put(obj)
        }
        root.put("tag_links", tagLinksArray)

        root.toString(2)
    }

    suspend fun importFromJson(jsonString: String) = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val keywordsArray = root.getJSONArray("keywords")
        val linksArray = root.getJSONArray("links")

        dao.clearAllKeywordTagLinks()
        dao.clearAllGlobalTags()
        dao.clearAllLinks()
        dao.clearAllKeywords()

        val keywordList = mutableListOf<KeywordEntity>()
        for (i in 0 until keywordsArray.length()) {
            val obj = keywordsArray.getJSONObject(i)
            val id = obj.getLong("id")
            val title = obj.getString("title")
            val imagePath = if (obj.isNull("image_path")) null else obj.getString("image_path")
            val notes = if (obj.isNull("notes")) null else obj.getString("notes")
            val createdAt = obj.optLong("created_at", System.currentTimeMillis())
            val pinned = obj.optBoolean("pinned", false)
            keywordList.add(KeywordEntity(id = id, title = title, imagePath = imagePath, notes = notes, createdAt = createdAt, pinned = pinned))
        }
        dao.insertKeywords(keywordList)

        val linkList = mutableListOf<KeywordLinkEntity>()
        for (i in 0 until linksArray.length()) {
            val obj = linksArray.getJSONObject(i)
            val nodeA = obj.getLong("node_a_id")
            val nodeB = obj.getLong("node_b_id")
            linkList.add(KeywordLinkEntity(nodeAId = nodeA, nodeBId = nodeB))
        }
        dao.insertLinks(linkList)

        if (root.has("tags")) {
            val tagsArray = root.getJSONArray("tags")
            val tagList = mutableListOf<GlobalTagEntity>()
            for (i in 0 until tagsArray.length()) {
                val obj = tagsArray.getJSONObject(i)
                val id = obj.getLong("id")
                val name = obj.getString("name")
                val color = if (obj.isNull("color_hex")) null else obj.getString("color_hex")
                tagList.add(GlobalTagEntity(id = id, name = name, colorHex = color))
            }
            dao.insertGlobalTags(tagList)
        }

        if (root.has("tag_links")) {
            val tagLinksArray = root.getJSONArray("tag_links")
            val tagLinkList = mutableListOf<KeywordTagCrossRef>()
            for (i in 0 until tagLinksArray.length()) {
                val obj = tagLinksArray.getJSONObject(i)
                val kwId = obj.getLong("keyword_id")
                val tId = obj.getLong("tag_id")
                tagLinkList.add(KeywordTagCrossRef(keywordId = kwId, tagId = tId))
            }
            dao.insertKeywordTags(tagLinkList)
        }
    }

    // ==========================================
    // Reference Database Methods (PharmacotherapyDB)
    // ==========================================

    fun searchReference(query: String): Flow<List<ReferenceIndicationEntity>> {
        return referenceDao.searchAny(query.trim())
    }

    fun getIndicationsForDisease(disease: String): Flow<List<ReferenceIndicationEntity>> {
        return referenceDao.getIndicationsForDisease(disease.trim())
    }

    fun getIndicationsForDrug(drug: String): Flow<List<ReferenceIndicationEntity>> {
        return referenceDao.getIndicationsForDrug(drug.trim())
    }

    suspend fun getMatchingReferenceDiseases(query: String): List<String> = withContext(Dispatchers.IO) {
        referenceDao.getMatchingDiseases(query.trim())
    }

    suspend fun getMatchingReferenceDrugs(query: String): List<String> = withContext(Dispatchers.IO) {
        referenceDao.getMatchingDrugs(query.trim())
    }

    fun getReferenceDiseaseCounts(): Flow<List<ReferenceDiseaseCount>> = referenceDao.getDiseaseCounts()

    fun getAllReferenceDiseases(): Flow<List<String>> {
        return referenceDao.getAllDiseases()
    }
}
