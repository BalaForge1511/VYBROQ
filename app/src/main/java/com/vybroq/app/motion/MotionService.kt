package com.vybroq.app.motion

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import com.vybroq.app.MainActivity
import com.vybroq.app.R
import com.vybroq.app.model.Automation

class MotionService : Service() {
    private var automations = emptyList<Automation>()
    private var engine: MotionEngine? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val prefs by lazy { getSharedPreferences("vybroq", MODE_PRIVATE) }
    private val changed = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> load() }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("service", "Motion control", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(NotificationChannel("actions", "Gesture actions", NotificationManager.IMPORTANCE_HIGH))
        val openApp = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notice = Notification.Builder(this, "service")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("VYBROQ is listening for gestures")
            .setContentText("Tap to open. Turn off Motion control to stop.")
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, notice)

        load()
        prefs.registerOnSharedPreferenceChangeListener(changed)
        // Keeps the processor awake so shakes are read with the screen off. Uses extra battery.
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vybroq:motion").apply { acquire() }
        engine = MotionEngine(this) { automations }.also { it.start() }
    }

    private fun load() {
        automations = prefs.getStringSet("automations", emptySet()).orEmpty().mapNotNull { row ->
            val p = row.split("|")
            if (p.size == 4) Automation(p[0], p[1], p[2].toFloat(), p[3].toBoolean()) else null
        }
    }

    override fun onDestroy() {
        engine?.stop()
        prefs.unregisterOnSharedPreferenceChangeListener(changed)
        wakeLock?.release()
        super.onDestroy()
    }
}
