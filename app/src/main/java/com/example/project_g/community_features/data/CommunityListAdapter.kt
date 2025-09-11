package com.example.project_g.community_features.data

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import java.text.SimpleDateFormat
import java.util.*

class CommunityListAdapter(
    private val onItemClick: (CommunityPost) -> Unit,
    private val onLikeClick: (CommunityPost) -> Unit
) : ListAdapter<CommunityPost, CommunityListAdapter.VH>(diff) {

    companion object {
        private val diff = object : DiffUtil.ItemCallback<CommunityPost>() {
            override fun areItemsTheSame(oldItem: CommunityPost, newItem: CommunityPost) =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: CommunityPost, newItem: CommunityPost) =
                oldItem == newItem

            override fun getChangePayload(oldItem: CommunityPost, newItem: CommunityPost): Any? {
                // ✅ 필드명 정정: isLikedByMe 사용
                return if (
                    oldItem.likeCount != newItem.likeCount ||
                    oldItem.commentCount != newItem.commentCount ||
                    oldItem.isLikedByMe != newItem.isLikedByMe
                ) "COUNTS_CHANGED" else null
            }
        }

        private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        private val dateFmt = SimpleDateFormat("MM/dd", Locale.getDefault())
        private fun formatTime(millis: Long) = timeFmt.format(Date(millis))
        private fun formatDate(millis: Long) = dateFmt.format(Date(millis))
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvSnippet: TextView = itemView.findViewById(R.id.tvSnippet)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val ivLike: ImageView = itemView.findViewById(R.id.ivLike)
        private val tvLikeCount: TextView = itemView.findViewById(R.id.tvLikeCount)
        private val tvCommentCount: TextView = itemView.findViewById(R.id.tvCommentCount)

        fun bind(item: CommunityPost) {
            // ✅ 필드명 정정: authorName 사용
            tvCategory.text = "${item.authorName} · ${item.category}"
            tvTitle.text = item.title
            tvSnippet.text = item.snippet
            tvTime.text = formatTime(item.createdAtMillis)
            tvDate.text = formatDate(item.createdAtMillis)
            tvLikeCount.text = item.likeCount.toString()
            tvCommentCount.text = item.commentCount.toString()

            // ✅ 좋아요 상태 아이콘: isLikedByMe 사용
            ivLike.setImageResource(if (item.isLikedByMe) R.drawable.heart_fill else R.drawable.heart)

            itemView.setOnClickListener { onItemClick(item) }
            ivLike.setOnClickListener { onLikeClick(item) }
        }

        fun bindCountsOnly(item: CommunityPost) {
            tvLikeCount.text = item.likeCount.toString()
            tvCommentCount.text = item.commentCount.toString()
            ivLike.setImageResource(if (item.isLikedByMe) R.drawable.heart_fill else R.drawable.heart)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_activity_post, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(holder: VH, position: Int, payloads: MutableList<Any>) {
        if (payloads.contains("COUNTS_CHANGED")) {
            holder.bindCountsOnly(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }
}
