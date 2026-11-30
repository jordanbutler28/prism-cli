package model

/**
 * Classifies UI components with human-readable display labels.
 *
 * @property display label shown in console output and prompts.
 */
enum class Category (
    val display: String
) {
    ACTIONS("Actions"),
    FEEDBACK("Feedback"),
    LAYOUTS("Layouts"),
    INPUTS("Inputs"),
    NAVIGATION("Navigation"),
    DATA_DISPLAY("Data Display"),
    MEDIA("Media"),
    OVERLAYS("Overlays"),
    OTHER("Other")
}

/**
 * Represents interaction or lifecycle states for a UI component.
 *
 * @property display label shown in console output and prompts.
 */
enum class State (
    val display: String
) {
    DEFAULT("Default"),
    ACTIVE("Active"),
    HOVER("Hover"),
    DISABLED("Disabled"),
}

/**
 * Represents a UI component definition.
 *
 * @property id unique identifier assigned when stored.
 * @property name component name used for lookup and duplicate checks.
 * @property category functional classification of this component.
 * @property state interaction or lifecycle state of this component.
 * @property minWidth minimum allowed width in non-negative units.
 * @property minHeight minimum allowed height in non-negative units.
 * @constructor Creates a [Component] with default values when omitted.
 */
data class Component (
    var id: Int = 0,
    var name: String = "",
    var category:  Category = Category.OTHER,
    var state: State = State.DEFAULT,
    var minWidth: Int = 0,
    var minHeight: Int = 0,
) {
    override fun toString(): String =
        """
        #$id
        Name: $name
        Category: ${category.display}
        State: ${state.display}
        Min Width: $minWidth
        Min Height: $minHeight
        """.trimIndent() + "\n"
}