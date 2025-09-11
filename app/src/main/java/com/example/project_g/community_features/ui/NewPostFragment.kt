package com.example.project_g.community_features.ui

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.R
import com.example.project_g.databinding.FragmentNewPostBinding
import com.example.project_g.community_features.data.CommentData
import com.example.project_g.community_features.data.ServiceLocator
import com.example.project_g.community_features.viewmodel.PostDetailViewModel
import com.example.project_g.community_features.data.CommentAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.project_g.common.HideBottomNav
import kotlin.math.max

class NewsPostFragment : Fragment(R.layout.fragment_new_post), HideBottomNav {

    companion object {
        private const val ARG_POST_ID = "postId"
        fun newInstance(postId: String) = NewsPostFragment().apply {
            arguments = Bundle().apply { putString(ARG_POST_ID, postId) }
        }
    }

    private var _binding: FragmentNewPostBinding? = null
    private val binding get() = _binding!!

    private val postId by lazy { arguments?.getString(ARG_POST_ID) ?: "demo-post" }
    private val currentUid = "me-uid"
    private val currentName = "나"

    private val viewModel: PostDetailViewModel by viewModels {
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return PostDetailViewModel(ServiceLocator.communityRepository, postId) as T
            }
        }
    }

    private lateinit var adapter: CommentAdapter
    private var replyTargetParentId: String? = null

    private val dtFmt by lazy { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentNewPostBinding.bind(view)

        // 상단바 뒤로가기
        binding.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // 댓글 리스트
        adapter = CommentAdapter(
            currentUserUid = currentUid,
            onReplyClick = { startReplyTo(it) },
            onLikeClick = { viewModel.toggleCommentLike(it, currentUid) },
            onDeleteClick = { showDeleteDialog(it) }
        )
        binding.rvComments.layoutManager = LinearLayoutManager(requireContext())
        binding.rvComments.adapter = adapter
        binding.rvComments.isNestedScrollingEnabled = false
        binding.rvComments.setHasFixedSize(false)

        // 게시글 바인딩
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.post.collectLatest { p ->
                p ?: return@collectLatest

                // ✅ 모델에 authorAvatarRes가 없으므로 기본 아바타 사용
                binding.ivAuthorAvatar.setImageResource(R.drawable.men)
                binding.tvAuthorName.text = p.authorName
                binding.tvPostDateTime.text = dtFmt.format(Date(p.createdAtMillis))
                binding.tvPostTitle.text = p.title
                binding.tvPostContent.text = p.content

                binding.tvPostLikeCount.text = p.likeCount.toString()
                binding.tvPostCommentCount.text = p.commentCount.toString()
                binding.ivPostLike.setImageResource(if (p.isLikedByMe) R.drawable.heart_fill else R.drawable.heart)
                binding.ivPostLike.setOnClickListener { viewModel.togglePostLike(currentUid) }

                // 댓글 아이콘 → 댓글 카드로 스크롤
                binding.ivPostComment.setOnClickListener {
                    binding.scrollContent.post {
                        binding.scrollContent.smoothScrollTo(0, binding.commentsCard.top)
                    }
                }
            }
        }

        // 댓글 수집 → 헤더에 "댓글 N개" 표시 + 리스트 바인딩
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.comments.collectLatest { list ->
                binding.tvCommentHeader.text = "댓글 ${list.size}개"

                val ui = mutableListOf<CommentAdapter.UiItem>()
                list.filter { it.parentId == null }.forEach { parent ->
                    ui += CommentAdapter.UiItem.Parent(parent)
                    list.filter { it.parentId == parent.id }.forEach { reply ->
                        ui += CommentAdapter.UiItem.Reply(reply)
                    }
                }
                adapter.submitList(ui)
            }
        }

        // 입력 전송
        binding.btnSend.setOnClickListener { submitCommentOrReply() }
        binding.etComment.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) { submitCommentOrReply(); true } else false
        }

        // 키보드 인셋 처리
        applyImeInsets()
    }

    private fun startReplyTo(target: CommentData) {
        replyTargetParentId = target.parentId ?: target.id
        binding.etComment.hint = "대댓글을 작성하세요"
        binding.etComment.requestFocus()
    }

    private fun submitCommentOrReply() {
        val text = binding.etComment.text?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return

        viewModel.sendComment(
            authorUid = currentUid,
            authorName = currentName,
            content = text,
            parentId = replyTargetParentId
        )

        replyTargetParentId = null
        binding.etComment.setText("")
        binding.etComment.hint = "댓글을 작성하세요"
        binding.scrollContent.post {
            binding.scrollContent.smoothScrollTo(0, binding.commentsCard.bottom)
        }
    }

    private fun showDeleteDialog(c: CommentData) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage("댓글을 삭제할까요?")
            .setPositiveButton("삭제") { _, _ -> viewModel.deleteComment(c) }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun applyImeInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.commentInputBar) { v, insets ->
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
            v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, max(ime, sys))
            insets
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
