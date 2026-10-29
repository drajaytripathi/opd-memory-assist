package com.vinyasvastha.opdmemory.data.model

data class IndirectConnection(
    val directKeywordTitle: String,
    val directKeywordId: Long,
    val indirectKeywordId: Long,
    val indirectKeywordTitle: String,
    val indirectImagePath: String?
)
