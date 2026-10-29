package com.vinyasvastha.opdmemory.data.repository

import com.vinyasvastha.opdmemory.data.dao.KeywordDao
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class KeywordRepository(private val dao: KeywordDao) {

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

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val keywords = dao.getAllKeywordsSnapshot()
        val links = dao.getAllLinksSnapshot()

        val root = JSONObject()
        root.put("version", 1)
        root.put("timestamp", System.currentTimeMillis())

        val keywordsArray = JSONArray()
        keywords.forEach { k ->
            val obj = JSONObject()
            obj.put("id", k.id)
            obj.put("title", k.title)
            obj.put("image_path", k.imagePath ?: JSONObject.NULL)
            obj.put("notes", k.notes ?: JSONObject.NULL)
            obj.put("created_at", k.createdAt)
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

        root.toString(2)
    }

    suspend fun importFromJson(jsonString: String) = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val keywordsArray = root.getJSONArray("keywords")
        val linksArray = root.getJSONArray("links")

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
            keywordList.add(KeywordEntity(id = id, title = title, imagePath = imagePath, notes = notes, createdAt = createdAt))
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
    }
}
