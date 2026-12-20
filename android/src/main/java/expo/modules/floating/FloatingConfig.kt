package expo.modules.floating

/**
 * Style and action of the floating ball. Filled from JS with `addBall`.
 */
data class FloatingConfig(
  val shape: String = "circle",
  val color: String = "#1570EF",
  val size: Int = 56,
  val borderColor: String = "#FFFFFF",
  val borderWidth: Int = 2,
  val cornerRadius: Int? = null,
  val opacity: Float = 1f,
  val text: String? = null,
  val textColor: String = "#FFFFFF",
  val textSize: Int = 16,
  val actionType: String = "js",
  val actionValue: String? = null,
  val actionId: String? = null
)

object FloatingRegistry {
  @Volatile
  var config: FloatingConfig = FloatingConfig()
}

internal fun Map<String, Any?>.toFloatingConfig(): FloatingConfig {
  fun string(key: String, fallback: String) = (this[key] as? String) ?: fallback
  fun number(key: String): Number? = this[key] as? Number

  return FloatingConfig(
    shape = string("shape", "circle"),
    color = string("color", "#1570EF"),
    size = number("size")?.toInt() ?: 56,
    borderColor = string("borderColor", "#FFFFFF"),
    borderWidth = number("borderWidth")?.toInt() ?: 2,
    cornerRadius = number("cornerRadius")?.toInt(),
    opacity = number("opacity")?.toFloat() ?: 1f,
    text = this["text"] as? String,
    textColor = string("textColor", "#FFFFFF"),
    textSize = number("textSize")?.toInt() ?: 16,
    actionType = string("actionType", "js"),
    actionValue = this["actionValue"] as? String,
    actionId = this["actionId"] as? String
  )
}
