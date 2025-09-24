package com.example.project_g.main.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.adapter.ActivityPostAdapter
import com.example.project_g.adapter.list.ActivityMode
import com.example.project_g.adapter.list.ActivityPost
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

// ✅ 카드 목록 화면으로 이동하려면 이 import 추가 (CardListFragment를 만들었다면)
import com.example.project_g.payment.ui.CardListFragment

class SettingsFragment : Fragment() {

    private lateinit var ivAvatar: ImageView
    private lateinit var tvNickname: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvPhone: TextView
    private lateinit var tvAddress: TextView
    private lateinit var btnEdit: View

    private lateinit var segLiked: TextView
    private lateinit var segMyPosts: TextView
    private lateinit var segMyComments: TextView
    private lateinit var rvPreview: RecyclerView
    private lateinit var btnActivitySettings: ImageButton

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private val adapter by lazy {
        ActivityPostAdapter(
            onClick = { /* TODO: 상세로 이동 */ }
        )
    }

    private var currentMode: ActivityMode = ActivityMode.LIKED
    private var lastSelectedViewId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_settings, container, false)

    override fun onViewCreated(v: View, savedInstanceState: Bundle?) {
        super.onViewCreated(v, savedInstanceState)

        ivAvatar = v.findViewById(R.id.ivAvatarProfile)
        tvNickname = v.findViewById(R.id.tvNickname)
        tvEmail = v.findViewById(R.id.tvEmail)
        tvPhone = v.findViewById(R.id.tvPhone)
        tvAddress = v.findViewById(R.id.tvAddress)
        btnEdit = v.findViewById(R.id.btnEditProfile)

        segLiked = v.findViewById(R.id.segLiked)
        segMyPosts = v.findViewById(R.id.segMyPosts)
        segMyComments = v.findViewById(R.id.segMyComments)
        rvPreview = v.findViewById(R.id.rvActivityList)
        btnActivitySettings = v.findViewById(R.id.btnActivitySettings)

        rvPreview.layoutManager = LinearLayoutManager(requireContext())
        rvPreview.adapter = adapter
        rvPreview.itemAnimator = null

        // 프로필 로드
        loadProfile()

        // 기본 탭: 좋아요
        selectSegment(ActivityMode.LIKED, clickedViewId = segLiked.id)

        // 세그먼트 클릭
        segLiked.setOnClickListener { onSegmentClicked(ActivityMode.LIKED, segLiked.id) }
        segMyPosts.setOnClickListener { onSegmentClicked(ActivityMode.MY_POSTS, segMyPosts.id) }
        segMyComments.setOnClickListener { onSegmentClicked(ActivityMode.MY_COMMENTS, segMyComments.id) }

        // 프로필 편집 → ProfileEditFragment (NavController 사용)
        btnEdit.setOnClickListener {
            try {
                val args = bundleOf(
                    "email" to tvEmail.text.toString(),
                    "nickname" to tvNickname.text.toString(),
                    "phone" to tvPhone.text.toString(),
                    "address" to tvAddress.text.toString()
                )
                findNavController().navigate(R.id.action_settings_to_profileEdit, args)
            } catch (e: Exception) {
                android.util.Log.e("SettingsFragment", "프로필 편집 네비게이션 오류", e)
                Toast.makeText(requireContext(), "프로필 편집 화면을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        }

        // ✅ 결제수단 관리 버튼 → 카드 목록 화면으로
        v.findViewById<View>(R.id.btnPayment)?.setOnClickListener {
            // MainActivity의 pushFragment를 사용 중이므로 동일 방식으로 진입
            (activity as? MainActivity)?.pushFragment(CardListFragment())
        }
    }

    override fun onResume() {
        super.onResume()
        // 돌아왔을 때 최신 프로필로 반영
        loadProfile()
        // 현재 탭 미리보기도 새로고침(좋아요/작성/댓글) — 최대 2개씩
        loadPostsPreview(currentMode)
    }

    private fun onSegmentClicked(mode: ActivityMode, clickedViewId: Int) {
        if (lastSelectedViewId == clickedViewId && currentMode == mode) {
            // TODO: 전체목록 화면으로 이동시키려면 여기서 ActivityListActivity로 이동
            // startActivity(Intent(requireContext(), ActivityListActivity::class.java)
            //     .putExtra(ActivityListActivity.EXTRA_MODE, mode.name))
        } else {
            selectSegment(mode, clickedViewId)
        }
    }

    private fun selectSegment(mode: ActivityMode, clickedViewId: Int) {
        currentMode = mode
        lastSelectedViewId = clickedViewId
        val views = listOf(segLiked, segMyPosts, segMyComments)
        views.forEach { it.alpha = 0.6f }
        when (mode) {
            ActivityMode.LIKED -> segLiked.alpha = 1f
            ActivityMode.MY_POSTS -> segMyPosts.alpha = 1f
            ActivityMode.MY_COMMENTS -> segMyComments.alpha = 1f
        }
        loadPostsPreview(mode)
    }

    private fun loadProfile() {
        val uid = auth.currentUser?.uid ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                db.collection("users").document(uid).get().await()
            }.onSuccess { doc ->
                val nickname = doc.getString("nickname").orEmpty()
                val email = doc.getString("email").orEmpty()
                val phone = doc.getString("phone").orEmpty()
                val address = doc.getString("address").orEmpty()
                val gender = doc.getString("gender").orEmpty()
                val avatarKey = doc.getString("avatar").orEmpty()

                withContext(Dispatchers.Main) {
                    tvNickname.text = nickname
                    tvEmail.text = email
                    tvPhone.text = phone
                    tvAddress.text = address

                    val avatarRes = when {
                        avatarKey.equals("female", true) || gender == "여성" -> R.drawable.women
                        avatarKey.equals("male", true) || gender == "남성" -> R.drawable.men
                        else -> R.drawable.men
                    }
                    ivAvatar.setImageResource(avatarRes)
                }
            }
        }
    }

    private fun loadPostsPreview(mode: ActivityMode) {
        val uid = auth.currentUser?.uid ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val list = runCatching {
                fetchPostsByMode(uid, mode, limit = 2)   // ✅ 최대 2개
            }.getOrDefault(emptyList())

            withContext(Dispatchers.Main) {
                adapter.submitList(list)
                rvPreview.isVisible = list.isNotEmpty()
            }
        }
    }

    private suspend fun fetchPostsByMode(
        uid: String,
        mode: ActivityMode,
        limit: Int?
    ): List<ActivityPost> {
        val postsCol = db.collection("posts")

        val aQuery: Query? = when (mode) {
            ActivityMode.LIKED -> postsCol.whereArrayContains("likedBy", uid)
            ActivityMode.MY_POSTS -> postsCol.whereEqualTo("authorId", uid)
            ActivityMode.MY_COMMENTS -> postsCol.whereArrayContains("commentedBy", uid)
        }

        runCatching {
            var q = aQuery!!.orderBy("createdAt", Query.Direction.DESCENDING)
            if (limit != null) q = q.limit(limit.toLong())
            val snap = q.get().await()
            if (!snap.isEmpty) return snap.documents.map { it.toActivityPost() }
        }

        // 보조 스키마
        val subName = when (mode) {
            ActivityMode.LIKED -> "likes"
            ActivityMode.MY_POSTS -> null
            ActivityMode.MY_COMMENTS -> "comments"
        }

        if (subName != null) {
            runCatching {
                var q = db.collection("users").document(uid).collection(subName)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                if (limit != null) q = q.limit(limit.toLong())
                val subs = q.get().await()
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

        if (mode == ActivityMode.MY_POSTS) {
            runCatching {
                var q = postsCol.whereEqualTo("authorId", uid)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                if (limit != null) q = q.limit(limit.toLong())
                val snap = q.get().await()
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
