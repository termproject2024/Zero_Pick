package com.example.project_g.adapter

import java.text.SimpleDateFormat
import java.util.*

object Time1 {
    private val dfDate = SimpleDateFormat("MM/dd", Locale.KOREA)
    private val dfTime = SimpleDateFormat("HH:mm", Locale.KOREA)

    fun formatDate(millis: Long) = if (millis > 0) dfDate.format(Date(millis)) else ""
    fun formatTime(millis: Long) = if (millis > 0) dfTime.format(Date(millis)) else ""
}
