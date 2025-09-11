package com.example.project_g.data.model

data class PaymentCard(
    val id: String = "",
    val brand: String = "",      // "VISA" 등
    val last4: String = "",      // "8910"
    val isDefault: Boolean = false
)