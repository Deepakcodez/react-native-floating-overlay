package expo.modules.floating

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class FloatingModule : Module() {
  private val context
    get() = appContext.reactContext ?: throw IllegalStateException("React context is not available")

  override fun definition() = ModuleDefinition {
    Name("Floating")

    Events("onPress")

    OnStartObserving {
      FloatingEvents.onPress = { actionId -> sendEvent("onPress", mapOf("actionId" to actionId)) }
    }

    OnStopObserving {
      FloatingEvents.onPress = null
    }

    OnDestroy {
      FloatingEvents.onPress = null
    }

    Function("addBall") { options: Map<String, Any?> ->
      FloatingRegistry.config = options.toFloatingConfig()
      startService()
    }

    Function("updateBall") { options: Map<String, Any?> ->
      FloatingRegistry.config = options.toFloatingConfig()
      startService()
    }

    Function("removeBall") {
      context.stopService(Intent(context, FloatingService::class.java))
    }

    Function("isBallShowing") {
      FloatingService.isRunning
    }

    Function("canDrawOverlays") {
      Settings.canDrawOverlays(context)
    }

    Function("requestOverlayPermission") {
      val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }
  }

  private fun startService() {
    val intent = Intent(context, FloatingService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.startForegroundService(intent)
    } else {
      context.startService(intent)
    }
  }
}
