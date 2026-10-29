package com.vinyasvastha.opdmemory.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vinyasvastha.opdmemory.data.entity.KeywordEntity
import com.vinyasvastha.opdmemory.data.entity.KeywordLinkEntity
import com.vinyasvastha.opdmemory.data.model.IndirectConnection
import kotlinx.coroutines.flow.Flow

@Dao
interface KeywordDao {

    @Query("SELECT * FROM keywords WHERE title LIKE :queryPattern ORDER BY title ASC LIMIT 30")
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
}
