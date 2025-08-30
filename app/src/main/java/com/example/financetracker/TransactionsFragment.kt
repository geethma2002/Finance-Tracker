package com.example.financetracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.financetracker.databinding.FragmentTransactionsListBinding
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class TransactionsFragment : Fragment() {

    private var _binding: FragmentTransactionsListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FinanceViewModel by activityViewModels()
    private lateinit var adapter: TransactionAdapter
    private val TAG = "TransactionsFragment"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentTransactionsListBinding.inflate(inflater, container, false)
            return binding.root
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreateView: ${e.message}", e)
            throw e
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            setupRecyclerView()
            setupFab()
            observeTransactions()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onViewCreated: ${e.message}", e)
            Toast.makeText(context, "Error loading transactions: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupRecyclerView() {
        try {
            adapter = TransactionAdapter(
                onEditClick = { transaction ->
                    openTransactionForm(transaction)
                },
                onDeleteClick = { transaction ->
                    deleteTransaction(transaction)
                }
            )
            
            binding.recyclerViewTransactions.apply {
                layoutManager = LinearLayoutManager(requireContext())
                adapter = this@TransactionsFragment.adapter
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up RecyclerView: ${e.message}", e)
        }
    }

    private fun setupFab() {
        try {
            binding.fabAdd.setOnClickListener {
                openTransactionForm(null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up FAB: ${e.message}", e)
        }
    }

    private fun observeTransactions() {
        try {
            viewModel.transactions.observe(viewLifecycleOwner) { transactions ->
                adapter.submitList(transactions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error observing transactions: ${e.message}", e)
        }
    }

    private fun openTransactionForm(transaction: Transaction?) {
        try {
            val fragment = TransactionFormFragment.newInstance(transaction)
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error opening transaction form: ${e.message}", e)
            Toast.makeText(context, "Error opening transaction form", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteTransaction(transaction: Transaction) {
        try {
            viewModel.deleteTransaction(transaction, requireContext())
            Toast.makeText(context, "Transaction deleted", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting transaction: ${e.message}", e)
            Toast.makeText(context, "Error deleting transaction", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    inner class TransactionAdapter(
        private val onEditClick: (Transaction) -> Unit,
        private val onDeleteClick: (Transaction) -> Unit
    ) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

        private var transactions = listOf<Transaction>()

        fun submitList(newList: List<Transaction>) {
            try {
                transactions = newList
                notifyDataSetChanged()
            } catch (e: Exception) {
                Log.e(TAG, "Error submitting list: ${e.message}", e)
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            try {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_transaction, parent, false)
                return ViewHolder(view)
            } catch (e: Exception) {
                Log.e(TAG, "Error creating ViewHolder: ${e.message}", e)
                throw e
            }
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            try {
                val transaction = transactions[position]
                holder.bind(transaction)
            } catch (e: Exception) {
                Log.e(TAG, "Error binding ViewHolder: ${e.message}", e)
            }
        }

        override fun getItemCount() = transactions.size

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
            private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
            private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
            private val btnEdit: View = itemView.findViewById(R.id.btnEdit)
            private val btnDelete: View = itemView.findViewById(R.id.btnDelete)

            fun bind(transaction: Transaction) {
                try {
                    tvTitle.text = transaction.title
                    tvCategory.text = transaction.category
                    tvAmount.text = "$${"%.2f".format(transaction.amount)}"
                    tvAmount.setTextColor(
                        if (transaction.amount > 0)
                            itemView.context.getColor(android.R.color.holo_green_dark)
                        else
                            itemView.context.getColor(android.R.color.holo_red_dark)
                    )

                    btnEdit.setOnClickListener { onEditClick(transaction) }
                    btnDelete.setOnClickListener { onDeleteClick(transaction) }
                } catch (e: Exception) {
                    Log.e(TAG, "Error binding transaction: ${e.message}", e)
                }
            }
        }
    }
}
