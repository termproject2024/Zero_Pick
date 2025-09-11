package com.example.project_g.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Space
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.adapter.list.ActivityPost

data class ActivityPost(
    val id: String,
    val category: String,
    val title: String,
    val snippet: String,
    val date: String,
    val time: String,
    val likeCount: Int,
    val commentCount: Int
) {
    @Transient var createdAtMillis: Long = 0L
}

enum class ActivityMode { LIKED, MY_POSTS, MY_COMMENTS }

class ActivityPostAdapter(
    private val onClick: (ActivityPost) -> Unit
) : ListAdapter<ActivityPost, ActivityPostVH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActivityPostVH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_activity_post, parent, false)
        return ActivityPostVH(v, onClick)
    }

    override fun onBindViewHolder(holder: ActivityPostVH, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ActivityPost>() {
            override fun areItemsTheSame(oldItem: ActivityPost, newItem: ActivityPost) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ActivityPost, newItem: ActivityPost) = oldItem == newItem
        }
    }
}

class ActivityPostVH(
    itemView: View,
    private val onClick: (ActivityPost) -> Unit
) : RecyclerView.ViewHolder(itemView) {

    private val ivWriter: ImageView = itemView.findViewById(R.id.ivWriter)
    private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
    private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
    private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
    private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
    private val tvSnippet: TextView = itemView.findViewById(R.id.tvSnippet)
    private val tvLikeCount: TextView = itemView.findViewById(R.id.tvLikeCount)
    private val tvCommentCount: TextView = itemView.findViewById(R.id.tvCommentCount)

    fun bind(item: ActivityPost) {
        // 작성자 아바타가 있다면 Glide로 URL을, 없으면 기본 아이콘
        ivWriter.setImageResource(R.drawable.men)

        tvCategory.text = item.category
        tvDate.text = item.date
        tvTime.text = item.time
        tvTitle.text = item.title
        tvSnippet.text = item.snippet
        tvLikeCount.text = item.likeCount.toString()
        tvCommentCount.text = item.commentCount.toString()

        itemView.setOnClickListener { onClick(item) }
    }
}
