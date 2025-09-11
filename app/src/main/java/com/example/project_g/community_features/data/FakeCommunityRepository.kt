package com.example.project_g.community_features.data

import com.example.project_g.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

class FakeCommunityRepository : CommunityRepository {

    private val scope = CoroutineScope(Dispatchers.Default)

    // In-memory stores
    private val postsState = MutableStateFlow<List<CommunityPost>>(emptyList())
    private val commentsState = MutableStateFlow<Map<String, List<CommentData>>>(emptyMap()) // key = postId
    private val postLikes = mutableMapOf<String, MutableSet<String>>()         // postId -> UIDs
    private val commentLikes = mutableMapOf<String, MutableSet<String>>()      // commentId -> UIDs

    override val posts: Flow<List<CommunityPost>> = postsState

    init {
        seedDemo()
    }

    private fun seedDemo() {
        val now = System.currentTimeMillis()
        val author = listOf("고양이 아옹", "콩콩이", "별빛")
        val cats = listOf("문의", "잡담", "정보")
        val demo = List(6) { i ->
            CommunityPost(
                id = "p$i",
                authorUid = if (i % 2 == 0) "someone" else "me-uid",
                authorName = author[i % author.size],
                category = cats[i % cats.size],
                title = "아파트 주차장 시설 문의 #$i",
                content = "본문 $i ...",
                snippet = "최근에 공사한 아파트 주차장 페인트 칠이 덜 된 것 같아요...",
                createdAtMillis = now - i * 3600_000L,
                likeCount = Random.nextInt(0, 170),
                commentCount = Random.nextInt(0, 40),
                isLikedByMe = false
            )
        }
        postsState.value = demo
        // 초기 댓글 몇 개
        val map = demo.associate { post ->
            post.id to buildList {
                repeat(Random.nextInt(1,3)) { i ->
                    val parentId = "c_${post.id}_$i"
                    add(
                        CommentData(
                            id = parentId,
                            postId = post.id,
                            parentId = null,
                            authorUid = if (i % 2 == 0) "someone" else "me-uid",
                            authorName = if (i % 2 == 0) "느티나무" else "나",
                            authorAvatarRes = R.drawable.men,
                            content = "그랬어요 저도 그랬었어요 ($i)",
                            createdAtMillis = now - i * 60_000L,
                            likeCount = Random.nextInt(0, 10),
                            isLiked = false
                        )
                    )
                    repeat(Random.nextInt(0,2)) { r ->
                        add(
                            CommentData(
                                id = "c_${post.id}_${i}_$r",
                                postId = post.id,
                                parentId = parentId,
                                authorUid = "reply-user-$r",
                                authorName = if (r == 0) "콩콩이" else "별빛",
                                authorAvatarRes = R.drawable.men,
                                content = "대댓글 내용 $r",
                                createdAtMillis = now - (i + r) * 45_000L,
                                likeCount = Random.nextInt(0, 5),
                                isLiked = false
                            )
                        )
                    }
                }
            }
        }
        commentsState.value = map
    }

    override fun post(postId: String): Flow<CommunityPost?> =
        postsState.map { list -> list.find { it.id == postId } }

    override suspend fun addPost(
        authorUid: String,
        authorName: String,
        category: String,
        title: String,
        content: String
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val snippet = content.take(60)
        postsState.value = listOf(
            CommunityPost(
                id = id,
                authorUid = authorUid,
                authorName = authorName,
                category = category,
                title = title,
                content = content,
                snippet = snippet,
                createdAtMillis = now
            )
        ) + postsState.value
        return id
    }

    override suspend fun deletePost(postId: String) {
        postsState.value = postsState.value.filterNot { it.id == postId }
        commentsState.value = commentsState.value - postId
        postLikes.remove(postId)
    }

    override suspend fun setPostLike(postId: String, uid: String, like: Boolean) {
        val set = postLikes.getOrPut(postId) { mutableSetOf() }
        if (like) set.add(uid) else set.remove(uid)
        postsState.value = postsState.value.map {
            if (it.id == postId) {
                it.copy(
                    likeCount = max(0, if (like) it.likeCount + 1 else it.likeCount - 1),
                    isLikedByMe = like && uid == "me-uid"
                )
            } else it
        }
    }

    override fun comments(postId: String): Flow<List<CommentData>> =
        commentsState.map { it[postId].orEmpty() }

    override suspend fun addComment(
        postId: String,
        authorUid: String,
        authorName: String,
        content: String,
        parentId: String?
    ): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val new = CommentData(
            id = id, postId = postId, parentId = parentId,
            authorUid = authorUid, authorName = authorName,
            authorAvatarRes = R.drawable.men, content = content, createdAtMillis = now
        )
        val old = commentsState.value[postId].orEmpty()
        commentsState.value = commentsState.value + (postId to (old + new))
        // post.commentCount 증가
        postsState.value = postsState.value.map { p ->
            if (p.id == postId) p.copy(commentCount = p.commentCount + 1) else p
        }
        return id
    }

    override suspend fun deleteComment(commentId: String) {
        // 부모면 스레드 전체 삭제, 대댓글이면 해당만 삭제
        val postId = commentsState.value.entries.firstOrNull { e ->
            e.value.any { it.id == commentId }
        }?.key ?: return

        val list = commentsState.value[postId].orEmpty()
        val target = list.firstOrNull { it.id == commentId } ?: return
        val newList = if (target.parentId == null) {
            // 부모 삭제 -> 본인 + 자식 제거
            val childrenIds = list.filter { it.parentId == commentId }.map { it.id }.toSet()
            list.filterNot { it.id == commentId || it.id in childrenIds }
        } else {
            list.filterNot { it.id == commentId }
        }
        val removed = list.size - newList.size
        commentsState.value = commentsState.value + (postId to newList)

        postsState.value = postsState.value.map { p ->
            if (p.id == postId) p.copy(commentCount = max(0, p.commentCount - removed)) else p
        }
    }

    override suspend fun setCommentLike(commentId: String, uid: String, like: Boolean) {
        val set = commentLikes.getOrPut(commentId) { mutableSetOf() }
        if (like) set.add(uid) else set.remove(uid)

        val entry = commentsState.value.entries.firstOrNull { e ->
            e.value.any { it.id == commentId }
        } ?: return

        val updated = entry.value.map {
            if (it.id == commentId) it.copy(
                isLiked = like && uid == "me-uid",
                likeCount = max(0, if (like) it.likeCount + 1 else it.likeCount - 1)
            ) else it
        }
        commentsState.value = commentsState.value + (entry.key to updated)
    }
}
