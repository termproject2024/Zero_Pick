package com.example.project_g.data.repository

data class CartItem(
    val itemId: String,
    val name: String,
    val unitPrice: Long,
    val quantity: Int = 1,
    val photoUri: String? = null  // ✅ 촬영 이미지 URI
)
