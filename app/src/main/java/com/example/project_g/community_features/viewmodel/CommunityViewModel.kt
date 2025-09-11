package com.example.project_g.community_features.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project_g.community_features.data.CommunityPost
import com.example.project_g.community_features.data.CommunityRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CommunityViewModel(
    private val repo: CommunityRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)   // ✅ 추가

    fun setQuery(q: String) { viewModelScope.launch { query.emit(q) } }
    fun setCategoryFilter(cat: String?) { viewModelScope.launch { category.emit(cat) } }  // ✅ 추가

    val posts: StateFlow<List<CommunityPost>> =
        combine(repo.posts, query, category) { list, q, cat ->
            list
                .filter { cat == null || it.category == cat }
                .filter { q.isBlank() || it.title.contains(q, true) || it.content.contains(q, true) || it.category.contains(q, true) }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val popular: StateFlow<CommunityPost?> =
        posts.map { it.maxByOrNull { p -> p.likeCount } }
            .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun like(postId: String, uid: String, like: Boolean) {
        viewModelScope.launch { repo.setPostLike(postId, uid, like) }
    }
}
