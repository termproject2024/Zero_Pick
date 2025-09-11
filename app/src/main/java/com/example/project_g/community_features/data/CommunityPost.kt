package com.example.project_g.community_features.data

data class CommunityPost(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val category: String,
    val title: String,
    val content: String,
    val snippet: String,
    val createdAtMillis: Long,
    val likeCount: Int = 0,
    val commentCount: Int = 0,
    val isLikedByMe: Boolean = false
)