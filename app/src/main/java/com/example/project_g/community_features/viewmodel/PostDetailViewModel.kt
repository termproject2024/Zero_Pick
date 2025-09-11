package com.example.project_g.community_features.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project_g.community_features.data.CommentData
import com.example.project_g.community_features.data.CommunityPost
import com.example.project_g.community_features.data.CommunityRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PostDetailViewModel(
    private val repo: CommunityRepository,
    postId: String
) : ViewModel() {

    val post: StateFlow<CommunityPost?> =
        repo.post(postId).stateIn(viewModelScope, SharingStarted.Lazily, null)

    val comments: StateFlow<List<CommentData>> =
        repo.comments(postId).stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun sendComment(authorUid: String, authorName: String, content: String, parentId: String? = null) {
        viewModelScope.launch { repo.addComment(post.value?.id ?: return@launch, authorUid, authorName, content, parentId) }
    }

    fun deleteComment(comment: CommentData) {
        viewModelScope.launch { repo.deleteComment(comment.id) }
    }

    fun toggleCommentLike(comment: CommentData, meUid: String) {
        viewModelScope.launch { repo.setCommentLike(comment.id, meUid, like = !comment.isLiked) }
    }

    // ✅ 추가: 상세 헤더의 게시글 좋아요 토글
    fun togglePostLike(meUid: String) {
        val p = post.value ?: return
        viewModelScope.launch {
            repo.setPostLike(p.id, meUid, like = !p.isLikedByMe)
        }
    }
}
