package expo.modules.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

/**
 * Draws the floating ball over other apps using SYSTEM_ALERT_WINDOW.
 * The ball is draggable; tapping it runs the configured action.
 */
class FloatingService : Service() {
  companion object {
    private const val CHANNEL_ID = "floating"
    private const val NOTIFICATION_ID = 4712
    private const val ACTION_STOP = "expo.modules.floating.STOP"

    @Volatile
    var isRunning = false
      private set
  }

  private var windowManager: WindowManager? = null
  private var ballView: View? = null
  private var ballParams: WindowManager.LayoutParams? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    isRunning = true
    createNotificationChannel()
    startForeground(NOTIFICATION_ID, createNotification())
    if (!Settings.canDrawOverlays(this)) {
      // The permission was revoked or never granted; stop cleanly.
      stopSelf()
      return
    }
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    addBall()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopSelf()
      return START_NOT_STICKY
    }
    // Restart the view so config changes from updateBall are applied.
    if (ballView != null) {
      removeBall()
      addBall()
    }
    return START_STICKY
  }

  private fun overlayType(): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION")
      WindowManager.LayoutParams.TYPE_PHONE
    }
  }

  private fun parseColor(value: String, fallback: String): Int {
    return runCatching { Color.parseColor(value) }.getOrDefault(Color.parseColor(fallback))
  }

  private fun addBall() {
    val manager = windowManager ?: return
    val config = FloatingRegistry.config
    val density = resources.displayMetrics.density
    val size = (config.size * density).toInt()

    val view = TextView(this).apply {
      text = config.text.orEmpty()
      gravity = Gravity.CENTER
      setTextColor(parseColor(config.textColor, "#FFFFFF"))
      textSize = config.textSize.toFloat()
      setTypeface(typeface, Typeface.BOLD)
      alpha = config.opacity.coerceIn(0f, 1f)
      background = GradientDrawable().apply {
        shape = if (config.shape == "circle") GradientDrawable.OVAL else GradientDrawable.RECTANGLE
        setColor(parseColor(config.color, "#1570EF"))
        cornerRadius = when (config.shape) {
          "pill" -> size / 2f
          "rounded" -> (config.cornerRadius ?: (size / 4)) * density
          else -> ((config.cornerRadius ?: 0) * density).toFloat()
        }
        if (config.borderWidth > 0) {
          setStroke((config.borderWidth * density).toInt(), parseColor(config.borderColor, "#FFFFFF"))
        }
      }
      elevation = 12f
    }

    val params = WindowManager.LayoutParams(
      size,
      size,
      overlayType(),
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = resources.displayMetrics.widthPixels - size - (16 * density).toInt()
      y = resources.displayMetrics.heightPixels / 3
    }

    var startX = 0
    var startY = 0
    var touchX = 0f
    var touchY = 0f
    var moved = false

    view.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startY = params.y
          touchX = event.rawX
          touchY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = (event.rawX - touchX).toInt()
          val dy = (event.rawY - touchY).toInt()
          if (abs(dx) > 12 || abs(dy) > 12) {
            moved = true
          }
          params.x = startX + dx
          params.y = startY + dy
          manager.updateViewLayout(view, params)
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) {
            handleAction()
          }
          true
        }
        else -> false
      }
    }

    manager.addView(view, params)
    ballView = view
    ballParams = params
  }

  private fun removeBall() {
    ballView?.let { view ->
      runCatching { windowManager?.removeView(view) }
    }
    ballView = null
    ballParams = null
  }

  private fun handleAction() {
    val config = FloatingRegistry.config
    when (config.actionType) {
      "openUrl" -> config.actionValue?.let { url ->
        runCatching {
          startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
      }
      "openApp" -> config.actionValue?.let { packageName ->
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) {
          runCatching { startActivity(intent) }
        }
      }
      else -> FloatingEvents.sendPress(config.actionId ?: "default")
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(CHANNEL_ID, "Floating overlay", NotificationManager.IMPORTANCE_LOW)
      (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }
  }

  private fun createNotification(): Notification {
    val stopPendingIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, FloatingService::class.java).setAction(ACTION_STOP),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(this)
    }

    return builder
      .setContentTitle("Floating overlay is active")
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .addAction(0, "Stop", stopPendingIntent)
      .setOngoing(true)
      .build()
  }

  override fun onDestroy() {
    isRunning = false
    removeBall()
    super.onDestroy()
  }
}
