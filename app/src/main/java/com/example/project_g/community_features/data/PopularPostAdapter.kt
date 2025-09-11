package com.example.project_g.community_features.data

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import java.text.SimpleDateFormat
import java.util.*

class PopularPostAdapter(
    private val onItemClick: (CommunityPost) -> Unit
) : RecyclerView.Adapter<PopularPostAdapter.VH>() {

    private var item: CommunityPost? = null

    fun submit(post: CommunityPost?) {
        item = post
        notifyDataSetChanged()
    }

    inner class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvSnippet: TextView = itemView.findViewById(R.id.tvSnippet)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvLikeCount: TextView = itemView.findViewById(R.id.tvLikeCount)
        private val tvCommentCount: TextView = itemView.findViewById(R.id.tvCommentCount)
        private val ivLike: ImageView = itemView.findViewById(R.id.ivLike)

        private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        private val dateFmt = SimpleDateFormat("MM/dd", Locale.getDefault())

        fun bind(p: CommunityPost) {
            // ✅ 필드명 정정
            tvCategory.text = "${p.authorName} · ${p.category}"
            tvTitle.text = p.title
            tvSnippet.text = p.snippet
            tvTime.text = timeFmt.format(Date(p.createdAtMillis))
            tvDate.text = dateFmt.format(Date(p.createdAtMillis))
            tvLikeCount.text = p.likeCount.toString()
            tvCommentCount.text = p.commentCount.toString()

            // ✅ 좋아요 상태 아이콘도 isLikedByMe로
            ivLike.setImageResource(if (p.isLikedByMe) R.drawable.heart_fill else R.drawable.heart)

            itemView.setOnClickListener { onItemClick(p) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_activity_post, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = if (item == null) 0 else 1

    override fun onBindViewHolder(holder: VH, position: Int) {
        item?.let { holder.bind(it) }
    }
}
