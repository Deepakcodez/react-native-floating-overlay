package expo.modules.floating

/**
 * Bridge between the overlay service and the JS module while the app is
 * observing press events.
 */
object FloatingEvents {
  @Volatile
  var onPress: ((String) -> Unit)? = null

  fun sendPress(actionId: String) {
    onPress?.invoke(actionId)
  }
}
