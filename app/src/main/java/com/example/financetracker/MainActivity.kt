package com.example.financetracker

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.financetracker.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val TAG = "MainActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            // Set default fragment to PIN entry
            if (savedInstanceState == null) {
                try {
                    loadFragment(PinEntryFragment())
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading PIN entry fragment: ${e.message}", e)
                    Toast.makeText(this, "Error loading PIN screen", Toast.LENGTH_SHORT).show()
                }
            }

            // Handle bottom navigation
            binding.bottomNavigation.setOnItemSelectedListener { item ->
                try {
                    when (item.itemId) {
                        R.id.navigation_dashboard -> {
                            Log.d(TAG, "Navigating to Dashboard")
                            loadFragment(DashboardFragment())
                            true
                        }
                        R.id.navigation_transactions -> {
                            Log.d(TAG, "Navigating to Transactions")
                            loadFragment(TransactionsFragment())
                            true
                        }
                        R.id.navigation_budget -> {
                            Log.d(TAG, "Navigating to Budget")
                            try {
                                val budgetFragment = BudgetFragment()
                                loadFragment(budgetFragment)
                                true
                            } catch (e: Exception) {
                                Log.e(TAG, "Error creating BudgetFragment: ${e.message}", e)
                                Toast.makeText(this, "Error loading budget page", Toast.LENGTH_SHORT).show()
                                false
                            }
                        }
                        R.id.navigation_settings -> {
                            Log.d(TAG, "Navigating to Settings")
                            loadFragment(SettingsFragment())
                            true
                        }
                        else -> {
                            Log.w(TAG, "Unknown navigation item selected")
                            false
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error handling navigation: ${e.message}", e)
                    Toast.makeText(this, "Error navigating: ${e.message}", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreate: ${e.message}", e)
            Toast.makeText(this, "Error initializing app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadFragment(fragment: Fragment) {
        try {
            Log.d(TAG, "Loading fragment: ${fragment.javaClass.simpleName}")
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading fragment: ${e.message}", e)
            Toast.makeText(this, "Error loading page", Toast.LENGTH_SHORT).show()
        }
    }
}
