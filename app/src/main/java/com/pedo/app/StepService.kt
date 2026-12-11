package com.pedo.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StepService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null
    private lateinit var db: DatabaseHelper

    companion object {
        const val ACTION_STEPS_UPDATED = "com.pedo.app.STEPS_UPDATED"
        const val EXTRA_STEPS = "extra_steps"
        const val EXTRA_DISTANCE = "extra_distance"
        const val EXTRA_CALORIES = "extra_calories"
        private const val CHANNEL_ID = "pedo_channel"
        private const val NOTIF_ID = 101
    }

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        db = DatabaseHelper(this)
        startForeground(NOTIF_ID, buildNotification(getTodayStepsFromDb()))
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    private fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun getTodayStepsFromDb(): Int = db.getDay(todayDate())?.steps ?: 0

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return

        val current = event.values[0]
        val today = todayDate()
        var baseline = Prefs.getBaseline(this)
        var baselineDate = Prefs.getBaselineDate(this)
        var offset = Prefs.getStepsOffset(this)

        if (baselineDate == null || baselineDate != today) {
            baseline = current
            baselineDate = today
            offset = 0
            Prefs.setBaseline(this, baseline)
            Prefs.setBaselineDate(this, today)
            Prefs.setStepsOffset(this, offset)
        }

        if (current < baseline) {
            // device rebooted since baseline was set; preserve steps already logged today
            offset = getTodayStepsFromDb()
            baseline = current
            Prefs.setBaseline(this, baseline)
            Prefs.setStepsOffset(this, offset)
        }

        val todaySteps = (offset + (current - baseline)).toInt()
        val stride = Prefs.getStrideMeters(this)
        val weight = Prefs.getWeightKg(this)
        val distanceKm = (todaySteps * stride) / 1000f
        val calories = todaySteps * weight * 0.00045f

        db.upsertDay(today, todaySteps, distanceKm, calories)

        val broadcast = Intent(ACTION_STEPS_UPDATED).apply {
            putExtra(EXTRA_STEPS, todaySteps)
            putExtra(EXTRA_DISTANCE, distanceKm)
            putExtra(EXTRA_CALORIES, calories)
        }
        LocalBroadcastManager.getInstance(this).sendBroadcast(broadcast)

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(todaySteps))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun buildNotification(steps: Int): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Pedo Step Tracking", NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Pedo is tracking your steps")
            .setContentText("$steps steps today")
            .setSmallIcon(R.drawable.ic_notification_walk)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        super.onDestroy()
    }
}
