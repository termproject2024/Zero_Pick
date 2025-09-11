package com.example.project_g.data.model

data class ItemSuggestion(
    val id: String,
    val name: String,
    val unitPrice: Long,         // KRW
    val thumbnailUrl: String? = null
)