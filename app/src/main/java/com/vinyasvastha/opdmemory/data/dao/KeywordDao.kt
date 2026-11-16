package com.vinyasvastha.opdmemory.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vinyasvastha.opdmemory.data.entity.GlobalTagEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordTagCrossRef
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordDao {

    // Title matches first, then matches found only in the description
    @Query("""
        SELECT * FROM keywords
        WHERE title LIKE :queryPattern OR notes LIKE :queryPattern
        ORDER BY (title LIKE :queryPattern) DESC, title ASC LIMIT 30
    """)
    fun searchKeywords(queryPattern: String): Flow<List<KeywordEntity>>

    @Query("SELECT * FROM keywords ORDER BY title ASC")
    fun getAllKeywords(): Flow<List<KeywordEntity>>

    @Query("SELECT * FROM keywords ORDER BY title ASC")
    suspend fun getAllKeywordsSnapshot(): List<KeywordEntity>

    @Query("SELECT * FROM keyword_links")
    suspend fun getAllLinksSnapshot(): List<KeywordLinkEntity>

    @Query("SELECT * FROM keywords WHERE LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun getKeywordByTitle(title: String): KeywordEntity?

    @Query("SELECT * FROM keywords WHERE id = :id LIMIT 1")
    suspend fun getKeywordById(id: Long): KeywordEntity?

    @Query("""
        SELECT DISTINCT k.* FROM keywords k
        INNER JOIN keyword_links l ON (
            (l.node_a_id = :nodeId AND l.node_b_id = k.id) OR
            (l.node_b_id = :nodeId AND l.node_a_id = k.id)
        )
        WHERE k.id != :nodeId
        ORDER BY k.title ASC
    """)
    fun getDirectLinkedKeywords(nodeId: Long): Flow<List<KeywordEntity>>

    @Query("""
        SELECT 
            direct.title AS directKeywordTitle,
            direct.id AS directKeywordId,
            indirect.id AS indirectKeywordId,
            indirect.title AS indirectKeywordTitle,
            indirect.image_path AS indirectImagePath
        FROM keywords direct
        INNER JOIN keyword_links l1 ON (
            (l1.node_a_id = :rootId AND l1.node_b_id = direct.id) OR
            (l1.node_b_id = :rootId AND l1.node_a_id = direct.id)
        )
        INNER JOIN keyword_links l2 ON (
            (l2.node_a_id = direct.id AND l2.node_b_id = indirect.id) OR
            (l2.node_b_id = direct.id AND l2.node_a_id = indirect.id)
        )
        INNER JOIN keywords indirect ON indirect.id = (
            CASE WHEN l2.node_a_id = direct.id THEN l2.node_b_id ELSE l2.node_a_id END
        )
        WHERE direct.id != :rootId 
          AND indirect.id != :rootId
          AND indirect.id != direct.id
        ORDER BY direct.title ASC, indirect.title ASC
    """)
    fun getIndirectClusters(rootId: Long): Flow<List<IndirectConnection>>

    @Query("SELECT * FROM keywords WHERE id = :id LIMIT 1")
    fun observeKeyword(id: Long): Flow<KeywordEntity?>

    @Query("SELECT * FROM keywords WHERE pinned = 1 ORDER BY title ASC")
    fun getPinnedKeywords(): Flow<List<KeywordEntity>>

    @Query("SELECT * FROM keywords WHERE last_opened_at > 0 ORDER BY last_opened_at DESC LIMIT 8")
    fun getRecentKeywords(): Flow<List<KeywordEntity>>

    @Query("UPDATE keywords SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE keywords SET last_opened_at = :time WHERE id = :id")
    suspend fun setLastOpened(id: Long, time: Long)

    @Query("""
        SELECT DISTINCT k.* FROM keywords k
        INNER JOIN keyword_links l ON (
            (l.node_a_id = :nodeId AND l.node_b_id = k.id) OR
            (l.node_b_id = :nodeId AND l.node_a_id = k.id)
        )
        WHERE k.id != :nodeId
        ORDER BY k.title ASC
    """)
    suspend fun getDirectLinkedKeywordsSnapshot(nodeId: Long): List<KeywordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKeyword(keyword: KeywordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKeywords(keywords: List<KeywordEntity>): List<Long>

    @Update
    suspend fun updateKeyword(keyword: KeywordEntity)

    @Delete
    suspend fun deleteKeyword(keyword: KeywordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLink(link: KeywordLinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLinks(links: List<KeywordLinkEntity>): List<Long>

    @Query("""
        SELECT COUNT(*) > 0 FROM keyword_links 
        WHERE (node_a_id = :nodeA AND node_b_id = :nodeB)
           OR (node_a_id = :nodeB AND node_b_id = :nodeA)
    """)
    suspend fun linkExists(nodeA: Long, nodeB: Long): Boolean

    @Query("DELETE FROM keywords WHERE id = :id")
    suspend fun deleteKeywordById(id: Long)

    @Query("DELETE FROM keyword_links WHERE (node_a_id = :nodeA AND node_b_id = :nodeB) OR (node_a_id = :nodeB AND node_b_id = :nodeA)")
    suspend fun deleteLink(nodeA: Long, nodeB: Long)

    @Query("DELETE FROM keyword_links")
    suspend fun clearAllLinks()

    @Query("DELETE FROM keywords")
    suspend fun clearAllKeywords()

    // --- Global Specialization Tags ---

    @Query("SELECT * FROM global_tags ORDER BY name ASC")
    fun getAllGlobalTags(): Flow<List<GlobalTagEntity>>

    @Query("SELECT * FROM global_tags ORDER BY name ASC")
    suspend fun getAllGlobalTagsSnapshot(): List<GlobalTagEntity>

    @Query("SELECT * FROM keyword_tag_links")
    suspend fun getAllKeywordTagLinksSnapshot(): List<KeywordTagCrossRef>

    @Query("SELECT * FROM global_tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getTagByName(name: String): GlobalTagEntity?

    @Query("SELECT * FROM global_tags WHERE id = :id LIMIT 1")
    suspend fun getTagById(id: Long): GlobalTagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGlobalTag(tag: GlobalTagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGlobalTags(tags: List<GlobalTagEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKeywordTag(crossRef: KeywordTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKeywordTags(crossRefs: List<KeywordTagCrossRef>)

    @Query("DELETE FROM keyword_tag_links WHERE keyword_id = :keywordId AND tag_id = :tagId")
    suspend fun deleteKeywordTag(keywordId: Long, tagId: Long)

    @Query("DELETE FROM keyword_tag_links WHERE keyword_id = :keywordId")
    suspend fun clearTagsForKeyword(keywordId: Long)

    @Query("""
        SELECT t.* FROM global_tags t
        INNER JOIN keyword_tag_links kt ON kt.tag_id = t.id
        WHERE kt.keyword_id = :keywordId
        ORDER BY t.name ASC
    """)
    fun getTagsForKeyword(keywordId: Long): Flow<List<GlobalTagEntity>>

    @Query("""
        SELECT t.* FROM global_tags t
        INNER JOIN keyword_tag_links kt ON kt.tag_id = t.id
        WHERE kt.keyword_id = :keywordId
        ORDER BY t.name ASC
    """)
    suspend fun getTagsForKeywordSnapshot(keywordId: Long): List<GlobalTagEntity>

    @Query("""
        SELECT k.* FROM keywords k
        INNER JOIN keyword_tag_links kt ON kt.keyword_id = k.id
        WHERE kt.tag_id = :tagId AND (k.title LIKE :queryPattern OR k.notes LIKE :queryPattern)
        ORDER BY (k.title LIKE :queryPattern) DESC, k.title ASC LIMIT 30
    """)
    fun searchKeywordsInTag(tagId: Long, queryPattern: String): Flow<List<KeywordEntity>>

    @Query("""
        SELECT k.* FROM keywords k
        INNER JOIN keyword_tag_links kt ON kt.keyword_id = k.id
        WHERE kt.tag_id = :tagId
        ORDER BY k.title ASC
    """)
    fun getKeywordsInTag(tagId: Long): Flow<List<KeywordEntity>>

    @Query("DELETE FROM global_tags WHERE id = :id")
    suspend fun deleteGlobalTagById(id: Long)

    @Query("DELETE FROM keyword_tag_links")
    suspend fun clearAllKeywordTagLinks()

    @Query("DELETE FROM global_tags")
    suspend fun clearAllGlobalTags()
}
