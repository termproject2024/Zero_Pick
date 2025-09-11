package com.example.project_g.community_features.data

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.databinding.ItemCommentParentBinding
import com.example.project_g.databinding.ItemCommentReplyBinding
import java.text.SimpleDateFormat
import java.util.*

class CommentAdapter(
    private val currentUserUid: String,
    private val onReplyClick: (CommentData) -> Unit,
    private val onLikeClick: (CommentData) -> Unit,
    private val onDeleteClick: (CommentData) -> Unit
) : ListAdapter<CommentAdapter.UiItem, RecyclerView.ViewHolder>(diff) {

    /** 목록에 넣는 타입: 부모/대댓글 */
    sealed class UiItem {
        data class Parent(val data: CommentData) : UiItem()
        data class Reply(val data: CommentData) : UiItem()
    }

    companion object {
        private const val TYPE_PARENT = 0
        private const val TYPE_REPLY = 1

        private val diff = object : DiffUtil.ItemCallback<UiItem>() {
            override fun areItemsTheSame(oldItem: UiItem, newItem: UiItem): Boolean =
                when {
                    oldItem is UiItem.Parent && newItem is UiItem.Parent -> oldItem.data.id == newItem.data.id
                    oldItem is UiItem.Reply && newItem is UiItem.Reply -> oldItem.data.id == newItem.data.id
                    else -> false
                }

            override fun areContentsTheSame(oldItem: UiItem, newItem: UiItem): Boolean = oldItem == newItem
        }

        private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        private val dateFmt = SimpleDateFormat("MM/dd", Locale.getDefault())
        private val dateTimeFmt = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        private fun t(m: Long) = timeFmt.format(Date(m))
        private fun d(m: Long) = dateFmt.format(Date(m))
        private fun dt(m: Long) = dateTimeFmt.format(Date(m))
    }

    override fun getItemViewType(position: Int): Int =
        when (getItem(position)) {
            is UiItem.Parent -> TYPE_PARENT
            is UiItem.Reply -> TYPE_REPLY
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_PARENT -> ParentVH(ItemCommentParentBinding.inflate(inf, parent, false))
            else        -> ReplyVH(ItemCommentReplyBinding.inflate(inf, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is UiItem.Parent -> (holder as ParentVH).bind(item.data)
            is UiItem.Reply  -> (holder as ReplyVH).bind(item.data)
        }
    }

    /** 부모 댓글: 네가 준 parent XML(tVAuther / tvDateTime / ivReply / btnReply / btnMore ...) */
    inner class ParentVH(private val b: ItemCommentParentBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(c: CommentData) = with(b) {
            ivAvatar.setImageResource(c.authorAvatarRes)
            tvAuther.text = c.authorName                      // ← XML의 오타 그대로 사용
            tvDateTime.text = dt(c.createdAtMillis)
            tvContent.text = c.content

            ivLike.setImageResource(if (c.isLiked) R.drawable.heart_fill else R.drawable.heart)
            tvLikeCount.text = c.likeCount.toString()

            // 본인 댓글이면 ⋮ 보이기
            btnMore.visibility = if (c.authorUid == currentUserUid) View.VISIBLE else View.GONE
            btnMore.setOnClickListener {
                PopupMenu(it.context, it).apply {
                    menu.add(0, 0, 0, "삭제")
                    setOnMenuItemClickListener { _ -> onDeleteClick(c); true }
                    show()
                }
            }

            // 답글(대댓글) 버튼 2곳 모두 같은 콜백
            ivReply.setOnClickListener { onReplyClick(c) }
            btnReply.setOnClickListener { onReplyClick(c) }

            // 좋아요
            ivLike.setOnClickListener { onLikeClick(c) }
        }
    }

    /** 대댓글: 네가 준 reply XML (tvAuthor / tvDate / tvTime / btnMore ...) */
    inner class ReplyVH(private val b: ItemCommentReplyBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(c: CommentData) = with(b) {
            ivAvatar.setImageResource(c.authorAvatarRes)
            tvAuthor.text = c.authorName
            tvDate.text = d(c.createdAtMillis)
            tvTime.text = t(c.createdAtMillis)
            tvContent.text = c.content

            ivLike.setImageResource(if (c.isLiked) R.drawable.heart_fill else R.drawable.heart)
            tvLikeCount.text = c.likeCount.toString()

            // 본인 대댓글만 ⋮ 표시
            btnMore.visibility = if (c.authorUid == currentUserUid) View.VISIBLE else View.GONE
            btnMore.setOnClickListener {
                PopupMenu(it.context, it).apply {
                    menu.add(0, 0, 0, "삭제")
                    setOnMenuItemClickListener { _ -> onDeleteClick(c); true }
                    show()
                }
            }

            ivLike.setOnClickListener { onLikeClick(c) }
            // (대댓글에는 '답글' 버튼 없음)
        }
    }
}
