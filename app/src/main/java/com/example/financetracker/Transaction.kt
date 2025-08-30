package com.example.financetracker

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Transaction(
    val title: String,
    val amount: Double,
    val category: String,
    val date: String,
    val type: TransactionType,
    val description: String
) : Parcelable
