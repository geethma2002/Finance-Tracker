package com.example.financetracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.financetracker.databinding.FragmentBudgetBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BudgetFragment : Fragment() {

    private var _binding: FragmentBudgetBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPref: SharedPreferences
    private val dateFormat = SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy", Locale.US)
    private val TAG = "BudgetFragment"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentBudgetBinding.inflate(inflater, container, false)
            return binding.root
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreateView: ${e.message}", e)
            throw e
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            sharedPref = requireActivity().getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
            setupBudgetUI()
            updateBudgetInfo()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onViewCreated: ${e.message}", e)
            Toast.makeText(context, "Error loading budget: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupBudgetUI() {
        try {
            binding.btnSetBudget.setOnClickListener {
                try {
                    val newBudgetStr = binding.etNewBudget.text.toString()
                    if (newBudgetStr.isNotEmpty()) {
                        try {
                            val newBudget = newBudgetStr.toFloat()
                            if (newBudget > 0) {
                                sharedPref.edit().putFloat("monthly_budget", newBudget).apply()
                                updateBudgetInfo()
                                binding.etNewBudget.text?.clear()
                                Toast.makeText(context, "Budget updated successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Budget must be greater than 0", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: NumberFormatException) {
                            Toast.makeText(context, "Please enter a valid number", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "Please enter a budget amount", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in budget button click: ${e.message}", e)
                    Toast.makeText(context, "Error updating budget", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up budget UI: ${e.message}", e)
        }
    }

    private fun updateBudgetInfo() {
        try {
            val budget = sharedPref.getFloat("monthly_budget", 0f)
            val json = sharedPref.getString("transactions", "[]")
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()

            // Calculate current month's expenses
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH)
            val currentYear = calendar.get(Calendar.YEAR)
            
            val currentMonthExpenses = transactions
                .filter { transaction ->
                    try {
                        val transactionDate = dateFormat.parse(transaction.date)
                        val transactionCalendar = Calendar.getInstance().apply {
                            time = transactionDate
                        }
                        transaction.amount < 0 && 
                        transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                        transactionCalendar.get(Calendar.YEAR) == currentYear
                    } catch (e: Exception) {
                        false
                    }
                }
                .sumOf { -it.amount }

            // Update current budget display
            binding.tvCurrentBudget.text = "$${"%.2f".format(budget)}"

            // Update budget progress
            if (budget > 0) {
                val progress = (currentMonthExpenses / budget * 100).toInt()
                binding.progressBudget.max = 100
                binding.progressBudget.progress = progress
                binding.tvBudgetProgress.text = "$progress% of budget used"

                // Calculate remaining budget
                val remainingBudget = budget - currentMonthExpenses
                binding.tvRemainingBudget.text = "Remaining: $${"%.2f".format(remainingBudget)}"

                // Calculate days remaining in the month
                val today = Calendar.getInstance()
                val lastDayOfMonth = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                val daysRemaining = ((lastDayOfMonth.timeInMillis - today.timeInMillis) / (1000 * 60 * 60 * 24)).toInt() + 1
                binding.tvDaysRemaining.text = "$daysRemaining days left"

                // Show warning if budget is nearly exceeded
                if (currentMonthExpenses >= budget * 0.9) {
                    binding.tvBudgetWarning.text = if (currentMonthExpenses >= budget) {
                        "Budget exceeded by $${"%.2f".format(currentMonthExpenses - budget)}!"
                    } else {
                        "You've used ${(currentMonthExpenses / budget * 100).toInt()}% of your budget"
                    }
                    binding.tvBudgetWarning.visibility = View.VISIBLE
                } else {
                    binding.tvBudgetWarning.visibility = View.GONE
                }
            } else {
                binding.tvCurrentBudget.text = "No budget set"
                binding.progressBudget.progress = 0
                binding.tvBudgetProgress.text = "0% of budget used"
                binding.tvRemainingBudget.text = "Remaining: $0.00"
                binding.tvDaysRemaining.text = "Set a budget to start tracking"
                binding.tvBudgetWarning.visibility = View.GONE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating budget info: ${e.message}", e)
            Toast.makeText(context, "Error updating budget: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            updateBudgetInfo()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onResume: ${e.message}", e)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 