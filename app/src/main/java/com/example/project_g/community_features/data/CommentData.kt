package com.example.project_g.community_features.data

import com.example.project_g.R

// CommentData.kt
data class CommentData(
    val id: String,
    val postId: String,
    val parentId: String?,
    val authorUid: String,
    val authorName: String,
    val authorAvatarRes: Int = R.drawable.men,   // ✅ Int 로, 기본값 제공
    val content: String,
    val createdAtMillis: Long,
    val likeCount: Int = 0,
    val isLiked: Boolean = false
)
