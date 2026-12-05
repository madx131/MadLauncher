package com.madlauncher.tool

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.madlauncher.R
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.sqrt

/** Applies the Screen awake tool and keeps a shade action plus an optional floating button. */
class AwakeService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val store by lazy { AwakeStore(this) }
    private var sensorManager: SensorManager? = null
    private var listener: SensorEventListener? = null
    private var gravity = 9.8f
    private var lastMotion = System.currentTimeMillis()
    private var lastPackage: String? = null
    private var lastPackageAt = 0L
    private var keepView: View? = null
    private var button: View? = null
    private var holding = false

    private val tick = object : Runnable {
        override fun run() {
            if (!store.shouldRun()) {
                shutDown()
                return
            }
            apply()
            handler.postDelayed(this, 2_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startInForeground(holding = false)
        listenMotion()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE) {
            store.enabled = !store.enabled
        } else if (intent?.action == ACTION_OFF) {
            store.enabled = false
        }
        if (!store.shouldRun()) {
            shutDown()
            return START_NOT_STICKY
        }
        startInForeground(holding)
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        stopMotion()
        release()
        removeButton()
        super.onDestroy()
    }

    private fun apply() {
        val profile = store.active()
        val now = System.currentTimeMillis()
        val idle = now - lastMotion >= profile.dimAfterSec.coerceAtLeast(10) * 1000L
        val cal = Calendar.getInstance()
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val inSchedule = !profile.schedule || AwakeStore.inWindow(minute, profile.startMin, profile.endMin)
        val appOk = appAllows(profile)
        val motionOk = !profile.motion || !idle
        val hold = store.enabled && inSchedule && appOk && motionOk
        if (hold) hold(profile, idle && profile.dimWhenIdle) else release()
        showButton(store.floatButton)
        startInForeground(hold, waiting(profile, inSchedule, appOk, motionOk))
    }

    private fun waiting(profile: AwakeProfile, inSchedule: Boolean, appOk: Boolean, motionOk: Boolean): String? {
        if (!store.enabled) return getString(R.string.tool_awake_notif_off)
        if (!inSchedule) return getString(R.string.tool_awake_status_schedule)
        if (!appOk) return getString(R.string.tool_awake_status_app)
        if (!motionOk) return getString(R.string.tool_awake_status_still)
        return null
    }

    private fun appAllows(profile: AwakeProfile): Boolean {
        if (profile.packages.isEmpty()) return true
        if (!usageAllowed()) return false
        val current = foregroundPackage() ?: return false
        return current == packageName || current in profile.packages
    }

    private fun hold(profile: AwakeProfile, dim: Boolean) {
        holding = true
        if (canWrite()) {
            removeKeepWindow()
            val cr = contentResolver
            val current = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 30_000)
            if (store.savedTimeout < 0) store.savedTimeout = current
            val desired = if (profile.holdMinutes <= 0) {
                24 * 60 * 60 * 1000
            } else {
                profile.holdMinutes.coerceIn(1, 24 * 60) * 60_000
            }
            if (current != desired) {
                runCatching { Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, desired) }
            }
            applyBrightness(profile, dim)
        } else {
            showKeepWindow()
        }
    }

    private fun applyBrightness(profile: AwakeProfile, dim: Boolean) {
        val cr = contentResolver
        val wantLevel = when {
            dim -> 18
            profile.brightness >= 0 -> profile.brightness.coerceIn(1, 255)
            else -> -1
        }
        if (wantLevel < 0) {
            restoreBrightness()
            return
        }
        if (store.savedBrightness < 0) {
            store.savedBrightness = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
            store.savedBrightnessMode = Settings.System.getInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
            )
        }
        runCatching {
            Settings.System.putInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, wantLevel)
        }
    }

    /** Drops the keep-screen window and the shade entry, then stops. */
    private fun shutDown() {
        handler.removeCallbacks(tick)
        release()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun release() {
        holding = false
        removeKeepWindow()
        if (!canWrite()) return
        val cr = contentResolver
        val timeout = store.savedTimeout
        if (timeout >= 0) {
            runCatching { Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, timeout) }
            store.savedTimeout = -1
        }
        restoreBrightness()
    }

    private fun restoreBrightness() {
        if (!canWrite()) return
        val level = store.savedBrightness
        val mode = store.savedBrightnessMode
        if (level < 0 && mode < 0) return
        val cr = contentResolver
        runCatching {
            if (mode >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
            if (level >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, level)
        }
        store.savedBrightness = -1
        store.savedBrightnessMode = -1
    }

    private fun showKeepWindow() {
        if (keepView != null || !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WindowManager::class.java) ?: return
        val view = View(this)
        val params = overlayParams(1, 1).apply {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        }
        runCatching { wm.addView(view, params) }.onSuccess { keepView = view }
    }

    private fun removeKeepWindow() {
        val view = keepView ?: return
        keepView = null
        val wm = getSystemService(WindowManager::class.java) ?: return
        runCatching { wm.removeView(view) }
    }

    private fun showButton(show: Boolean) {
        if (!show || !Settings.canDrawOverlays(this)) {
            removeButton()
            return
        }
        if (button != null) return
        val wm = getSystemService(WindowManager::class.java) ?: return
        val density = resources.displayMetrics.density
        val size = (48 * density).toInt()
        val view = View(this)
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xF2FFFFFF.toInt())
        }
        val params = overlayParams(size, size).apply {
            x = store.buttonX
            y = store.buttonY
        }
        view.setOnTouchListener(buttonTouch(params, view, wm))
        runCatching { wm.addView(view, params) }.onSuccess { button = view }
    }

    private fun buttonTouch(params: WindowManager.LayoutParams, view: View, wm: WindowManager): View.OnTouchListener {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragged = false
        return View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (abs(dx) > 8 || abs(dy) > 8) dragged = true
                    if (dragged) {
                        params.x = startX + dx
                        params.y = startY + dy
                        runCatching { wm.updateViewLayout(view, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragged) {
                        store.buttonX = params.x
                        store.buttonY = params.y
                    } else {
                        store.enabled = !store.enabled
                        handler.removeCallbacks(tick)
                        handler.post(tick)
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun removeButton() {
        val view = button ?: return
        button = null
        val wm = getSystemService(WindowManager::class.java) ?: return
        runCatching { wm.removeView(view) }
    }

    private fun overlayParams(width: Int, height: Int): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            width,
            height,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
    }

    private fun listenMotion() {
        val sensors = getSystemService(SensorManager::class.java) ?: return
        val sensor = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager = sensors
        val watch = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val mag = sqrt(x * x + y * y + z * z)
                val delta = abs(mag - gravity)
                gravity = gravity * 0.9f + mag * 0.1f
                if (delta > 1.2f) lastMotion = System.currentTimeMillis()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listener = watch
        sensors.registerListener(watch, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    private fun stopMotion() {
        val watch = listener ?: return
        sensorManager?.unregisterListener(watch)
        listener = null
    }

    private fun foregroundPackage(): String? {
        val usm = getSystemService(UsageStatsManager::class.java) ?: return null
        val end = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(end - 30_000, end) }.getOrNull() ?: return remembered()
        val event = UsageEvents.Event()
        var found: String? = null
        val resumed = if (Build.VERSION.SDK_INT >= 29) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == resumed) found = event.packageName
        }
        if (found != null) {
            lastPackage = found
            lastPackageAt = end
            return found
        }
        return remembered()
    }

    private fun remembered(): String? {
        if (System.currentTimeMillis() - lastPackageAt < 15_000) return lastPackage
        return null
    }

    private fun usageAllowed(): Boolean {
        val ops = getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun canWrite(): Boolean = Settings.System.canWrite(this)

    private fun startInForeground(holding: Boolean, waiting: String? = null) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.tool_awake), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MadToolsActivity::class.java).putExtra(MadToolsActivity.EXTRA_TOOL, ToolApps.AWAKE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val turningOff = store.enabled
        val toggle = PendingIntent.getService(
            this,
            if (turningOff) 2 else 3,
            Intent(this, AwakeService::class.java).setAction(if (turningOff) ACTION_OFF else ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = waiting ?: if (holding) {
            getString(R.string.tool_awake_notif_on)
        } else {
            getString(R.string.tool_awake_notif_off)
        }
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_awake_stat)
            .setContentTitle(getString(R.string.tool_awake))
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .addAction(
                0,
                getString(if (store.enabled) R.string.tool_awake_turn_off else R.string.tool_awake_turn_on),
                toggle,
            )
            .build()
        runCatching {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
        }.onFailure { stopSelf() }
    }

    companion object {
        private const val CHANNEL = "mad_awake"
        private const val NOTIF_ID = 7104
        private const val ACTION_TOGGLE = "com.madlauncher.awake.TOGGLE"
        private const val ACTION_OFF = "com.madlauncher.awake.OFF"

        fun sync(context: Context) {
            val store = AwakeStore(context)
            val intent = Intent(context, AwakeService::class.java)
            if (store.shouldRun()) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                releaseLeftover(context)
                intent.action = ACTION_OFF
                runCatching { context.startService(intent) }
                    .onFailure { context.stopService(Intent(context, AwakeService::class.java)) }
            }
        }

        fun releaseLeftover(context: Context) {
            if (!Settings.System.canWrite(context)) return
            val store = AwakeStore(context)
            val cr = context.contentResolver
            val timeout = store.savedTimeout
            if (timeout >= 0) {
                runCatching { Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, timeout) }
                store.savedTimeout = -1
            }
            val level = store.savedBrightness
            val mode = store.savedBrightnessMode
            if (level >= 0 || mode >= 0) {
                runCatching {
                    if (mode >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
                    if (level >= 0) Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, level)
                }
                store.savedBrightness = -1
                store.savedBrightnessMode = -1
            }
        }
    }
}

class AwakeBootReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        AwakeService.sync(context)
    }
}
