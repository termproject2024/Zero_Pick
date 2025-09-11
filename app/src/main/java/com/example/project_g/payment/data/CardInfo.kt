package com.example.project_g.payment.data

data class CardInfo(
    val id: String,            // UUID
    val brand: String,         // "VISA" / "MASTERCARD" / "AMEX" / "UNKNOWN"
    val last4: String,
    val holderName: String,
    val expiry: String,        // "MM/YY"
    val isSelected: Boolean = false
)
