package com.example.financetracker

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.financetracker.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPref: SharedPreferences
    private val TAG = "DashboardFragment"

    // Custom color list for pie chart
    private val pieChartColors = listOf(
        Color.rgb(64, 89, 128),   // Blue
        Color.rgb(149, 165, 124), // Green
        Color.rgb(217, 184, 162), // Orange
        Color.rgb(191, 134, 134), // Red
        Color.rgb(179, 102, 159), // Purple
        Color.rgb(108, 88, 76),   // Brown
        Color.rgb(141, 182, 0),   // Lime
        Color.rgb(0, 181, 226),   // Light Blue
        Color.rgb(255, 140, 0),   // Dark Orange
        Color.rgb(0, 104, 55),    // Dark Green
        Color.rgb(255, 0, 128),   // Pink
        Color.rgb(0, 128, 128),   // Teal
        Color.rgb(128, 0, 128),   // Dark Purple
        Color.rgb(128, 128, 0),   // Olive
        Color.rgb(0, 0, 128)      // Navy
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentDashboardBinding.inflate(inflater, container, false)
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
            
            setupBarChart()
            setupPieChart()
            updateDashboard()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onViewCreated: ${e.message}", e)
            Toast.makeText(context, "Error loading dashboard: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupBarChart() {
        try {
            binding.barChart.apply {
                description.isEnabled = false
                setDrawGridBackground(false)
                setDrawBarShadow(false)
                setDrawValueAboveBar(true)
                setPinchZoom(false)
                setScaleEnabled(false)
                setTouchEnabled(false)
                legend.isEnabled = true
                xAxis.isEnabled = false
                axisLeft.apply {
                    setDrawGridLines(false)
                    axisMinimum = 0f
                }
                axisRight.isEnabled = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up bar chart: ${e.message}", e)
        }
    }

    private fun setupPieChart() {
        try {
            binding.pieChart.apply {
                description.isEnabled = false
                isDrawHoleEnabled = true
                setHoleColor(Color.WHITE)
                setTransparentCircleRadius(0f)
                setDrawEntryLabels(true)
                setEntryLabelTextSize(12f)
                setEntryLabelColor(Color.BLACK)
                legend.isEnabled = true
                legend.textSize = 12f
                legend.verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM
                legend.horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER
                legend.orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
                legend.setDrawInside(false)
                setUsePercentValues(true)
                setDrawCenterText(true)
                centerText = "Expenses"
                setCenterTextSize(16f)
                setCenterTextColor(Color.BLACK)
                setRotationEnabled(true)
                setHighlightPerTapEnabled(true)
                setBackgroundColor(Color.WHITE)
                setNoDataText("No expenses data available")
                setNoDataTextColor(Color.BLACK)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up pie chart: ${e.message}", e)
        }
    }

    private fun updateDashboard() {
        try {
            val json = sharedPref.getString("transactions", "[]")
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()

            // Calculate total income and expenses
            val income = transactions.filter { it.amount > 0 }.sumOf { it.amount }
            val expenses = transactions.filter { it.amount < 0 }.sumOf { -it.amount }
            val totalBalance = income - expenses

            // Update total balance, income, and expenses
            binding.tvTotalBalance.text = "Total Balance: $${"%.2f".format(totalBalance)}"
            binding.tvTotalIncome.text = "Total Income: $${"%.2f".format(income)}"
            binding.tvTotalExpenses.text = "Total Expenses: $${"%.2f".format(expenses)}"

            // Update bar chart
            val entries = listOf(
                BarEntry(0f, income.toFloat()),
                BarEntry(1f, expenses.toFloat())
            )

            val dataSet = BarDataSet(entries, "Monthly Summary").apply {
                colors = listOf(
                    resources.getColor(android.R.color.holo_green_light),
                    resources.getColor(android.R.color.holo_red_light)
                )
                valueTextSize = 12f
                valueTextColor = resources.getColor(android.R.color.black)
            }

            binding.barChart.data = BarData(dataSet)
            binding.barChart.animateY(1000)
            binding.barChart.invalidate()

            // Update budget progress
            val budget = sharedPref.getFloat("monthly_budget", 0f)
            binding.progressBudget.max = budget.toInt()
            binding.progressBudget.progress = expenses.toInt()

            if (budget > 0 && expenses >= budget * 0.9) {
                binding.tvBudgetWarning.text = if (expenses >= budget) {
                    "Budget exceeded by $${"%.2f".format(expenses - budget)}!"
                } else {
                    "You've used ${(expenses / budget * 100).toInt()}% of your budget"
                }
                binding.tvBudgetWarning.visibility = View.VISIBLE
            } else {
                binding.tvBudgetWarning.visibility = View.GONE
            }

            // Update quick stats
            binding.tvIncome.text = "Income: $${"%.2f".format(income)}"
            binding.tvExpenses.text = "Expenses: $${"%.2f".format(expenses)}"

            // Update pie chart with category data
            val categorySummary = transactions
                .filter { it.amount < 0 } // Only expenses
                .groupBy { it.category }
                .mapValues { (_, transactions) -> transactions.sumOf { -it.amount } } // Convert to positive
                .toList()
                .sortedByDescending { it.second }

            if (categorySummary.isNotEmpty()) {
                // Update pie chart
                val pieEntries = categorySummary.map { (category, amount) ->
                    PieEntry(amount.toFloat(), category)
                }

                val pieDataSet = PieDataSet(pieEntries, "Categories").apply {
                    colors = pieChartColors
                    valueTextSize = 12f
                    valueTextColor = Color.BLACK
                    valueFormatter = com.github.mikephil.charting.formatter.PercentFormatter(binding.pieChart)
                }

                binding.pieChart.data = PieData(pieDataSet)
                binding.pieChart.animateY(1000)
                binding.pieChart.invalidate()

                // Update category list
                binding.categoryList.removeAllViews()
                categorySummary.forEach { (category, amount) ->
                    val categoryView = TextView(requireContext()).apply {
                        text = "$category: $${"%.2f".format(amount)}"
                        textSize = 14f
                        setPadding(0, 8, 0, 8)
                    }
                    binding.categoryList.addView(categoryView)
                }
            } else {
                binding.pieChart.clear()
                binding.pieChart.invalidate()
                binding.categoryList.removeAllViews()
                val noDataView = TextView(requireContext()).apply {
                    text = "No expenses recorded"
                    textSize = 16f
                    setPadding(0, 8, 0, 8)
                }
                binding.categoryList.addView(noDataView)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating dashboard: ${e.message}", e)
            Toast.makeText(context, "Error updating dashboard: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            updateDashboard()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onResume: ${e.message}", e)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
