package com.example.financetracker

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.financetracker.databinding.FragmentPinEntryBinding

class PinEntryFragment : Fragment() {
    private var _binding: FragmentPinEntryBinding? = null
    private val binding get() = _binding!!
    private val TAG = "PinEntryFragment"
    private val CORRECT_PIN = "1234" // You can change this to your desired PIN

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentPinEntryBinding.inflate(inflater, container, false)
            return binding.root
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreateView: ${e.message}", e)
            throw e
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            setupPinEntry()
        } catch (e: Exception) {
            Log.e(TAG, "Error in onViewCreated: ${e.message}", e)
            Toast.makeText(context, "Error setting up PIN entry: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupPinEntry() {
        try {
            binding.btnEnter.setOnClickListener {
                val enteredPin = binding.etPin.text.toString()
                if (enteredPin == CORRECT_PIN) {
                    // Navigate to dashboard
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, DashboardFragment())
                        .commit()
                } else {
                    Toast.makeText(context, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    binding.etPin.text?.clear()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up PIN entry: ${e.message}", e)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 