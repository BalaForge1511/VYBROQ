package com.vybroq.app.motion

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.hardware.*
import android.hardware.camera2.*
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.view.KeyEvent
import android.widget.Toast
import com.vybroq.app.R
import com.vybroq.app.model.Automation

class MotionEngine(private val context: Context, private val automations: () -> List<Automation>) : SensorEventListener {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val camera = context.getSystemService(CameraManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)
    private var detector = ShakeDetector()
    private var taps = TapDetector()
    private var torchId: String? = null
    private var torchOn = false
    private val torch = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torchOn = enabled
        }
    }

    fun start() {
        detector = ShakeDetector()
        taps = TapDetector()
        torchId = runCatching {
            camera.cameraIdList.filter {
                camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }.minByOrNull {
                if (camera.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) 0 else 1
            }
        }.getOrNull()
        camera.registerTorchCallback(torch, Handler(Looper.getMainLooper()))
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null || !sensors.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)) say("Accelerometer unavailable")
    }

    fun stop() {
        sensors.unregisterListener(this)
        camera.unregisterTorchCallback(torch)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(e: SensorEvent) {
        val active = automations().filter { it.enabled }
        val (x, y, z) = e.values
        val ms = e.timestamp / 1_000_000
        val shake = detector.feed(x, y, z, ms) { n -> active.find { it.gesture == n }?.sensitivity }
        val tapRule = active.find { it.gesture == "Double tap" }
        val tapped = tapRule != null && taps.feed(x, y, z, ms, tapRule.sensitivity)
        val name = shake ?: (if (tapped) "Double tap" else null) ?: return
        val action = active.first { it.gesture == name }.action
        context.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
        runCatching { run(action) }.onFailure { say("Could not run: ${action.substringBefore(" [")}") }
    }

    private fun run(action: String) {
        val label = action.substringBefore(" [")
        if ("[app:" in action) {
            val pkg = action.substringAfterLast("[app:").removeSuffix("]")
            open(label, checkNotNull(context.packageManager.getLaunchIntentForPackage(pkg)))
            return
        }
        if ("[tel:" in action) {
            val number = action.substringAfterLast("[tel:").removeSuffix("]")
            val allowed = context.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val verb = if (allowed) Intent.ACTION_CALL else Intent.ACTION_DIAL
            open(label, Intent(verb, Uri.fromParts("tel", number, null)))
            return
        }
        when (action) {
            "Toggle flashlight" -> camera.setTorchMode(checkNotNull(torchId), !torchOn)
            "Open camera" -> open(action, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            "Volume up" -> volume(AudioManager.ADJUST_RAISE)
            "Volume down" -> volume(AudioManager.ADJUST_LOWER)
            "Open dialer" -> open(action, Intent(Intent.ACTION_DIAL))
            "Open messages" -> open(action, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING))
            "Open browser" -> open(action, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER))
            "Play or pause music" -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            "Next track" -> media(KeyEvent.KEYCODE_MEDIA_NEXT)
            "Previous track" -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            else -> error("Unknown action")
        }
    }

    // Android blocks opening apps from the background, so offer a notification there instead.
    private fun open(label: String, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val state = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(state)
        if (state.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
            context.startActivity(intent)
            return
        }
        val tap = PendingIntent.getActivity(context, label.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notice = Notification.Builder(context, "actions")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(label)
            .setContentText("Tap to continue")
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(2, notice)
    }

    private fun volume(direction: Int) = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    private fun media(key: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
    }
    private fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}
