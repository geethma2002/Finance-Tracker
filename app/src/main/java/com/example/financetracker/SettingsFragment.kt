package com.example.financetracker

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.financetracker.databinding.DialogBackupDataBinding
import com.example.financetracker.databinding.FragmentSettingsBinding
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileWriter
import java.util.*

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPref: SharedPreferences
    private val CHANNEL_ID = "FinanceTrackerChannel"
    private val NOTIFICATION_ID = 1
    private val STORAGE_PERMISSION_CODE = 100
    private val TAG = "SettingsFragment"

    private val importFileLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { importFileFromUri(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        sharedPref = requireActivity().getSharedPreferences("FinancePrefs", Context.MODE_PRIVATE)
        
        setupCurrencySpinner()
        setupDataBackup()
        setupNotificationSettings()
        createNotificationChannel()
    }

    private fun setupCurrencySpinner() {
        val currencies = arrayOf("USD", "EUR", "GBP", "JPY", "INR", "AUD", "CAD", "LKR")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, currencies)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.currencySpinner.adapter = adapter

        // Set current currency
        val currentCurrency = sharedPref.getString("currency", "USD") ?: "USD"
        val position = currencies.indexOf(currentCurrency)
        if (position != -1) {
            binding.currencySpinner.setSelection(position)
        }

        binding.currencySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedCurrency = currencies[position]
                sharedPref.edit().putString("currency", selectedCurrency).apply()
                Toast.makeText(context, "Currency set to $selectedCurrency", Toast.LENGTH_SHORT).show()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupDataBackup() {
        binding.btnExportData.setOnClickListener {
            checkStoragePermissionAndExport()
        }

        binding.btnImportData.setOnClickListener {
            importFileLauncher.launch("application/json")
        }

        binding.btnViewBackupData.setOnClickListener {
            viewBackupData()
        }
    }

    private fun importFileFromUri(uri: Uri) {
        try {
            requireContext().contentResolver.openInputStream(uri)?.use { inputStream ->
                val json = inputStream.bufferedReader().use { it.readText() }
                
                // Validate JSON format
                val type = object : TypeToken<List<Transaction>>() {}.type
                val transactions = Gson().fromJson<List<Transaction>>(json, type)
                
                if (transactions != null) {
                    // Save the imported data
                    sharedPref.edit().putString("transactions", json).apply()
                    Toast.makeText(context, "Data imported successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid data format", Toast.LENGTH_SHORT).show()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error importing data: ${e.message}", e)
            Toast.makeText(context, "Error importing data: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun checkStoragePermissionAndExport() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // For Android 10 and above, we can write to Downloads without permission
            exportData()
        } else {
            // For older Android versions, we need to request permission
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    requireActivity(),
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    STORAGE_PERMISSION_CODE
                )
            } else {
                exportData()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        when (requestCode) {
            STORAGE_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    exportData()
                } else {
                    Toast.makeText(
                        context,
                        "Storage permission is required to export data",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun exportData() {
        try {
            // Get the transactions data
            val json = sharedPref.getString("transactions", "[]")
            
            // Create a file in the Downloads directory using MediaStore
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "finance_backup.json")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val resolver = requireContext().contentResolver
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            
            val uri = resolver.insert(collection, contentValues)
            
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(json?.toByteArray() ?: "[]".toByteArray())
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }

                // Show simplified success message
                val message = """
                    Data exported successfully!
                    Location: Downloads/finance_backup.json
                """.trimIndent()

                AlertDialog.Builder(requireContext())
                    .setTitle("Export Successful")
                    .setMessage(message)
                    .setPositiveButton("OK") { dialog, _ ->
                        dialog.dismiss()
                    }
                    .show()
            } else {
                throw Exception("Failed to create file in Downloads folder")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error exporting data: ${e.message}", e)
            val errorMessage = """
                Error exporting data: ${e.message}
                
                Please make sure:
                1. You have granted storage permission
                2. Your device has enough storage space
                3. The Downloads folder is accessible
                
                Technical details:
                ${e.stackTraceToString()}
            """.trimIndent()
            
            AlertDialog.Builder(requireContext())
                .setTitle("Export Failed")
                .setMessage(errorMessage)
                .setPositiveButton("OK") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }

    private fun viewBackupData() {
        try {
            val file = File(requireContext().filesDir, "finance_backup.json")
            if (!file.exists()) {
                Toast.makeText(context, "No backup file found", Toast.LENGTH_SHORT).show()
                return
            }

            val json = file.readText()
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = Gson().fromJson<List<Transaction>>(json, type) ?: emptyList()

            // Format the data for display
            val formattedData = GsonBuilder().setPrettyPrinting().create().toJson(transactions)

            // Show dialog with backup data
            val dialogBinding = DialogBackupDataBinding.inflate(layoutInflater)
            dialogBinding.tvBackupData.text = formattedData

            AlertDialog.Builder(requireContext())
                .setView(dialogBinding.root)
                .setPositiveButton("Close") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()

            // Remove the close button from the dialog layout
            dialogBinding.btnClose.visibility = View.GONE

        } catch (e: Exception) {
            Log.e(TAG, "Error viewing backup data: ${e.message}", e)
            Toast.makeText(context, "Error viewing backup data: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupNotificationSettings() {
        // Set current notification settings
        binding.switchBudgetAlerts.isChecked = sharedPref.getBoolean("budget_alerts", true)
        binding.switchDailyReminders.isChecked = sharedPref.getBoolean("daily_reminders", false)

        // Handle budget alerts switch
        binding.switchBudgetAlerts.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("budget_alerts", isChecked).apply()
            if (isChecked) {
                scheduleBudgetCheck()
            } else {
                cancelBudgetCheck()
            }
        }

        // Handle daily reminders switch
        binding.switchDailyReminders.setOnCheckedChangeListener { _, isChecked ->
            sharedPref.edit().putBoolean("daily_reminders", isChecked).apply()
            if (isChecked) {
                binding.tvReminderTime.visibility = View.VISIBLE
                binding.timePicker.visibility = View.VISIBLE
                scheduleDailyReminder()
            } else {
                binding.tvReminderTime.visibility = View.GONE
                binding.timePicker.visibility = View.GONE
                cancelDailyReminder()
            }
        }

        binding.timePicker.setOnTimeChangedListener { _, hourOfDay, minute ->
            sharedPref.edit()
                .putInt("reminder_hour", hourOfDay)
                .putInt("reminder_minute", minute)
                .apply()
            if (binding.switchDailyReminders.isChecked) {
                scheduleDailyReminder()
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Finance Tracker Notifications"
            val descriptionText = "Notifications for budget alerts and daily reminders"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun scheduleBudgetCheck() {
        val alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), BudgetCheckReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Check budget every day at midnight
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelBudgetCheck() {
        val alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), BudgetCheckReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun scheduleDailyReminder() {
        val alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hour = sharedPref.getInt("reminder_hour", 20)
        val minute = sharedPref.getInt("reminder_minute", 0)

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    private fun cancelDailyReminder() {
        val alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(requireContext(), DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
} 