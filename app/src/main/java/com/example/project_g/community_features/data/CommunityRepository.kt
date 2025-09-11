package com.example.project_g.community_features.data

import kotlinx.coroutines.flow.Flow

interface CommunityRepository {
    // Posts
    val posts: Flow<List<CommunityPost>>
    fun post(postId: String): Flow<CommunityPost?>

    suspend fun addPost(
        authorUid: String,
        authorName: String,
        category: String,
        title: String,
        content: String
    ): String

    suspend fun deletePost(postId: String)

    suspend fun setPostLike(postId: String, uid: String, like: Boolean)

    // Comments
    fun comments(postId: String): Flow<List<CommentData>>
    suspend fun addComment(
        postId: String,
        authorUid: String,
        authorName: String,
        content: String,
        parentId: String? = null
    ): String

    suspend fun deleteComment(commentId: String)
    suspend fun setCommentLike(commentId: String, uid: String, like: Boolean)
}
