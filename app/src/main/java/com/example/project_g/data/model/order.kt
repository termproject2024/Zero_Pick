package com.example.project_g.data.model

data class Order(
    val orderId: String = "",
    val userId: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Long = 0,
    val fee: Long = 0,
    val total: Long = 0,
    val cardLast4: String = "",
    val createdAt: Long = System.currentTimeMillis()
)