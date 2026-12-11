    package com.pedo.app

    import android.Manifest
    import android.content.BroadcastReceiver
    import android.content.Context
    import android.content.Intent
    import android.content.IntentFilter
    import android.content.pm.PackageManager
    import android.os.Build
    import android.os.Bundle
    import android.text.InputType
    import android.widget.EditText
    import android.widget.LinearLayout
    import android.widget.Toast
    import androidx.activity.result.contract.ActivityResultContracts
    import androidx.appcompat.app.AlertDialog
    import androidx.appcompat.app.AppCompatActivity
    import androidx.appcompat.app.AppCompatDelegate
    import androidx.core.content.ContextCompat
    import androidx.localbroadcastmanager.content.LocalBroadcastManager
    import com.pedo.app.databinding.ActivityMainBinding
    import java.text.SimpleDateFormat
    import java.util.Date
    import java.util.Locale

    class MainActivity : AppCompatActivity() {

        private lateinit var binding: ActivityMainBinding
        private lateinit var db: DatabaseHelper

        private val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                intent ?: return
                val steps = intent.getIntExtra(StepService.EXTRA_STEPS, 0)
                val distance = intent.getFloatExtra(StepService.EXTRA_DISTANCE, 0f)
                val calories = intent.getFloatExtra(StepService.EXTRA_CALORIES, 0f)
                updateUi(steps, distance, calories)
            }
        }

        private val requestPermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                startStepService()
            }

        override fun onCreate(savedInstanceState: Bundle?) {
            AppCompatDelegate.setDefaultNightMode(
                if (Prefs.isDarkMode(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            super.onCreate(savedInstanceState)
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            db = DatabaseHelper(this)

            binding.themeToggle.setOnClickListener {
                val newDark = !Prefs.isDarkMode(this)
                Prefs.setDarkMode(this, newDark)
                AppCompatDelegate.setDefaultNightMode(
                    if (newDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                )
                recreate()
            }

            binding.historyButton.setOnClickListener {
                startActivity(Intent(this, HistoryActivity::class.java))
            }

            binding.settingsButton.setOnClickListener { showSettingsDialog() }

            loadToday()
            checkPermissionsAndStart()
        }

        private fun loadToday() {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val record = db.getDay(today)
            updateUi(record?.steps ?: 0, record?.distance ?: 0f, record?.calories ?: 0f)
        }

        private fun updateUi(steps: Int, distance: Float, calories: Float) {
            binding.stepsText.text = steps.toString()
            binding.distanceText.text = String.format(Locale.US, "%.2f km", distance)
            binding.caloriesText.text = String.format(Locale.US, "%.0f kcal", calories)
            val goal = Prefs.getGoalSteps(this)
            binding.progressBar.max = goal
            binding.progressBar.progress = steps.coerceAtMost(goal)
            binding.goalText.text = "Goal: $steps / $goal steps"
        }

        private fun checkPermissionsAndStart() {
            val permissions = mutableListOf<String>()
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (permissions.isNotEmpty()) {
                requestPermissionLauncher.launch(permissions.toTypedArray())
            } else {
                startStepService()
            }
        }

        private fun startStepService() {
            val intent = Intent(this, StepService::class.java)
            ContextCompat.startForegroundService(this, intent)
        }

        private fun showSettingsDialog() {
            val layout = LinearLayout(this)
            layout.orientation = LinearLayout.VERTICAL
            val padding = (16 * resources.displayMetrics.density).toInt()
            layout.setPadding(padding, padding, padding, padding)

            val weightInput = EditText(this)
            weightInput.hint = "Weight (kg)"
            weightInput.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            weightInput.setText(Prefs.getWeightKg(this).toString())

            val goalInput = EditText(this)
            goalInput.hint = "Daily step goal"
            goalInput.inputType = InputType.TYPE_CLASS_NUMBER
            goalInput.setText(Prefs.getGoalSteps(this).toString())

            layout.addView(weightInput)
            layout.addView(goalInput)

            AlertDialog.Builder(this)
                .setTitle("Settings")
                .setView(layout)
                .setPositiveButton("Save") { _, _ ->
                    weightInput.text.toString().toFloatOrNull()?.let { Prefs.setWeightKg(this, it) }
                    goalInput.text.toString().toIntOrNull()?.let { Prefs.setGoalSteps(this, it) }
                    loadToday()
                    Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        override fun onResume() {
            super.onResume()
            LocalBroadcastManager.getInstance(this)
                .registerReceiver(receiver, IntentFilter(StepService.ACTION_STEPS_UPDATED))
            loadToday()
        }

        override fun onPause() {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver)
            super.onPause()
        }
    }
