package com.example.project_g.adapter

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.R
import com.example.project_g.adapter.list.ActivityMode
import com.example.project_g.adapter.list.ActivityPost
import com.example.project_g.common.SlideActivity
import com.example.project_g.databinding.ActivityListBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ActivityListActivity : SlideActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
    }

    private lateinit var binding: ActivityListBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val adapter by lazy {
        ActivityPostAdapter { post ->
            // TODO: 상세 페이지로 이동
        }
    }

    private lateinit var mode: ActivityMode

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = runCatching { ActivityMode.valueOf(intent.getStringExtra(EXTRA_MODE) ?: "LIKED") }
            .getOrDefault(ActivityMode.LIKED)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.toolbar.title = when (mode) {
            ActivityMode.LIKED -> getString(R.string.liked_posts)
            ActivityMode.MY_POSTS -> getString(R.string.my_posts)
            ActivityMode.MY_COMMENTS -> getString(R.string.my_comments)
        }

        binding.rvList.layoutManager = LinearLayoutManager(this)
        binding.rvList.adapter = adapter

        loadAll(mode)
    }

    private fun loadAll(mode: ActivityMode) {
        val uid = auth.currentUser?.uid ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val list = runCatching {
                fetchAll(uid, mode)
            }.getOrDefault(emptyList())

            withContext(Dispatchers.Main) {
                adapter.submitList(list)
            }
        }
    }

    private suspend fun fetchAll(uid: String, mode: ActivityMode): List<ActivityPost> {
        val postsCol = db.collection("posts")

        // 스키마 A
        val aQuery: Query? = when (mode) {
            ActivityMode.LIKED -> postsCol.whereArrayContains("likedBy", uid)
            ActivityMode.MY_POSTS -> postsCol.whereEqualTo("authorId", uid)
            ActivityMode.MY_COMMENTS -> postsCol.whereArrayContains("commentedBy", uid)
        }

        runCatching {
            val snap = aQuery!!.orderBy("createdAt", Query.Direction.DESCENDING).get().await()
            if (!snap.isEmpty) return snap.documents.map { it.toActivityPost() }
        }

        // 스키마 B
        val subName = when (mode) {
            ActivityMode.LIKED -> "likes"
            ActivityMode.MY_POSTS -> null
            ActivityMode.MY_COMMENTS -> "comments"
        }

        if (subName != null) {
            runCatching {
                val subs = db.collection("users").document(uid).collection(subName)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get().await()
                val ids = subs.documents.mapNotNull { it.getString("postId") }
                if (ids.isNotEmpty()) {
                    val chunks = ids.chunked(10)
                    val results = mutableListOf<ActivityPost>()
                    for (c in chunks) {
                        val task = postsCol.whereIn("__name__", c).get().await()
                        results += task.documents.map { it.toActivityPost() }
                    }
                    if (results.isNotEmpty()) return results.sortedByDescending { it.createdAtMillis }
                }
            }
        }

        // 폴백
        if (mode == ActivityMode.MY_POSTS) {
            runCatching {
                val snap = postsCol.whereEqualTo("authorId", uid)
                    .orderBy("createdAt", Query.Direction.DESCENDING).get().await()
                if (!snap.isEmpty) return snap.documents.map { it.toActivityPost() }
            }
        }

        return emptyList()
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toActivityPost(): ActivityPost {
        val id = id
        val title = getString("title").orEmpty()
        val snippet = getString("snippet").orEmpty()
        val category = getString("category").orEmpty()
        val createdAt = getTimestamp("createdAt")?.toDate()?.time ?: 0L
        val likeCount = (getLong("likesCount") ?: 0L).toInt()
        val commentCount = (getLong("commentsCount") ?: 0L).toInt()
        val dateStr = com.example.project_g.adapter.Time1.formatDate(createdAt)
        val timeStr = com.example.project_g.adapter.Time1.formatTime(createdAt)
        return ActivityPost(
            id = id,
            category = category.ifBlank { "게시글" },
            title = title.ifBlank { "(제목 없음)" },
            snippet = snippet,
            date = dateStr,
            time = timeStr,
            likeCount = likeCount,
            commentCount = commentCount
        ).apply { createdAtMillis = createdAt }
    }
}
