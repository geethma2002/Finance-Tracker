package com.example.financetracker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class BudgetCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            val sharedPref = context.getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
            val budget = sharedPref.getFloat("monthly_budget", 0f)
            
            if (budget > 0) {
                val json = sharedPref.getString("transactions", "[]")
                val type = object : TypeToken<List<Transaction>>() {}.type
                val transactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()
                
                val expenses = transactions
                    .filter { it.amount < 0 }
                    .sumOf { -it.amount }
                
                val percentageUsed = (expenses / budget * 100).toInt()
                
                when {
                    expenses >= budget -> {
                        // Budget exceeded
                        showNotification(
                            context,
                            "Budget Exceeded!",
                            "You've exceeded your monthly budget by $${"%.2f".format(expenses - budget)}"
                        )
                    }
                    percentageUsed >= 90 -> {
                        // Budget warning (90% or more used)
                        showNotification(
                            context,
                            "Budget Warning",
                            "You've used $percentageUsed% of your monthly budget. Only $${"%.2f".format(budget - expenses)} remaining."
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("BudgetCheckReceiver", "Error checking budget: ${e.message}", e)
        }
    }

    private fun showNotification(context: Context, title: String, message: String) {
        try {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "FinanceTrackerChannel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Finance Tracker Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications for budget alerts and daily reminders"
                    enableLights(true)
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val notification = NotificationCompat.Builder(context, channelId)
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(R.drawable.ic_budget)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(1, notification)
        } catch (e: Exception) {
            Log.e("BudgetCheckReceiver", "Error showing notification: ${e.message}", e)
        }
    }
} 