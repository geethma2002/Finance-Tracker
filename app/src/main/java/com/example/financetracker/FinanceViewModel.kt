package com.example.financetracker

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class FinanceViewModel : ViewModel() {

    // Change _transactions to hold a List<Transaction> to match LiveData type
    private val _transactions = MutableLiveData<List<Transaction>>(emptyList())
    val transactions: LiveData<List<Transaction>> get() = _transactions

    fun addTransaction(transaction: Transaction, context: Context) {
        // Create a new list with the new transaction and set it
        val currentTransactions = _transactions.value?.toMutableList() ?: mutableListOf()
        currentTransactions.add(transaction)
        _transactions.value = currentTransactions
        saveTransactionsToPrefs(currentTransactions, context)
    }

    fun updateTransaction(transaction: Transaction, context: Context) {
        val currentTransactions = _transactions.value?.toMutableList() ?: mutableListOf()
        val index = currentTransactions.indexOfFirst { it.date == transaction.date }
        if (index != -1) {
            currentTransactions[index] = transaction
            _transactions.value = currentTransactions
            saveTransactionsToPrefs(currentTransactions, context)
        }
    }

    fun deleteTransaction(transaction: Transaction, context: Context) {
        val currentTransactions = _transactions.value?.toMutableList() ?: mutableListOf()
        currentTransactions.removeAll { it.date == transaction.date }
        _transactions.value = currentTransactions
        saveTransactionsToPrefs(currentTransactions, context)
    }

    fun loadTransactions(context: Context) {
        val sharedPref = context.getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
        val json = sharedPref.getString("transactions", "[]")
        val type = object : TypeToken<List<Transaction>>() {}.type
        val loadedTransactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()
        _transactions.value = loadedTransactions
    }

    private fun saveTransactionsToPrefs(transactions: List<Transaction>, context: Context) {
        val json = Gson().toJson(transactions)
        val sharedPref = context.getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
        sharedPref.edit().putString("transactions", json).apply()
    }

    fun clearTransactions(context: Context) {
        _transactions.value = emptyList()
        saveTransactionsToPrefs(emptyList(), context)
    }
}
