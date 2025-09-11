package com.example.project_g.adapter.list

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