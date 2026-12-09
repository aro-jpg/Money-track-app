package com.example.mymoneytracker

data class MoneyTransaction(
    val id: Long,
    val amount: Double,
    val type: String,
    val category: String,
    val note: String,
    val date: Long,
    val source: String = "Manual"
)
