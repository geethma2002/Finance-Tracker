package com.example.financetracker

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.financetracker.databinding.FragmentTransactionFormBinding
import java.util.Date

class TransactionFormFragment : Fragment() {

    private var _binding: FragmentTransactionFormBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FinanceViewModel by activityViewModels()
    private var editingTransaction: Transaction? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupCategorySpinner()
        setupListeners()
        loadTransactionData()
    }

    private fun setupCategorySpinner() {
        val categories = arrayOf(
            "Food", "Transport", "Housing",
            "Entertainment", "Utilities", "Salary", "Other"
        )

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categories
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        binding.spCategory.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnSave.setOnClickListener {
            saveTransaction()
        }

        binding.btnCancel.setOnClickListener {
            requireActivity().onBackPressed()
        }
    }

    private fun loadTransactionData() {
        arguments?.let { args ->
            editingTransaction = args.getParcelable("transaction")
            editingTransaction?.let { transaction ->
                binding.etTitle.setText(transaction.title)
                binding.etAmount.setText(transaction.amount.toString().replace("-", ""))
                binding.spCategory.setSelection(
                    (binding.spCategory.adapter as ArrayAdapter<String>).getPosition(transaction.category)
                )
                if (transaction.type == TransactionType.INCOME) {
                    binding.radioIncome.isChecked = true
                } else {
                    binding.radioExpense.isChecked = true
                }
            }
        }
    }

    private fun saveTransaction() {
        try {
            val titleText = binding.etTitle.text.toString().trim()
            val amountText = binding.etAmount.text.toString()
            val category = binding.spCategory.selectedItem.toString()

            if (titleText.isBlank()) {
                binding.etTitle.error = "Title is required"
                return
            }

            if (amountText.isBlank()) {
                binding.etAmount.error = "Amount is required"
                return
            }

            val amount = try {
                amountText.toDouble()
            } catch (e: NumberFormatException) {
                binding.etAmount.error = "Invalid amount format"
                return
            }

            if (amount <= 0) {
                binding.etAmount.error = "Amount must be positive"
                return
            }

            val type = if (binding.radioIncome.isChecked) TransactionType.INCOME else TransactionType.EXPENSE
            val signedAmount = if (type == TransactionType.EXPENSE) -amount else amount
            val dateString = editingTransaction?.date ?: Date().toString()

            val transaction = Transaction(
                title = titleText,
                amount = signedAmount,
                category = category,
                date = dateString,
                type = type,
                description = "" // Empty description since we removed the field
            )

            if (editingTransaction != null) {
                viewModel.updateTransaction(transaction, requireContext())
                Toast.makeText(context, "Transaction updated successfully", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.addTransaction(transaction, requireContext())
                Toast.makeText(context, "Transaction saved successfully", Toast.LENGTH_SHORT).show()
            }
            requireActivity().onBackPressed()
        } catch (e: Exception) {
            Toast.makeText(context, "Error saving transaction: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(transaction: Transaction? = null) = TransactionFormFragment().apply {
            arguments = Bundle().apply {
                putParcelable("transaction", transaction)
            }
        }
    }
}
