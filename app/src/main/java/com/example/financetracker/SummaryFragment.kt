package com.example.financetracker

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class SummaryFragment : Fragment() {

    private lateinit var tvTotalBalance: TextView
    private lateinit var tvTotalIncome: TextView
    private lateinit var tvTotalExpenses: TextView
    private lateinit var tvCategorySummary: TextView
    private lateinit var pieChart: com.github.mikephil.charting.charts.PieChart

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
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_summary, container, false)
        
        tvTotalBalance = view.findViewById(R.id.tvTotalBalance)
        tvTotalIncome = view.findViewById(R.id.tvTotalIncome)
        tvTotalExpenses = view.findViewById(R.id.tvTotalExpenses)
        tvCategorySummary = view.findViewById(R.id.tvCategorySummary)
        pieChart = view.findViewById(R.id.pieChart)

        setupPieChart()
        loadSummary()

        return view
    }

    private fun setupPieChart() {
        pieChart.apply {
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
    }

    private fun loadSummary() {
        val sharedPref = requireActivity().getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
        val json = sharedPref.getString("transactions", "[]")
        val type = object : TypeToken<List<Transaction>>() {}.type
        val transactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()

        val totalIncome = transactions.filter { it.amount > 0 }.sumOf { it.amount }
        val totalExpenses = transactions.filter { it.amount < 0 }.sumOf { -it.amount }
        val totalBalance = totalIncome - totalExpenses

        tvTotalBalance.text = "Total Balance: $${"%.2f".format(totalBalance)}"
        tvTotalIncome.text = "Total Income: $${"%.2f".format(totalIncome)}"
        tvTotalExpenses.text = "Total Expenses: $${"%.2f".format(totalExpenses)}"

        // Category summary - only expenses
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
                valueFormatter = com.github.mikephil.charting.formatter.PercentFormatter(pieChart)
            }

            pieChart.data = PieData(pieDataSet)
            pieChart.animateY(1000)
            pieChart.invalidate()

            // Update text summary
            val summaryText = categorySummary.joinToString("\n") { (category, amount) ->
                "$category: $${"%.2f".format(amount)}"
            }
            tvCategorySummary.text = summaryText
        } else {
            tvCategorySummary.text = "No expenses recorded"
            pieChart.clear()
            pieChart.invalidate()
        }
    }

    override fun onResume() {
        super.onResume()
        loadSummary()
    }
}
