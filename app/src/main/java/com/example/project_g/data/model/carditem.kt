package com.example.project_g.data.model

data class CartItem(
    val itemId: String,
    val name: String,
    val unitPrice: Long,
    var quantity: Int = 1,
    val thumbnailUrl: String? = null,
    val photoUri: String? = null
) {
    val lineTotal: Long get() = unitPrice * quantity
}